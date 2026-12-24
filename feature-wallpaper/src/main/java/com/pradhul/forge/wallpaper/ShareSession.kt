package com.pradhul.forge.wallpaper

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class ShareUi {
    data object Loading : ShareUi()
    data class Ready(
        val bitmap: Bitmap,
        val crop: CropWindow,
        val target: WallpaperTarget,
        val overlay: OverlaySnapshot,
        val setting: Boolean
    ) : ShareUi()
    data class Failed(val message: String) : ShareUi()
}

class ShareSession(
    private val scope: CoroutineScope,
    private val loader: ShareLoader,
    private val applier: WallpaperApplier,
    private val overlay: OverlayProvider
) {
    var ui: ShareUi by mutableStateOf(ShareUi.Loading)
        private set

    private var loadJob: Job? = null

    fun start(payload: SharePayload) {
        loadJob?.cancel()
        ui = ShareUi.Loading
        loadJob = scope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) { loader.load(payload) }
                ui = when (loaded) {
                    is ShareLoad.Failed -> ShareUi.Failed(loaded.message)
                    is ShareLoad.Picture -> {
                        val bitmap = withContext(Dispatchers.Default) {
                            AndroidImages.decode(loaded.bytes)
                        }
                        val snap = withContext(Dispatchers.IO) {
                            runCatching { overlay.snapshot() }.getOrElse {
                                OverlaySnapshot.empty(ShareClock.time(), ShareClock.date())
                            }
                        }
                        ShareUi.Ready(
                            bitmap = bitmap,
                            crop = CropWindow.cover(bitmap.width, bitmap.height, 1, 1),
                            target = WallpaperTarget.BOTH,
                            overlay = snap,
                            setting = false
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                if (ui is ShareUi.Loading) {
                    ui = ShareUi.Failed(WallpaperMessages.STOPPED)
                }
                throw cancelled
            } catch (error: Throwable) {
                ui = ShareUi.Failed(PinErrors.from(error))
            }
        }
    }

    fun updateCrop(transform: (CropWindow) -> CropWindow) {
        val ready = ui as? ShareUi.Ready ?: return
        val next = transform(ready.crop)
        if (next == ready.crop) return
        ui = ready.copy(crop = next)
    }

    fun setTarget(target: WallpaperTarget) {
        val ready = ui as? ShareUi.Ready ?: return
        ui = ready.copy(target = target)
    }

    fun setWallpaper(onDone: () -> Unit, onFail: (String) -> Unit) {
        val ready = ui as? ShareUi.Ready ?: return
        if (ready.setting) return
        ui = ready.copy(setting = true)
        scope.launch {
            try {
                val cropped = withContext(Dispatchers.Default) {
                    AndroidImages.crop(ready.bitmap, ready.crop)
                }
                withContext(Dispatchers.IO) {
                    applier.apply(cropped, ready.target)
                }
                onDone()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                ui = ready.copy(setting = false)
                onFail(WallpaperMessages.SET_FAILED)
            }
        }
    }

    fun stopLoad() {
        loadJob?.cancel()
    }
}
