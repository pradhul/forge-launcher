package com.sduduzog.slimlauncher.icons

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.pradhul.forge.greyscale.Greyscale
import com.sduduzog.slimlauncher.MainActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GreyscaleConfigActivityTest {

    @Test
    fun configurationActivityResolvesInMergedManifest() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val component = ComponentName(context.packageName, Greyscale.CONFIG_ACTIVITY_CLASS)
        assertThat(component.className).isEqualTo(MainActivity::class.java.name)
        val info = context.packageManager.getActivityInfo(component, PackageManager.GET_META_DATA)
        assertThat(info.exported).isTrue()
        assertThat(info.enabled).isTrue()

        val zen = Intent(NotificationManager.ACTION_AUTOMATIC_ZEN_RULE)
            .setPackage(context.packageName)
        val resolved = context.packageManager.resolveActivity(zen, PackageManager.MATCH_DEFAULT_ONLY)
        assertThat(resolved).isNotNull()
        assertThat(resolved!!.activityInfo.name).isEqualTo(Greyscale.CONFIG_ACTIVITY_CLASS)
        assertThat(resolved.activityInfo.name).isNotEqualTo(Greyscale.ACTIVITY_CLASS)
    }
}
