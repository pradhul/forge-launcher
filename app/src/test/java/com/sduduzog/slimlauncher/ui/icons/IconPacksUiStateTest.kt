package com.sduduzog.slimlauncher.ui.icons

import com.google.common.truth.Truth.assertThat
import com.pradhul.forge.settings.SettingsLogic
import com.pradhul.forge.settings.ui.IconsSettingsState
import org.junit.Test

class IconPacksUiStateTest {

    @Test
    fun wallpaperStyledIconsDefaultOn() {
        val state = IconsSettingsState()
        assertThat(state.styledIcons).isTrue()
        assertThat(state.strengthPercent)
            .isEqualTo(SettingsLogic.strengthToPercent(SettingsLogic.STYLE_STRENGTH_DEFAULT))
        assertThat(state.styleId).isEqualTo(SettingsLogic.ICON_STYLE_DEFAULT)
    }

    @Test
    fun stockModeTurnsStyledIconsOff() {
        val state = IconsSettingsState(styledIcons = false)
        assertThat(state.styledIcons).isFalse()
    }
}
