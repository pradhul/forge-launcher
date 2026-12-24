package com.sduduzog.slimlauncher

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.sduduzog.slimlauncher.databinding.MainActivityBinding
import com.sduduzog.slimlauncher.icons.GenerationMode
import com.sduduzog.slimlauncher.icons.IconPackGenerator
import com.sduduzog.slimlauncher.icons.IconPackStore
import com.sduduzog.slimlauncher.icons.IconPreferences
import com.sduduzog.slimlauncher.icons.InstalledAppsQuery
import com.sduduzog.slimlauncher.icons.PackCreateSpec
import com.sduduzog.slimlauncher.icons.PackThemeExtractor
import com.sduduzog.slimlauncher.icons.StylePreset
import com.sduduzog.slimlauncher.wallpaper.BingWallpaperApplier
import com.sduduzog.slimlauncher.wallpaper.WallpaperThemeMonitor
import java.io.File
import com.sduduzog.slimlauncher.utils.BaseFragment
import com.sduduzog.slimlauncher.utils.HomeWatcher
import com.sduduzog.slimlauncher.utils.IPublisher
import com.sduduzog.slimlauncher.utils.ISubscriber
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject


@AndroidEntryPoint
class MainActivity : AppCompatActivity(),
        SharedPreferences.OnSharedPreferenceChangeListener,
        HomeWatcher.OnHomePressedListener, IPublisher {

    private lateinit var settings: SharedPreferences
    private lateinit var navigator: NavController
    private lateinit var homeWatcher: HomeWatcher
    private lateinit var binding: MainActivityBinding
    private val subscribers: MutableSet<BaseFragment> = mutableSetOf()

    @Inject lateinit var iconPackStore: IconPackStore
    @Inject lateinit var iconPackGenerator: IconPackGenerator
    @Inject lateinit var iconPreferences: IconPreferences
    @Inject lateinit var installedAppsQuery: InstalledAppsQuery
    @Inject lateinit var packThemeExtractor: PackThemeExtractor
    @Inject lateinit var wallpaperThemeMonitor: WallpaperThemeMonitor
    private val backPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            dispatchBack()
        }
    }

    override fun attachSubscriber(s: ISubscriber) {
        subscribers.add(s as BaseFragment)
    }

    override fun detachSubscriber(s: ISubscriber) {
        subscribers.remove(s as BaseFragment)
    }

    private fun dispatchBack() {
        for (s in subscribers) if (s.onBack()) return
        completeBackAction()
    }

    private fun dispatchHome() {
        for (s in subscribers) s.onHome()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        binding = MainActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.clipToPadding = false
        binding.root.clipChildren = false
        wallpaperThemeMonitor.start()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
                val insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout()
                )
                view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
                windowInsets
            }
            ViewCompat.requestApplyInsets(binding.root)
        }
        settings = getSharedPreferences(getString(R.string.prefs_settings), MODE_PRIVATE)
        settings.registerOnSharedPreferenceChangeListener(this)
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navigator = navHostFragment.navController
        homeWatcher = HomeWatcher(this)
        homeWatcher.setOnHomePressedListener(this)
        onBackPressedDispatcher.addCallback(this, backPressedCallback)
        maybeStartDebugPack(intent)
        maybeOpenZenRuleSettings(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (maybeStartDebugPack(intent)) return
        if (maybeOpenZenRuleSettings(intent)) return
        goHome()
    }

    /**
     * Modes opens this activity via android.app.action.AUTOMATIC_ZEN_RULE.
     * Show Forge settings; do not toggle greyscale.
     */
    private fun maybeOpenZenRuleSettings(intent: Intent?): Boolean {
        if (intent?.action != ACTION_AUTOMATIC_ZEN_RULE) return false
        if (!::navigator.isInitialized) return true
        if (navigator.currentDestination?.id == R.id.settingsFragment) return true
        if (navigator.currentDestination?.id != R.id.homeFragment) {
            navigator.popBackStack(R.id.homeFragment, false)
        }
        if (navigator.currentDestination?.id == R.id.homeFragment) {
            navigator.navigate(R.id.action_homeFragment_to_settingsFragment)
        }
        return true
    }

    /**
     * Debug-only hook so emulator verification can generate an on-device
     * style pack (e.g. neon) without fighting System UI ANR dialogs.
     */
    private fun maybeStartDebugPack(intent: Intent?): Boolean {
        if (!BuildConfig.DEBUG) return false
        if (intent?.getBooleanExtra(EXTRA_USE_STOCK, false) == true) {
            iconPreferences.revertToStock()
            return false
        }
        val customPath = intent?.getStringExtra(EXTRA_CUSTOM_STYLE)
        if (!customPath.isNullOrBlank()) {
            val bytes = runCatching { File(customPath).readBytes() }.getOrNull() ?: return false
            iconPreferences.wallpaperStyledIcons = true
            iconPreferences.wallpaperStyleHash = null
            val spec = PackCreateSpec(
                name = "Wallpaper",
                stylePrompt = "Wallpaper",
                generatorMode = GenerationMode.ON_DEVICE,
                stylePresetId = StylePreset.WALLPAPER_ID,
                styleStrength = iconPreferences.wallpaperStyleStrength,
                customStyleBytes = bytes,
                fixedId = com.sduduzog.slimlauncher.wallpaper.WallpaperPackLogic.PACK_ID
            )
            val pack = iconPackStore.createPack(spec)
            packThemeExtractor.ensureTheme(pack.id)
            iconPreferences.applyPack(pack.id)
            iconPackGenerator.startPack(pack, installedAppsQuery.load())
            return true
        }
        if (intent?.hasExtra(EXTRA_DRAWER_BLUR) == true) {
            iconPreferences.drawerBlurPercent = intent.getIntExtra(EXTRA_DRAWER_BLUR, 50)
        }
        val wallpaperPath = intent?.getStringExtra(EXTRA_SET_WALLPAPER)
        if (!wallpaperPath.isNullOrBlank()) {
            val bitmap = runCatching { BitmapFactory.decodeFile(wallpaperPath) }.getOrNull()
            if (bitmap != null) {
                BingWallpaperApplier.setWallpaper(this, bitmap)
                wallpaperThemeMonitor.refreshFromSystem()
            }
        }
        if (intent?.getStringExtra(EXTRA_GENERATE_PRESET) != null) {
            wallpaperThemeMonitor.refreshFromSystem()
            return true
        }
        return false
    }

    override fun onResume() {
        super.onResume()
        overridePendingTransition(R.anim.forge_fade_in, R.anim.forge_fade_out)
        showSystemUI()
        wallpaperThemeMonitor.onHostResume()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        wallpaperThemeMonitor.onUiModeChanged()
    }

    override fun onStart() {
        super.onStart()
        homeWatcher.startWatch()
    }

    override fun onStop() {
        super.onStop()
        homeWatcher.stopWatch()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) showSystemUI()
    }


    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, s: String?) {
        // Theme now comes from the wallpaper. Status bar is always shown.
    }

    override fun getTheme(): Resources.Theme {
        val theme = super.getTheme()
        theme.applyStyle(R.style.AppTheme, true)
        return theme
    }

    override fun onHomePressed() {
        goHome()
    }

    private fun goHome() {
        if (::navigator.isInitialized) {
            navigator.popBackStack(R.id.homeFragment, false)
        }
        dispatchHome()
    }

    private fun showSystemUI() {
        if (!::binding.isInitialized) return
        WindowCompat.getInsetsController(window, binding.root)
            .show(WindowInsetsCompat.Type.statusBars())
    }

    companion object {
        const val ACTION_AUTOMATIC_ZEN_RULE = "android.app.action.AUTOMATIC_ZEN_RULE"
        const val EXTRA_GENERATE_PRESET = "forge_generate_preset"
        const val EXTRA_USE_STOCK = "forge_use_stock"
        const val EXTRA_CUSTOM_STYLE = "forge_custom_style"
        const val EXTRA_SET_WALLPAPER = "forge_set_wallpaper"
        const val EXTRA_DRAWER_BLUR = "forge_drawer_blur"
        const val EXTRA_OPEN_DRAWER = "forge_open_drawer"
    }

    private fun completeBackAction() {
        backPressedCallback.isEnabled = false
        onBackPressedDispatcher.onBackPressed()
        backPressedCallback.isEnabled = true
    }
}
