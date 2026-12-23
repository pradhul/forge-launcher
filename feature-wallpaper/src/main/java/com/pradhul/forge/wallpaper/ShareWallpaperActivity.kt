package com.pradhul.forge.wallpaper

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren

class ShareWallpaperActivity : ComponentActivity() {
    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main.immediate + job)
    private var session: ShareSession? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        val loader = ShareLoader(
            http = WallpaperEntry.http,
            online = { WallpaperEntry.network.online() },
            uriBytes = UriBytes { uri -> AndroidImages.readUri(contentResolver, uri) },
            decoder = ImageBytesDecoder { AndroidImages.check(it) }
        )
        val shareSession = ShareSession(
            scope = scope,
            loader = loader,
            applier = WallpaperEntry.applier,
            overlay = WallpaperEntry.overlay
        )
        session = shareSession
        shareSession.start(ShareIntents.payload(intent))
        setContent {
            ShareWallpaperScreen(
                ui = shareSession.ui,
                session = shareSession,
                onClose = { finish() },
                onSetDone = {
                    Toast.makeText(this, R.string.wallpaper_set_done, Toast.LENGTH_SHORT).show()
                    finish()
                },
                onSetFail = { message ->
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        session?.start(ShareIntents.payload(intent))
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            session?.stopLoad()
            job.cancelChildren()
        }
    }

    override fun onDestroy() {
        session?.stopLoad()
        scope.cancel()
        super.onDestroy()
    }
}
