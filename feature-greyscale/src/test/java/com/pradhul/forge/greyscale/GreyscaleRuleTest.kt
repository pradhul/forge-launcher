package com.pradhul.forge.greyscale

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GreyscaleRuleTest {

    @Test
    fun builtRuleHasConfigurationActivityThatIsNotTheToggle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rule = GreyscaleController.buildRule(context)
        val config = rule.configurationActivity
        assertThat(config).isNotNull()
        assertThat(config!!.className).isEqualTo(Greyscale.CONFIG_ACTIVITY_CLASS)
        assertThat(config.className).isNotEqualTo(Greyscale.ACTIVITY_CLASS)
        assertThat(config.className).isNotEqualTo(GreyscaleActivity::class.java.name)
        assertThat(config.packageName).isEqualTo(context.packageName)
        assertThat(rule.owner).isNull()
        assertThat(rule.interruptionFilter)
            .isEqualTo(NotificationManager.INTERRUPTION_FILTER_ALL)
        assertThat(rule.type).isEqualTo(android.app.AutomaticZenRule.TYPE_OTHER)
        assertThat(rule.isEnabled).isTrue()
        assertThat(rule.conditionId).isEqualTo(GreyscaleController.CONDITION_ID)
        assertThat(rule.deviceEffects?.shouldDisplayGrayscale()).isTrue()

        // Toggle entry still resolves in this module's manifest. The config
        // activity is MainActivity in :app; Robolectric here does not merge
        // that manifest, and ShadowNotificationManager does not throw AOSP's
        // "Rule must have a ConditionProviderService and/or configuration
        // activity" NPE.
        val toggle = context.packageManager.resolveActivity(
            Intent().setComponent(ComponentName(context, GreyscaleActivity::class.java)),
            PackageManager.MATCH_DEFAULT_ONLY
        )
        assertThat(toggle).isNotNull()
    }
}
