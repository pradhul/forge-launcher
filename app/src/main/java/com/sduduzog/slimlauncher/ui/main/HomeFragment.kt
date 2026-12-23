package com.sduduzog.slimlauncher.ui.main

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserManager
import android.content.pm.LauncherApps.ShortcutQuery
import android.view.WindowManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import com.sduduzog.slimlauncher.diag.AboutDebugLog
import com.sduduzog.slimlauncher.ui.home.AppPopupAction
import com.sduduzog.slimlauncher.ui.home.AppPopupLogic
import com.sduduzog.slimlauncher.ui.home.AppPopupOverlay
import com.sduduzog.slimlauncher.ui.home.AppPopupState
import com.sduduzog.slimlauncher.ui.home.AppShortcut
import com.sduduzog.slimlauncher.ui.home.AppShortcutLogic
import com.sduduzog.slimlauncher.ui.home.HomeGridLogic
import com.sduduzog.slimlauncher.news.NewsPage
import com.sduduzog.slimlauncher.widgets.PageSwipeLogic
import com.sduduzog.slimlauncher.widgets.WidgetsPage
import androidx.activity.result.contract.ActivityResultContracts
import com.sduduzog.slimlauncher.ui.home.DrawerGestureLogic
import com.sduduzog.slimlauncher.ui.home.DrawerIme
import com.sduduzog.slimlauncher.ui.home.DrawerWindowLogic
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import android.widget.LinearLayout
import android.view.ViewGroup.LayoutParams
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.GestureDetectorCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.Navigation
import com.sduduzog.slimlauncher.R
import com.sduduzog.slimlauncher.adapters.HomeAdapter
import com.sduduzog.slimlauncher.databinding.HomeFragmentBinding
import com.sduduzog.slimlauncher.icons.AppIconResolver
import com.sduduzog.slimlauncher.icons.IconPreferences
import com.sduduzog.slimlauncher.icons.PackThemeController
import com.sduduzog.slimlauncher.models.HomeApp
import com.sduduzog.slimlauncher.models.MainViewModel
import com.sduduzog.slimlauncher.ui.home.AppDrawerOverlay
import com.sduduzog.slimlauncher.ui.home.AppDrawerViewModel
import com.sduduzog.slimlauncher.ui.icons.ForgeTheme
import com.sduduzog.slimlauncher.wallpaper.DrawerBlurLogic
import com.sduduzog.slimlauncher.wallpaper.DrawerBlurWindow
import com.sduduzog.slimlauncher.wallpaper.DrawerMotionLogic
import com.sduduzog.slimlauncher.wallpaper.HomeChromeLogic
import com.sduduzog.slimlauncher.wallpaper.LauncherFadeLogic
import com.sduduzog.slimlauncher.wallpaper.WallpaperBitmapStore
import com.sduduzog.slimlauncher.wallpaper.WallpaperSnapshotter
import com.sduduzog.slimlauncher.wallpaper.WallpaperThemeLogic
import com.sduduzog.slimlauncher.utils.BaseFragment
import com.sduduzog.slimlauncher.utils.OnLaunchAppListener
import com.sduduzog.slimlauncher.data.model.App
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

@AndroidEntryPoint
class HomeFragment : BaseFragment(), OnLaunchAppListener {

    private var _binding: HomeFragmentBinding? = null
    private val binding get() = _binding
    private val viewModel: MainViewModel by viewModels()
    private val drawerViewModel: AppDrawerViewModel by viewModels()
    private lateinit var adapter: HomeAdapter
    private var drawerOpen by mutableStateOf(false)
    /** Backdrop for the current/last drawer open; latched in openDrawer(). */
    private var drawerMode by mutableStateOf(DrawerBlurLogic.BackdropMode.COLOR_SCRIM)
    /** Backdrop for the current widgets page open; latched in openWidgets(). */
    private var widgetsMode = DrawerBlurLogic.BackdropMode.COLOR_SCRIM
    /** Backdrop for the current news page open; latched in openNews(). */
    private var newsMode = DrawerBlurLogic.BackdropMode.COLOR_SCRIM
    private var homeApps: List<HomeApp> = emptyList()
    private var closeDrawerAction: Runnable? = null

    @Inject
    lateinit var iconResolver: AppIconResolver

    @Inject
    lateinit var themeController: PackThemeController

    @Inject
    lateinit var iconPreferences: IconPreferences

    @Inject
    lateinit var wallpaperThemeMonitor: com.sduduzog.slimlauncher.wallpaper.WallpaperThemeMonitor

    @Inject
    lateinit var wallpaperSnapshotter: WallpaperSnapshotter

    private var statusBarPx = 0
    private var navBarPx = 0
    private var chromeSeq = 0
    private var lastChromePlan: HomeChromeLogic.Plan? = null
    private var lastChromeKey: String? = null
    private val homeChromeListener = { requestHomeChrome() }

    private lateinit var receiver: BroadcastReceiver
    private var widgetsPage: WidgetsPage? = null
    private var widgetsOpen = false
    private var newsPage: NewsPage? = null
    private var newsOpen = false
    private var homePopup by mutableStateOf<AppPopupState?>(null)
    private val pickWidget = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        widgetsPage?.onPickResult(it.resultCode == android.app.Activity.RESULT_OK, it.data)
    }
    private val bindWidget = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        widgetsPage?.onBindResult(it.resultCode == android.app.Activity.RESULT_OK)
    }
    private val configureWidget = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        widgetsPage?.onConfigureResult(it.resultCode == android.app.Activity.RESULT_OK)
    }
    private val blurEnabledListener = java.util.function.Consumer<Boolean> { syncWindowBlur() }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = HomeFragmentBinding.inflate(inflater, container, false)
        adapter = HomeAdapter(
            this,
            iconResolver,
            onLongPressReady = { app, view -> showHomePopup(app, view) },
            onDragStarted = { homePopup = null },
            onReorder = { viewModel.reorder(it) }
        )
        binding!!.homeFragmentList.setHasFixedSize(true)
        binding!!.homeFragmentList.setItemViewCacheSize(16)
        binding!!.homeFragmentList.adapter = adapter
        adapter.attachDrag(binding!!.homeFragmentList)
        val density = resources.displayMetrics.density
        val rowPx = (HomeGridLogic.ROW_DP * density).toInt()
        val approxGrid = (resources.displayMetrics.heightPixels - (220 * density).toInt())
            .coerceAtLeast(rowPx)
        adapter.setViewportRows(HomeGridLogic.viewportRows(approxGrid, rowPx))
        binding!!.homeFragmentList.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            val measuredRow = v.resources.getDimensionPixelSize(R.dimen.home_row_height)
            val content = v.height - v.paddingBottom
            // Rows are exactly home_row_height tall; push the leftover above
            // the top row so the bottom row sits on the bottom edge.
            val top = HomeGridLogic.bottomAnchorPadding(content, measuredRow)
            if (v.paddingTop != top) v.post { v.updatePadding(top = top) }
            adapter.setViewportRows(HomeGridLogic.viewportRows(content, measuredRow))
            requestHomeChrome()
        }
        applyNavigationInsets()
        viewModel.apps.observe(viewLifecycleOwner) { list ->
            homeApps = list.orEmpty()
            adapter.setItems(homeApps)
            if (!drawerOpen) {
                binding!!.homeFragmentEmpty.isVisible = homeApps.isEmpty()
            }
            requestHomeChrome()
        }
        viewModel.seedDefaultsIfNeeded()
        setEventListeners()
        binding!!.homeFragmentOverflow.setOnClickListener { showOverflowMenu(it) }
        binding!!.homeFragmentDrawerHandle.setOnClickListener { openDrawer() }
        setupDrawerOverlay()
        setupWidgets()
        setupNews()
        setupAppPopup()
        setupGestures()
        observeIconRevision()
        applyLauncherTheme()
        return binding!!.root
    }

    /**
     * The launcher draws edge-to-edge (targetSdk 36). Keep the drawer handle
     * (and so the bottom row above it) clear of a 3-button navigation bar;
     * a gesture pill keeps sharing the handle's strip as before.
     */
    private fun applyNavigationInsets() {
        val root = binding!!.root
        root.clipToPadding = false
        root.clipChildren = false
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            navBarPx = bars.bottom
            statusBarPx = bars.top
            val margin = HomeGridLogic.handleBottomMargin(navBarPx, resources.displayMetrics.density)
            binding?.homeFragmentDrawerHandle?.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                if (bottomMargin != margin) bottomMargin = margin
            }
            applyHomeScrims()
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun setupDrawerOverlay() {
        val overlay = binding!!.homeFragmentDrawer
        overlay.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        overlay.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        overlay.setContent {
            val state by drawerViewModel.ui.collectAsStateWithLifecycle()
            ForgeTheme(theme = state.theme, drawerScrim = true) {
                AppDrawerOverlay(
                    visible = drawerOpen,
                    state = state,
                    mode = drawerMode,
                    onQueryChange = drawerViewModel::onQueryChange,
                    onLaunch = { app ->
                        drawerViewModel.recordLaunch(app)
                        launchInstalled(app)
                        closeDrawer()
                    },
                    onPin = { app ->
                        if (HomeGridLogic.canAdd(homeApps.size)) {
                            viewModel.pin(app)
                        } else {
                            android.widget.Toast.makeText(
                                requireContext(),
                                R.string.home_grid_full,
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onUnpin = { viewModel.unpin(it.packageName, it.activityName, it.userSerial) },
                    onAppInfo = ::openAppInfo,
                    onRegenerate = drawerViewModel::regenerate,
                    onUninstall = ::uninstall,
                    onShortcuts = ::loadShortcuts,
                    onLaunchShortcut = ::launchShortcut,
                    onCanUninstall = ::canUninstall,
                    onClose = { closeDrawer() }
                )
            }
        }
        overlay.visibility = DrawerWindowLogic.overlayVisibility(false)
    }

    private fun setupGestures() {
        val density = resources.displayMetrics.density
        val longPress = GestureDetectorCompat(
            requireContext(),
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent): Boolean = true
                override fun onLongPress(e: MotionEvent) {
                    if (!drawerOpen && !swipeCommitted) showHomeMenu()
                }
            }
        )
        val swipe = View.OnTouchListener { _, event ->
            handleHomeSwipe(event, density)
            false
        }
        binding!!.root.setOnTouchListener { v, event ->
            longPress.onTouchEvent(event)
            swipe.onTouch(v, event)
            true
        }
        binding!!.homeFragmentList.setOnTouchListener(swipe)
    }

    private var swipeDownX = 0f
    private var swipeDownY = 0f
    private var swipeCommitted = false
    private var swipeVelocity: android.view.VelocityTracker? = null

    /** Commits on movement (not fling end): one short swipe up opens the drawer. */
    private fun handleHomeSwipe(event: MotionEvent, density: Float) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeDownX = event.rawX
                swipeDownY = event.rawY
                swipeCommitted = false
                swipeVelocity?.recycle()
                swipeVelocity = android.view.VelocityTracker.obtain().also { it.addMovement(event) }
            }
            MotionEvent.ACTION_MOVE -> {
                swipeVelocity?.addMovement(event)
                if (swipeCommitted || drawerOpen || widgetsOpen || newsOpen || adapter.isDragging() || homePopup != null) return
                val dx = event.rawX - swipeDownX
                val dy = event.rawY - swipeDownY
                if (PageSwipeLogic.opensWidgets(dx, dy, density)) {
                    swipeCommitted = true
                    openWidgets()
                } else if (PageSwipeLogic.opensNews(dx, dy, density)) {
                    swipeCommitted = true
                    openNews()
                } else if (DrawerGestureLogic.shouldOpenOnMove(dy, dx, density)) {
                    swipeCommitted = true
                    openDrawer()
                } else if (dy > DrawerGestureLogic.COMMIT_DP * 2 * density && DrawerGestureLogic.isVertical(dx, dy)) {
                    swipeCommitted = true
                    expandNotificationShade()
                }
            }
            MotionEvent.ACTION_UP -> {
                val tracker = swipeVelocity
                tracker?.addMovement(event)
                tracker?.computeCurrentVelocity(1000)
                if (!swipeCommitted && !drawerOpen && homePopup == null &&
                    !adapter.isDragging() && tracker != null &&
                    DrawerGestureLogic.shouldOpenOnRelease(
                        event.rawY - swipeDownY,
                        event.rawX - swipeDownX,
                        tracker.yVelocity,
                        density
                    )
                ) {
                    openDrawer()
                }
                tracker?.recycle()
                swipeVelocity = null
            }
            MotionEvent.ACTION_CANCEL -> {
                swipeVelocity?.recycle()
                swipeVelocity = null
            }
        }
    }


    private fun observeIconRevision() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.iconRevision.collect {
                    applyLauncherTheme()
                    adapter.rebindIcons()
                    if (!drawerOpen) drawerViewModel.refreshInstalled(force = true)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // No syncWindowBlur() here: chrome emits often and rewriting
                // window attributes each time made the drawer flicker. The
                // slider lives in Settings, so onResume picks up its value.
                iconPreferences.chrome.collect {
                    applyLauncherTheme()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wm = requireContext().getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.addCrossWindowBlurEnabledListener(
                ContextCompat.getMainExecutor(requireContext()),
                blurEnabledListener
            )
        }
        widgetsPage?.start()
        wallpaperThemeMonitor.addHomeChromeListener(homeChromeListener)
        receiver = ClockReceiver()
        ContextCompat.registerReceiver(
            requireContext(),
            receiver,
            IntentFilter(Intent.ACTION_TIME_TICK),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    override fun getFragmentView(): ViewGroup = binding!!.root

    override fun onResume() {
        super.onResume()
        updateClock()
        applyLauncherTheme()
        // Re-assert the window blur on every return: home at rest must be 0
        // even if a close callback was skipped while we were away.
        syncWindowBlur(force = true)
        wallpaperThemeMonitor.onHostResume()
        adapter.rebindIcons()
        if (!drawerOpen) {
            drawerViewModel.refreshBackdrop()
            drawerViewModel.refreshInstalled(force = false)
        }
        val launch = activity?.intent
        if (com.sduduzog.slimlauncher.BuildConfig.DEBUG &&
            launch?.getBooleanExtra(com.sduduzog.slimlauncher.MainActivity.EXTRA_OPEN_DRAWER, false) == true
        ) {
            launch.removeExtra(com.sduduzog.slimlauncher.MainActivity.EXTRA_OPEN_DRAWER)
            binding?.root?.post { openDrawer() }
        }
    }

    override fun onStop() {
        super.onStop()
        clearWindowBlur()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wm = context?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            wm?.removeCrossWindowBlurEnabledListener(blurEnabledListener)
        }
        activity?.unregisterReceiver(receiver)
        wallpaperThemeMonitor.removeHomeChromeListener(homeChromeListener)
        widgetsPage?.stop()
    }

    override fun applySystemBarAppearance(legacyThemeId: Int) {
        lastChromePlan?.let { applyHomeChromePlan(it) }
    }

    private fun setEventListeners() {
        binding!!.homeFragmentTime.setOnClickListener {
            try {
                val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                launchActivity(it, intent)
            } catch (_: ActivityNotFoundException) {
            }
        }
        binding!!.homeFragmentDate.setOnClickListener {
            try {
                val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                val intent = Intent(Intent.ACTION_VIEW, builder.build())
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                launchActivity(it, intent)
            } catch (_: ActivityNotFoundException) {
            }
        }
    }

    private fun updateClock() {
        val date = Date()
        val fWatchTime = DateFormat.getTimeInstance(DateFormat.SHORT)
        binding?.homeFragmentTime?.text = fWatchTime.format(date)
        binding?.homeFragmentDate?.text = HomeDateFormat.format(date)
    }

    override fun onLaunch(app: HomeApp, view: View) {
        drawerViewModel.recordLaunch(App.from(app))
        launchComponent(app.packageName, app.activityName, app.userSerial, view)
    }

    private fun launchInstalled(app: App) {
        val view = binding?.root ?: return
        launchComponent(app.packageName, app.activityName, app.userSerial, view)
    }

    private fun launchComponent(
        packageName: String,
        activityName: String,
        userSerial: Long,
        view: View
    ) {
        try {
            val manager = requireContext().getSystemService(Context.USER_SERVICE) as UserManager
            val launcher = requireContext().getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val componentName = ComponentName(packageName, activityName)
            val userHandle = manager.getUserForSerialNumber(userSerial)
            launcher.startMainActivity(componentName, userHandle, view.clipBounds, null)
        } catch (_: Exception) {
        }
    }

    private fun openAppInfo(app: App) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.fromParts("package", app.packageName, null)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun setupWidgets() {
        val container = binding!!.homeFragmentWidgets
        widgetsPage = WidgetsPage(requireActivity(), container, object : WidgetsPage.Callbacks {
            override fun launchPick(intent: Intent) = pickWidget.launch(intent)
            override fun launchBind(intent: Intent) = bindWidget.launch(intent)
            override fun launchConfigure(intent: Intent) = configureWidget.launch(intent)
            override fun onCloseRequested() = closeWidgets()
        }, appIcon = { pkg, serial ->
            val launcher = requireContext().getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val um = requireContext().getSystemService(Context.USER_SERVICE) as android.os.UserManager
            val user = um.getUserForSerialNumber(serial)
            val activityName = user?.let { u ->
                runCatching { launcher.getActivityList(pkg, u).firstOrNull()?.componentName?.className }.getOrNull()
            }
            activityName?.let { iconResolver.resolveBitmap(pkg, it, serial) }
        }).also { it.reload() }
    }

    override fun onDestroyView() {
        widgetsPage?.destroy()
        widgetsPage = null
        newsPage?.destroy()
        newsPage = null
        cancelCloseDrawer()
        DrawerIme.hide(binding?.homeFragmentDrawer)
        clearWindowBlur()
        super.onDestroyView()
        _binding = null
    }

    private fun openWidgets() {
        if (widgetsOpen || drawerOpen || newsOpen) return
        val page = widgetsPage ?: return
        val container = binding?.homeFragmentWidgets ?: return
        widgetsOpen = true
        widgetsMode = latchBackdropMode()
        page.applyTheme(themeController.active(), drawerViewModel.ui.value.backdrop)
        page.setPageVisible(true)
        container.visibility = View.VISIBLE
        val w = container.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        container.translationX = w.toFloat()
        container.animate().translationX(0f)
            .setDuration(DrawerMotionLogic.ANIM_MS.toLong())
            .setInterpolator(android.view.animation.DecelerateInterpolator())
            .start()
        setHomeChromeVisible(false)
        syncWindowBlur()
    }

    private fun closeWidgets() {
        if (!widgetsOpen) return
        widgetsOpen = false
        widgetsPage?.setPageVisible(false)
        widgetsPage?.exitEdit()
        val container = binding?.homeFragmentWidgets ?: return
        container.animate().translationX(container.width.toFloat())
            .setDuration(DrawerMotionLogic.ANIM_MS.toLong())
            .setInterpolator(android.view.animation.AccelerateInterpolator())
            .withEndAction {
                if (!widgetsOpen) {
                    container.visibility = View.GONE
                    setHomeChromeVisible(true)
                }
            }.start()
        syncWindowBlur()
    }

    private fun setupNews() {
        val container = binding!!.homeFragmentNews
        newsPage = NewsPage(requireActivity(), container) { closeNews() }
    }

    private fun openNews() {
        if (newsOpen || widgetsOpen || drawerOpen) return
        val page = newsPage ?: return
        val container = binding?.homeFragmentNews ?: return
        newsOpen = true
        newsMode = latchBackdropMode()
        page.applyTheme(themeController.active(), drawerViewModel.ui.value.backdrop)
        container.visibility = View.VISIBLE
        val w = container.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        container.translationX = -w.toFloat()
        container.animate().translationX(0f)
            .setDuration(DrawerMotionLogic.ANIM_MS.toLong())
            .setInterpolator(android.view.animation.DecelerateInterpolator())
            .start()
        setHomeChromeVisible(false)
        syncWindowBlur()
    }

    private fun closeNews() {
        if (!newsOpen) return
        newsOpen = false
        val container = binding?.homeFragmentNews ?: return
        container.animate().translationX(-container.width.toFloat())
            .setDuration(DrawerMotionLogic.ANIM_MS.toLong())
            .setInterpolator(android.view.animation.AccelerateInterpolator())
            .withEndAction {
                if (!newsOpen) {
                    container.visibility = View.GONE
                    setHomeChromeVisible(true)
                }
            }.start()
        syncWindowBlur()
    }

    private fun setupAppPopup() {
        val overlay = binding!!.homeFragmentRing
        overlay.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        overlay.setContent {
            val theme by drawerViewModel.ui.collectAsStateWithLifecycle()
            val current = homePopup
            ForgeTheme(theme = theme.theme, drawerScrim = true) {
                if (current != null) {
                    AppPopupOverlay(
                        state = current,
                        onAction = { action ->
                            val app = current.app
                            homePopup = null
                            when (action) {
                                is AppPopupAction.AppInfo -> openAppInfo(app)
                                is AppPopupAction.Home -> {
                                    if (current.onHome) {
                                        viewModel.unpin(app.packageName, app.activityName, app.userSerial)
                                    } else {
                                        viewModel.pin(app)
                                    }
                                }
                                is AppPopupAction.Uninstall -> uninstall(app)
                                is AppPopupAction.Shortcut -> launchShortcut(action.shortcut)
                            }
                        },
                        onDismiss = { homePopup = null }
                    )
                }
            }
            overlay.visibility = if (current != null) View.VISIBLE else View.GONE
        }
    }

    private fun showHomePopup(app: HomeApp, iconView: View) {
        if (drawerOpen) return
        val overlay = binding?.homeFragmentRing ?: return
        val icon = IntArray(2).also { iconView.getLocationOnScreen(it) }
        val origin = IntArray(2).also { binding!!.root.getLocationOnScreen(it) }
        val center = androidx.compose.ui.geometry.Offset(
            icon[0] - origin[0] + iconView.width / 2f,
            icon[1] - origin[1] + iconView.height / 2f
        )
        iconView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        overlay.visibility = View.VISIBLE
        val model = App.from(app)
        homePopup = AppPopupState(
            app = model,
            onHome = HomeGridLogic.isOnHome(
                homeApps, app.packageName, app.activityName, app.userSerial
            ),
            canUninstall = canUninstall(model),
            shortcuts = loadShortcuts(model),
            anchor = center
        )
    }

    private fun loadShortcuts(app: App): List<AppShortcut> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return try {
            val launcher = requireContext().getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val manager = requireContext().getSystemService(Context.USER_SERVICE) as UserManager
            val user = try {
                manager.getUserForSerialNumber(app.userSerial)
            } catch (_: Exception) {
                null
            } ?: Process.myUserHandle()
            val query = ShortcutQuery().setPackage(app.packageName).setQueryFlags(
                ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    ShortcutQuery.FLAG_MATCH_MANIFEST or
                    ShortcutQuery.FLAG_MATCH_PINNED
            )
            AppShortcutLogic.visible(
                launcher.getShortcuts(query, user).orEmpty().map { info ->
                    AppShortcut(
                        id = info.id,
                        packageName = info.`package`,
                        userSerial = app.userSerial,
                        label = (info.shortLabel ?: info.longLabel)?.toString().orEmpty()
                    )
                }
            )
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun launchShortcut(shortcut: AppShortcut) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        try {
            val launcher = requireContext().getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val manager = requireContext().getSystemService(Context.USER_SERVICE) as UserManager
            val user = try {
                manager.getUserForSerialNumber(shortcut.userSerial)
            } catch (_: Exception) {
                null
            } ?: Process.myUserHandle()
            launcher.startShortcut(shortcut.packageName, shortcut.id, null, null, user)
        } catch (_: Exception) {
        }
    }

    private fun uninstall(app: App) {
        runCatching {
            startActivity(
                Intent(Intent.ACTION_DELETE, android.net.Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun canUninstall(app: App): Boolean {
        return try {
            val flags = requireContext().packageManager.getApplicationInfo(app.packageName, 0).flags
            AppPopupLogic.canUninstall(flags)
        } catch (_: Exception) {
            false
        }
    }

    private fun showHomeAppActions(app: HomeApp) {
        val canRegen = drawerViewModel.ui.value.canRegenerate
        val options = buildList {
            add(getString(R.string.home_action_remove))
            add(getString(R.string.home_action_app_info))
            if (canRegen) add(getString(R.string.home_action_regenerate))
        }
        AlertDialog.Builder(requireContext())
            .setTitle(app.appNickname ?: app.appName)
            .setItems(options.toTypedArray()) { _, which ->
                when (options[which]) {
                    getString(R.string.home_action_remove) -> viewModel.unpin(app)
                    getString(R.string.home_action_app_info) -> openAppInfo(App.from(app))
                    getString(R.string.home_action_regenerate) -> drawerViewModel.regenerate(App.from(app))
                }
            }
            .show()
    }

    private fun showHomeMenu() {
        val anchor = binding?.homeFragmentOverflow ?: binding?.root ?: return
        showOverflowMenu(anchor)
    }

    private fun showOverflowMenu(anchor: View) {
        val theme = themeController.active()
        val content = layoutInflater.inflate(R.layout.overflow_menu, null)
        val list = content.findViewById<LinearLayout>(R.id.overflow_menu_list)
        content.setBackgroundColor(theme.background)
        val popup = PopupWindow(
            content,
            (280 * resources.displayMetrics.density).toInt(),
            LayoutParams.WRAP_CONTENT,
            true
        )
        popup.elevation = 12f
        val items = listOf(
            OverflowItem(
                MENU_APPLY_THEME,
                R.string.menu_apply_theme,
                R.string.menu_apply_theme_desc
            ),
            OverflowItem(MENU_ICON_PACKS, R.string.menu_icon_packs, R.string.menu_icon_packs_desc),
            OverflowItem(
                MENU_WALLPAPER,
                R.string.menu_wallpaper_theme,
                R.string.menu_wallpaper_theme_desc
            ),
            OverflowItem(
                MENU_SETTINGS,
                R.string.menu_launcher_settings,
                R.string.menu_launcher_settings_desc
            ),
            OverflowItem(MENU_ABOUT, R.string.menu_about, R.string.menu_about_desc)
        )
        items.forEach { item ->
            val row = layoutInflater.inflate(R.layout.overflow_menu_item, list, false)
            val title = row.findViewById<TextView>(R.id.overflow_item_title)
            val description = row.findViewById<TextView>(R.id.overflow_item_description)
            title.text = getString(item.title)
            description.text = getString(item.description)
            title.setTextColor(theme.onBackground)
            description.setTextColor((theme.onBackground and 0x00FFFFFF) or 0xB3000000.toInt())
            row.setOnClickListener {
                popup.dismiss()
                when (item.id) {
                    MENU_APPLY_THEME -> applyThemeFromWallpaper()
                    MENU_ICON_PACKS -> openIconPacks()
                    MENU_WALLPAPER -> openWallpaper()
                    MENU_SETTINGS -> openSettings()
                    MENU_ABOUT -> AboutDebugLog.show(this)
                }
            }
            list.addView(row)
        }
        popup.showAsDropDown(anchor)
    }

    private fun applyThemeFromWallpaper() {
        Toast.makeText(requireContext(), R.string.theme_applying, Toast.LENGTH_SHORT).show()
        wallpaperThemeMonitor.applyNow(
            onDone = {
                if (!isAdded) return@applyNow
                Toast.makeText(requireContext(), R.string.theme_applied, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun applyLauncherTheme() {
        val theme = themeController.active()
        val root = binding?.homeFragment ?: return
        root.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        applyHomeScrims()
        val last = lastChromePlan
        if (last != null) {
            applyHomeChromePlan(last)
        } else {
            binding?.homeFragmentTime?.setTextColor(theme.onBackground)
            binding?.homeFragmentDate?.setTextColor(theme.onBackground)
            binding?.homeFragmentEmpty?.setTextColor(theme.onBackground)
            binding?.homeFragmentOverflow?.imageTintList = ColorStateList.valueOf(theme.onBackground)
            adapter.setLabelColor(theme.onBackground)
        }
        requestHomeChrome()
        if (widgetsOpen) {
            widgetsPage?.applyTheme(theme, drawerViewModel.ui.value.backdrop)
        }
        if (newsOpen) {
            newsPage?.applyTheme(theme, drawerViewModel.ui.value.backdrop)
        }
    }

    private fun applyHomeScrims() {
        val views = binding ?: return
        val seed = themeController.active().seed
        val homeFade = iconPreferences.homeFadePercent
        val place = LauncherFadeLogic.scrimPlacement(homeFade, statusBarPx, navBarPx)
        views.homeFragmentTopScrim.isVisible = place.visible
        views.homeFragmentBottomScrim.isVisible = place.visible
        if (!place.visible) {
            views.homeFragmentTopScrim.background = null
            views.homeFragmentBottomScrim.background = null
            views.homeFragmentTopScrim.updateLayoutParams<ConstraintLayout.LayoutParams> {
                topMargin = 0
            }
            views.homeFragmentBottomScrim.updateLayoutParams<ConstraintLayout.LayoutParams> {
                bottomMargin = 0
                height = (140 * resources.displayMetrics.density).toInt()
            }
            return
        }
        views.homeFragmentTopScrim.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(WallpaperThemeLogic.homeClockScrim(seed, homeFade), 0x00000000)
        )
        views.homeFragmentBottomScrim.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x00000000, WallpaperThemeLogic.homeDockScrim(seed, homeFade))
        )
        views.homeFragmentTopScrim.updateLayoutParams<ConstraintLayout.LayoutParams> {
            topMargin = -place.topExtendPx
        }
        views.homeFragmentBottomScrim.updateLayoutParams<ConstraintLayout.LayoutParams> {
            bottomMargin = -place.bottomExtendPx
            height = (140 * resources.displayMetrics.density).toInt() + place.bottomExtendPx
        }
    }

    private fun requestHomeChrome() {
        val views = binding ?: return
        if (views.root.width <= 0) {
            views.root.post { requestHomeChrome() }
            return
        }
        val layout = captureChromeLayout() ?: return
        val override = chromeOverride()
        val key = HomeChromeLogic.cacheKey(
            wallpaperIdentity(),
            HomeChromeLogic.layoutSignature(layout),
            override?.color
        )
        lastChromePlan?.let { cached ->
            if (key == lastChromeKey) {
                applySystemBarIcons(cached)
                return
            }
        }
        val seq = ++chromeSeq
        lifecycleScope.launch {
            val plan = withContext(Dispatchers.Default) {
                val pixels = wallpaperSnapshotter.capture()?.let { bitmapPixels(it) }
                val hints = readWallpaperHints()
                HomeChromeLogic.plan(layout, pixels, hints, override)
            }
            if (seq != chromeSeq || !isAdded || binding == null) return@launch
            lastChromeKey = key
            if (plan == lastChromePlan) {
                applySystemBarIcons(plan)
                return@launch
            }
            lastChromePlan = plan
            applyHomeChromePlan(plan)
        }
    }

    private fun wallpaperIdentity(): String {
        val cached = WallpaperBitmapStore.file(requireContext())
        val bytes = if (cached.isFile) cached.length() else 0L
        val mtime = if (cached.isFile) cached.lastModified() else 0L
        val hints = readWallpaperHints()
        return HomeChromeLogic.wallpaperId(bytes, mtime, hints?.primary, hints?.supportsDarkText)
    }

    private fun chromeOverride(): HomeChromeLogic.Override? {
        val settings = requireContext().getSharedPreferences(
            getString(R.string.prefs_settings),
            Context.MODE_PRIVATE
        )
        val legacy = settings.getInt(getString(R.string.prefs_settings_key_theme), 0)
        if (!HomeChromeLogic.shouldOverride(iconPreferences.themeSourceId, legacy)) return null
        return HomeChromeLogic.Override(themeController.active().onBackground)
    }

    private fun readWallpaperHints(): HomeChromeLogic.WallpaperHints? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        val colors = runCatching {
            WallpaperManager.getInstance(requireContext())
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull() ?: return null
        val darkText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
        } else {
            false
        }
        return HomeChromeLogic.WallpaperHints(
            primary = colors.primaryColor.toArgb(),
            supportsDarkText = darkText
        )
    }

    private fun bitmapPixels(bitmap: Bitmap): HomeChromeLogic.WallpaperPixels {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val argb = IntArray(w * h)
        bitmap.getPixels(argb, 0, w, 0, 0, w, h)
        return HomeChromeLogic.downsample(HomeChromeLogic.WallpaperPixels(argb, w, h))
    }

    private fun captureChromeLayout(): HomeChromeLogic.Layout? {
        val views = binding ?: return null
        val screenW = resources.displayMetrics.widthPixels.coerceAtLeast(1)
        val screenH = resources.displayMetrics.heightPixels.coerceAtLeast(1)
        fun area(view: View?): HomeChromeLogic.RectN {
            if (view == null || view.width <= 0 || view.height <= 0) {
                return HomeChromeLogic.RectN(0f, 0f, 0f, 0f)
            }
            val loc = IntArray(2)
            view.getLocationOnScreen(loc)
            return HomeChromeLogic.RectN(
                left = loc[0] / screenW.toFloat(),
                top = loc[1] / screenH.toFloat(),
                right = (loc[0] + view.width) / screenW.toFloat(),
                bottom = (loc[1] + view.height) / screenH.toFloat()
            )
        }
        val labels = ArrayList<HomeChromeLogic.RectN>()
        val list = views.homeFragmentList
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i) ?: continue
            if (child.visibility != View.VISIBLE) continue
            val name = child.findViewById<TextView>(R.id.home_fragment_list_item_app_name)
            val rect = area(name ?: child)
            if (!rect.isEmpty()) labels.add(rect)
        }
        val status = HomeChromeLogic.RectN(
            0f, 0f, 1f, (statusBarPx / screenH.toFloat()).coerceIn(0f, 0.2f)
        )
        val navTop = 1f - (navBarPx / screenH.toFloat()).coerceIn(0f, 0.2f)
        val nav = HomeChromeLogic.RectN(0f, navTop, 1f, 1f)
        return HomeChromeLogic.Layout(
            screenWidth = screenW,
            screenHeight = screenH,
            statusBar = status,
            clock = area(views.homeFragmentTime).union(area(views.homeFragmentDate)),
            menu = area(views.homeFragmentOverflow),
            labels = labels,
            pageIndicator = area(views.homeFragmentDrawerHandle),
            navBar = nav
        )
    }

    private fun applyHomeChromePlan(plan: HomeChromeLogic.Plan) {
        val views = binding ?: return
        val density = resources.displayMetrics.density
        applyTextChrome(views.homeFragmentTime, plan.clock, density)
        applyTextChrome(views.homeFragmentDate, plan.clock, density)
        applyTextChrome(views.homeFragmentEmpty, plan.clock, density)
        views.homeFragmentOverflow.imageTintList = ColorStateList.valueOf(plan.menu.color)
        val handle = views.homeFragmentDrawerHandle.getChildAt(0)
        handle?.background?.mutate()?.setTint(plan.pageIndicator.color and 0x00FFFFFF or 0x59000000)
        val radius = HomeChromeLogic.shadowRadiusPx(plan.clock.shadowStrength, density)
        val dy = HomeChromeLogic.shadowDyPx(density)
        val perLabel = if (plan.source == HomeChromeLogic.Source.PIXELS) {
            val mapped = MutableList(adapter.itemCount) {
                HomeAdapter.LabelPaint(plan.clock.color, plan.clock.shadowColor, radius, dy)
            }
            var labelIndex = 0
            val list = views.homeFragmentList
            for (i in 0 until list.childCount) {
                val child = list.getChildAt(i) ?: continue
                if (child.visibility != View.VISIBLE) continue
                val pos = list.getChildAdapterPosition(child)
                if (pos < 0 || pos >= mapped.size) continue
                val paint = plan.labels.getOrNull(labelIndex) ?: plan.clock
                mapped[pos] = HomeAdapter.LabelPaint(
                    paint.color,
                    paint.shadowColor,
                    HomeChromeLogic.shadowRadiusPx(paint.shadowStrength, density),
                    dy
                )
                labelIndex++
            }
            mapped
        } else {
            null
        }
        adapter.setLabelChrome(
            plan.clock.color,
            plan.clock.shadowColor,
            radius,
            dy,
            colorsByPosition = null,
            paintsByPosition = perLabel
        )
        applySystemBarIcons(plan)
    }

    private fun applySystemBarIcons(plan: HomeChromeLogic.Plan) {
        val window = activity?.window ?: return
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = plan.lightSystemBarIcons
            isAppearanceLightNavigationBars = plan.lightSystemBarIcons
        }
    }

    private fun applyTextChrome(view: TextView?, paint: HomeChromeLogic.Paint, density: Float) {
        if (view == null) return
        view.setTextColor(paint.color)
        view.setShadowLayer(
            HomeChromeLogic.shadowRadiusPx(paint.shadowStrength, density),
            0f,
            HomeChromeLogic.shadowDyPx(density),
            paint.shadowColor
        )
    }

    private fun openIconPacks() {
        Navigation.findNavController(binding!!.root)
            .navigate(R.id.action_homeFragment_to_iconPacksFragment)
    }

    private fun openWallpaper() {
        Navigation.findNavController(binding!!.root)
            .navigate(R.id.action_homeFragment_to_wallpaperThemeFragment)
    }

    private fun openSettings() {
        Navigation.findNavController(binding!!.root)
            .navigate(R.id.action_homeFragment_to_optionsFragment)
    }

    private fun openDrawer() {
        if (newsOpen || widgetsOpen) return
        homePopup = null
        cancelCloseDrawer()
        val overlay = binding?.homeFragmentDrawer ?: return
        drawerMode = latchBackdropMode()
        overlay.visibility = DrawerWindowLogic.overlayVisibility(true)
        if (DrawerWindowLogic.shouldHideHomeChrome(true, drawerMode)) {
            setHomeChromeVisible(false)
        }
        drawerOpen = true
        android.util.Log.i(
            DrawerIme.TAG,
            "open overlay cached keyboard=${iconPreferences.openKeyboardOnDrawer}"
        )
        syncWindowBlur()
    }

    private fun closeDrawer() {
        if (!drawerOpen) return
        drawerOpen = false
        setHomeChromeVisible(true)
        swallowOverflowClicks()
        drawerViewModel.onQueryChange("")
        val overlay = binding?.homeFragmentDrawer
        DrawerIme.hide(overlay)
        android.util.Log.i(DrawerIme.TAG, "close overlay")
        val host = overlay ?: binding?.root
        cancelCloseDrawer()
        if (host == null) {
            // No view to post the delayed close on: clear the blur now so it
            // can never stay stuck on the home screen.
            syncWindowBlur()
            return
        }
        val action = Runnable {
            if (!DrawerWindowLogic.overlayViewVisible(drawerOpen, closeAnimationPending = false)) {
                overlay?.visibility = DrawerWindowLogic.overlayVisibility(false)
                setHomeChromeVisible(true)
                syncWindowBlur()
            }
        }
        closeDrawerAction = action
        host.postDelayed(action, DrawerMotionLogic.ANIM_MS.toLong())
    }

    private fun cancelCloseDrawer() {
        val action = closeDrawerAction ?: return
        val host = binding?.homeFragmentDrawer ?: binding?.root
        host?.removeCallbacks(action)
        closeDrawerAction = null
    }

    private fun setHomeChromeVisible(visible: Boolean) {
        val views = binding ?: return
        val vis = DrawerWindowLogic.homeChromeVisibility(visible)
        views.homeFragmentTopScrim.visibility = vis
        views.homeFragmentBottomScrim.visibility = vis
        views.homeFragmentTime.visibility = vis
        views.homeFragmentDate.visibility = vis
        views.homeFragmentList.visibility = vis
        views.homeFragmentDrawerHandle.visibility = vis
        views.homeFragmentOverflow.visibility = vis
        views.homeFragmentEmpty.visibility = if (visible && homeApps.isEmpty()) {
            View.VISIBLE
        } else {
            View.GONE
        }
    }

    private fun swallowOverflowClicks() {
        val button = binding?.homeFragmentOverflow ?: return
        button.isClickable = false
        button.postDelayed({ button.isClickable = true }, DrawerMotionLogic.ANIM_MS + 80L)
    }

    private fun crossWindowBlurEnabled(): Boolean {
        val wm = context?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            wm?.isCrossWindowBlurEnabled == true
    }

    /** Pick the one backdrop for this open from what is ready right now. */
    private fun latchBackdropMode(): DrawerBlurLogic.BackdropMode {
        val enabled = crossWindowBlurEnabled()
        drawerViewModel.setCrossWindowBlur(enabled)
        return DrawerBlurLogic.modeForOpen(
            sdkInt = Build.VERSION.SDK_INT,
            crossWindowEnabled = enabled,
            hasBitmap = drawerViewModel.ui.value.backdrop != null,
            percent = iconPreferences.drawerBlurPercent
        )
    }

    private fun syncWindowBlur(force: Boolean = false) {
        val enabled = crossWindowBlurEnabled()
        drawerViewModel.setCrossWindowBlur(enabled)
        val window = activity?.window ?: return
        val percent = DrawerWindowLogic.windowBlurPercent(
            drawerOpen = drawerOpen,
            drawerMode = drawerMode,
            widgetsOpen = widgetsOpen,
            widgetsMode = widgetsMode,
            percent = iconPreferences.drawerBlurPercent,
            newsOpen = newsOpen,
            newsMode = newsMode
        )
        DrawerBlurWindow.apply(
            window = window,
            percent = percent,
            density = resources.displayMetrics.density,
            crossWindowEnabled = enabled,
            sdkInt = Build.VERSION.SDK_INT,
            force = force
        )
    }

    /** Leaving home (or tearing the view down): never leave blur on the window. */
    private fun clearWindowBlur() {
        val window = activity?.window ?: return
        DrawerBlurWindow.apply(
            window = window,
            percent = 0,
            density = resources.displayMetrics.density,
            crossWindowEnabled = crossWindowBlurEnabled(),
            sdkInt = Build.VERSION.SDK_INT
        )
    }

    private fun expandNotificationShade() {
        try {
            val service = requireContext().getSystemService("statusbar") ?: return
            val method = service.javaClass.getMethod("expandNotificationsPanel")
            method.invoke(service)
        } catch (_: Exception) {
        }
    }

    override fun onBack(): Boolean {
        if (homePopup != null) {
            homePopup = null
            return true
        }
        if (widgetsOpen) {
            if (widgetsPage?.isPickerOpen == true) widgetsPage?.closePicker()
            else if (widgetsPage?.isEditing == true) widgetsPage?.exitEdit() else closeWidgets()
            return true
        }
        if (newsOpen) {
            if (newsPage?.handleBack() == true) return true
            closeNews()
            return true
        }
        if (DrawerMotionLogic.backClosesDrawerOnly(drawerOpen)) {
            closeDrawer()
            return true
        }
        return true
    }

    override fun onHome() {
        homePopup = null
        widgetsPage?.closePicker()
        closeWidgets()
        closeNews()
        closeDrawer()
        requestHomeChrome()
    }

    inner class ClockReceiver : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            updateClock()
        }
    }

    private data class OverflowItem(val id: Int, val title: Int, val description: Int)

    companion object {
        private const val MENU_APPLY_THEME = 0
        private const val MENU_ICON_PACKS = 1
        private const val MENU_WALLPAPER = 2
        private const val MENU_SETTINGS = 3
        private const val MENU_ABOUT = 4
    }
}
