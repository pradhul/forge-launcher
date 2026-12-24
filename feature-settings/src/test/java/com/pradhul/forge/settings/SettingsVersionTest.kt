package com.pradhul.forge.settings

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsVersionTest {
    @Test
    fun versionIs100() {
        assertThat(Settings.VERSION).isEqualTo("1.0.0")
        assertThat(BuildConfig.SETTINGS_VERSION).isEqualTo("1.0.0")
    }
}
