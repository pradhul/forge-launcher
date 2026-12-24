package com.sduduzog.slimlauncher.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pradhul.forge.greyscale.GreyscaleEntry
import com.pradhul.forge.greyscale.GreyscaleLogic
import com.pradhul.forge.news.NewsPalette
import com.pradhul.forge.settings.GreyscaleDisplay
import com.pradhul.forge.settings.SettingsColors
import com.pradhul.forge.settings.SettingsLogic
import com.pradhul.forge.settings.ui.IconsSettingsState
import com.pradhul.forge.settings.ui.MainSettingsState
import com.pradhul.forge.settings.ui.WallpaperSettingsState
import com.pradhul.forge.wallpaper.Wallpaper
import com.sduduzog.slimlauncher.BuildConfig
import com.sduduzog.slimlauncher.icons.GenerationProgress
import com.sduduzog.slimlauncher.icons.IconPackGenerator
import com.sduduzog.slimlauncher.icons.IconPreferences
import com.sduduzog.slimlauncher.icons.IconStyle
import com.sduduzog.slimlauncher.icons.PackThemeController
import com.sduduzog.slimlauncher.models.Repository
import com.sduduzog.slimlauncher.news.NewsBridge
import com.sduduzog.slimlauncher.wallpaper.BingWallpaperScheduler
import com.sduduzog.slimlauncher.wallpaper.WallpaperBitmapStore
import com.sduduzog.slimlauncher.wallpaper.WallpaperPackCoordinator
import com.sduduzog.slimlauncher.wallpaper.WallpaperThemeMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

data class SettingsUi(
    val main: MainSettingsState = MainSettingsState(),
    val wallpaper: WallpaperSettingsState = WallpaperSettingsState(),
    val icons: IconsSettingsState = IconsSettingsState(),
    val newsPalette: NewsPalette = NewsPalette.FALLBACK
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: IconPreferences,
    private val themeController: PackThemeController,
    private val monitor: WallpaperThemeMonitor,
    private val coordinator: WallpaperPackCoordinator,
    private val wallpaperStore: WallpaperBitmapStore,
    private val generator: IconPackGenerator,
    private val repository: Repository
) : ViewModel() {

    private val resumeTick = MutableStateFlow(0)
    private val homeAppCount = MutableStateFlow(0)
    private val iconStyleMutex = Mutex()
    @Volatile private var latestIconStyleId: String? = null

    val ui: StateFlow<SettingsUi> = combine(
        prefs.revision,
        prefs.chrome,
        generator.progress,
        resumeTick,
        homeAppCount
    ) { _, _, progress, _, count ->
        snapshot(progress, count)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        snapshot(generator.progress.value, 0)
    )

    init {
        refreshHomeCount()
    }

    fun onScreenResumed() {
        resumeTick.update { it + 1 }
        refreshHomeCount()
    }

    private fun refreshHomeCount() {
        viewModelScope.launch(Dispatchers.IO) {
            homeAppCount.value = runCatching { repository.countApps() }.getOrDefault(0)
        }
    }

    fun setOpenKeyboard(enabled: Boolean) {
        prefs.openKeyboardOnDrawer = enabled
    }

    fun setDrawerBlur(percent: Int) {
        prefs.drawerBlurPercent = percent
    }

    fun setHomeFade(percent: Int) {
        prefs.homeFadePercent = percent
    }

    fun setBingEnabled(enabled: Boolean) {
        prefs.bingWallpaperEnabled = enabled
        BingWallpaperScheduler.sync(context, prefs)
        if (enabled) {
            BingWallpaperScheduler.refreshNow(context, prefs.bingUnmeteredOnly)
        } else {
            wallpaperStore.clear()
        }
    }

    fun setUnmeteredOnly(enabled: Boolean) {
        prefs.bingUnmeteredOnly = enabled
        BingWallpaperScheduler.sync(context, prefs)
        prefs.notifyIconsChanged()
    }

    fun refreshBing() {
        prefs.bingLastError = ""
        BingWallpaperScheduler.refreshNow(context, prefs.bingUnmeteredOnly)
        prefs.notifyIconsChanged()
    }

    fun setStyledIcons(enabled: Boolean) {
        coordinator.setStyledIcons(enabled)
    }

    fun setStrengthPercent(percent: Int) {
        coordinator.setStrength(SettingsLogic.percentToStrength(percent))
    }

    fun setIconStyle(styleId: String) {
        val style = IconStyle.fromStorage(styleId)
        prefs.iconStyle = style
        latestIconStyleId = style.storageValue
        viewModelScope.launch(Dispatchers.IO) {
            iconStyleMutex.withLock {
                if (!SettingsLogic.shouldApplyQueuedStyle(style.storageValue, latestIconStyleId)) {
                    return@withLock
                }
                runCatching { coordinator.setIconStyle(style) }
            }
        }
    }

    fun restyleIconsNow() {
        prefs.wallpaperStyleHash = null
        monitor.applyNow()
    }

    fun cancelRestyle() {
        generator.cancel()
    }

    fun applyThemeNow(onStarted: () -> Unit, onDone: () -> Unit) {
        monitor.applyNow(onStarted, onDone)
    }

    fun toggleGreyscale() {
        GreyscaleEntry.launch(context)
        onScreenResumed()
    }

    fun greyscaleAccessIntent(): Intent {
        val detail = Intent("android.settings.NOTIFICATION_POLICY_ACCESS_DETAIL_SETTINGS")
            .putExtra("android.provider.extra.APP_PACKAGE", context.packageName)
            .setData(Uri.parse("package:${context.packageName}"))
        return if (detail.resolveActivity(context.packageManager) != null) {
            detail
        } else {
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        }
    }

    fun androidSettingsIntent(): Intent = Intent(Settings.ACTION_SETTINGS)

    fun defaultHomeIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)

    fun choosePhotoIntent(uri: Uri): Intent {
        return Intent(Intent.ACTION_SEND)
            .setClassName(context.packageName, Wallpaper.ACTIVITY_CLASS)
            .setType(context.contentResolver.getType(uri) ?: "image/*")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply {
                clipData = android.content.ClipData.newUri(context.contentResolver, "wallpaper", uri)
            }
    }

    private fun snapshot(progress: GenerationProgress, homeAppCount: Int): SettingsUi {
        val colors = colors()
        val styleId = SettingsLogic.resolveIconStyleId(prefs.iconStyle.storageValue)
        val now = System.currentTimeMillis()
        val main = MainSettingsState(
            colors = colors,
            wallpaperSummary = SettingsLogic.wallpaperSummary(
                prefs.bingWallpaperEnabled,
                prefs.homeFadePercent
            ),
            iconsSummary = SettingsLogic.iconsSummary(styleId, prefs.wallpaperStyledIcons),
            homeAppCount = homeAppCount,
            openKeyboardOnDrawer = prefs.openKeyboardOnDrawer,
            drawerBlurPercent = prefs.drawerBlurPercent,
            greyscale = greyscaleDisplay(),
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE
        )
        val wallpaper = WallpaperSettingsState(
            colors = colors,
            bingEnabled = prefs.bingWallpaperEnabled,
            unmeteredOnly = prefs.bingUnmeteredOnly,
            homeFadePercent = prefs.homeFadePercent,
            bingStatus = SettingsLogic.bingStatusLine(
                prefs.bingUpdatedAtMillis,
                prefs.bingLastError,
                now
            )
        )
        val icons = IconsSettingsState(
            colors = colors,
            styleId = styleId,
            styledIcons = prefs.wallpaperStyledIcons,
            strengthPercent = SettingsLogic.strengthToPercent(prefs.wallpaperStyleStrength),
            restyleStatus = SettingsLogic.restyleStatusLine(prefs.iconsRestyledAtMillis, now),
            restyling = progress.running,
            restyleCurrent = SettingsLogic.restyleCompletedCount(progress.succeeded),
            restyleTotal = progress.total
        )
        return SettingsUi(
            main = main,
            wallpaper = wallpaper,
            icons = icons,
            newsPalette = NewsBridge.palette(themeController.active())
        )
    }

    private fun colors(): SettingsColors {
        val palette = NewsBridge.palette(themeController.active())
        return SettingsColors(
            background = palette.background,
            backgroundEnd = palette.backgroundEnd,
            card = palette.card,
            text = palette.text,
            muted = palette.muted,
            accent = palette.accent,
            onAccent = palette.onAccent
        )
    }

    private fun greyscaleDisplay(): GreyscaleDisplay {
        return when (GreyscaleEntry.status(context)) {
            GreyscaleLogic.Status.On -> GreyscaleDisplay.On
            GreyscaleLogic.Status.Off -> GreyscaleDisplay.Off
            GreyscaleLogic.Status.NeedsAccess -> GreyscaleDisplay.NeedsAccess
            GreyscaleLogic.Status.Unsupported -> GreyscaleDisplay.NeedsAndroid15
        }
    }
}
