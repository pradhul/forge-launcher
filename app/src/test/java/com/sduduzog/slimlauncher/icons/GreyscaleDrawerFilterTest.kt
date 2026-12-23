package com.sduduzog.slimlauncher.icons

import com.google.common.truth.Truth.assertThat
import com.pradhul.forge.greyscale.Greyscale
import com.sduduzog.slimlauncher.BuildConfig
import org.junit.Test

class GreyscaleDrawerFilterTest {
    @Test
    fun drawerKeepsGreyscaleAndHidesForgeHome() {
        val appId = BuildConfig.APPLICATION_ID
        assertThat(Greyscale.includeInOwnDrawer(appId, "com.sduduzog.slimlauncher.MainActivity", appId)).isFalse()
        assertThat(Greyscale.includeInOwnDrawer(appId, Greyscale.ACTIVITY_CLASS, appId)).isTrue()
    }
}
