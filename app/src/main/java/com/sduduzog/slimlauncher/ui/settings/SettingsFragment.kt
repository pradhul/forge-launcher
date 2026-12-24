package com.sduduzog.slimlauncher.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import com.pradhul.forge.news.NewsEntry
import com.pradhul.forge.settings.ui.IconsSettingsScreen
import com.pradhul.forge.settings.ui.MainSettingsScreen
import com.pradhul.forge.settings.ui.WallpaperSettingsScreen
import com.sduduzog.slimlauncher.R
import com.sduduzog.slimlauncher.diag.AboutDebugLog
import com.sduduzog.slimlauncher.diag.DebugLogStore
import com.sduduzog.slimlauncher.utils.BaseFragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SettingsFragment : BaseFragment() {
    private var composeView: ComposeView? = null
    private val viewModel: SettingsViewModel by activityViewModels()

    override fun getFragmentView(): ViewGroup = composeView!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).also { view ->
            composeView = view
            view.setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            view.setContent {
                val state by viewModel.ui.collectAsStateWithLifecycle()
                MainSettingsScreen(
                    state = state.main,
                    onBack = { findNavController().popBackStack() },
                    onWallpaper = {
                        findNavController().navigate(
                            R.id.action_settingsFragment_to_wallpaperSettingsFragment
                        )
                    },
                    onIcons = {
                        findNavController().navigate(
                            R.id.action_settingsFragment_to_iconsSettingsFragment
                        )
                    },
                    onCustomiseApps = {
                        findNavController().navigate(
                            R.id.action_settingsFragment_to_customiseAppsFragment
                        )
                    },
                    onOpenKeyboardChange = viewModel::setOpenKeyboard,
                    onDrawerBlurChange = viewModel::setDrawerBlur,
                    onNews = {
                        findNavController().navigate(
                            R.id.action_settingsFragment_to_newsSettingsFragment
                        )
                    },
                    onGreyscale = viewModel::toggleGreyscale,
                    onGreyscaleAllowAccess = {
                        launchActivity(view, viewModel.greyscaleAccessIntent())
                    },
                    onAndroidSettings = {
                        launchActivity(view, viewModel.androidSettingsIntent())
                    },
                    onDefaultHomeApp = {
                        launchActivity(view, viewModel.defaultHomeIntent())
                    },
                    onAboutForge = { AboutDebugLog.show(this) },
                    onCopyDebugLog = {
                        DebugLogStore.copyAndShare(requireContext())
                        Toast.makeText(
                            requireContext(),
                            R.string.about_debug_log_copied,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onScreenResumed()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        composeView = null
    }
}

@AndroidEntryPoint
class WallpaperSettingsFragment : BaseFragment() {
    private var composeView: ComposeView? = null
    private val viewModel: SettingsViewModel by activityViewModels()

    private val photoPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            startActivity(viewModel.choosePhotoIntent(uri))
        }
    }

    override fun getFragmentView(): ViewGroup = composeView!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).also { view ->
            composeView = view
            view.setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            view.setContent {
                val state by viewModel.ui.collectAsStateWithLifecycle()
                WallpaperSettingsScreen(
                    state = state.wallpaper,
                    onBack = { findNavController().popBackStack() },
                    onChoosePhoto = {
                        photoPicker.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                    onBingEnabled = viewModel::setBingEnabled,
                    onUnmeteredOnly = viewModel::setUnmeteredOnly,
                    onRefreshBing = viewModel::refreshBing,
                    onApplyTheme = {
                        viewModel.applyThemeNow(
                            onStarted = {
                                Toast.makeText(
                                    requireContext(),
                                    R.string.theme_applying,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onDone = {
                                Toast.makeText(
                                    requireContext(),
                                    R.string.theme_applied,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    },
                    onHomeFadeChange = viewModel::setHomeFade
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onScreenResumed()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        composeView = null
    }
}

@AndroidEntryPoint
class IconsSettingsFragment : BaseFragment() {
    private var composeView: ComposeView? = null
    private val viewModel: SettingsViewModel by activityViewModels()

    override fun getFragmentView(): ViewGroup = composeView!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).also { view ->
            composeView = view
            view.setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            view.setContent {
                val state by viewModel.ui.collectAsStateWithLifecycle()
                IconsSettingsScreen(
                    state = state.icons,
                    onBack = { findNavController().popBackStack() },
                    onStyleChange = viewModel::setIconStyle,
                    onStyledIconsChange = viewModel::setStyledIcons,
                    onStrengthChange = viewModel::setStrengthPercent,
                    onRestyleNow = viewModel::restyleIconsNow,
                    onCancelRestyle = viewModel::cancelRestyle
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onScreenResumed()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        composeView = null
    }
}

@AndroidEntryPoint
class NewsSettingsFragment : BaseFragment() {
    private var composeView: ComposeView? = null
    private val viewModel: SettingsViewModel by activityViewModels()

    override fun getFragmentView(): ViewGroup = composeView!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).also { view ->
            composeView = view
            view.setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            view.setContent {
                val state by viewModel.ui.collectAsStateWithLifecycle()
                NewsEntry.SettingsPage(
                    palette = state.newsPalette,
                    repo = NewsEntry.repository(requireContext()),
                    onBack = { findNavController().popBackStack() }
                )
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        composeView = null
    }
}
