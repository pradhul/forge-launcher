package com.pradhul.forge.greyscale

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GreyscaleLogicTest {

    private fun snap(
        sdk: Int = 35,
        access: Boolean = true,
        exists: Boolean = false,
        enabled: Boolean = false,
        active: Boolean = false,
        snoozed: Boolean = false
    ) = GreyscaleLogic.Snapshot(
        sdkInt = sdk,
        hasAccess = access,
        ruleExists = exists,
        ruleEnabled = enabled,
        ruleActive = active,
        snoozed = snoozed
    )

    @Test
    fun unsupportedApiLevel() {
        val plan = GreyscaleLogic.plan(snap(sdk = 34, access = true, exists = true, enabled = true, active = true))
        assertThat(plan.action).isEqualTo(GreyscaleLogic.Action.Unsupported)
        assertThat(GreyscaleLogic.status(snap(sdk = 34))).isEqualTo(GreyscaleLogic.Status.Unsupported)
    }

    @Test
    fun accessMissing() {
        val plan = GreyscaleLogic.plan(snap(access = false, exists = true, enabled = true, active = true))
        assertThat(plan.action).isEqualTo(GreyscaleLogic.Action.NeedsAccess)
        assertThat(GreyscaleLogic.status(snap(access = false))).isEqualTo(GreyscaleLogic.Status.NeedsAccess)
    }

    @Test
    fun ruleMissingTurnsOnAndCreates() {
        val plan = GreyscaleLogic.plan(snap(exists = false))
        assertThat(plan.action).isEqualTo(GreyscaleLogic.Action.TurnOn)
        assertThat(plan.createRule).isTrue()
        assertThat(plan.enableRule).isTrue()
        assertThat(plan.clearSnooze).isTrue()
        assertThat(GreyscaleLogic.status(snap(exists = false))).isEqualTo(GreyscaleLogic.Status.Off)
    }

    @Test
    fun disabledRuleTurnsOnAndReenables() {
        val plan = GreyscaleLogic.plan(snap(exists = true, enabled = false, active = false))
        assertThat(plan.action).isEqualTo(GreyscaleLogic.Action.TurnOn)
        assertThat(plan.createRule).isFalse()
        assertThat(plan.enableRule).isTrue()
        assertThat(plan.clearSnooze).isTrue()
        assertThat(GreyscaleLogic.currentlyOn(snap(exists = true, enabled = false, active = true))).isFalse()
    }

    @Test
    fun snoozedTurnsOnWithFalseThenTrue() {
        val plan = GreyscaleLogic.plan(
            snap(exists = true, enabled = true, active = false, snoozed = true)
        )
        assertThat(plan.action).isEqualTo(GreyscaleLogic.Action.TurnOn)
        assertThat(plan.createRule).isFalse()
        assertThat(plan.enableRule).isFalse()
        assertThat(plan.clearSnooze).isTrue()
        assertThat(GreyscaleLogic.currentlyOn(snap(exists = true, enabled = true, active = false, snoozed = true)))
            .isFalse()
        assertThat(GreyscaleLogic.status(snap(exists = true, enabled = true, active = false, snoozed = true)))
            .isEqualTo(GreyscaleLogic.Status.Off)
    }

    @Test
    fun onTurnsOff() {
        val plan = GreyscaleLogic.plan(snap(exists = true, enabled = true, active = true))
        assertThat(plan.action).isEqualTo(GreyscaleLogic.Action.TurnOff)
        assertThat(plan.createRule).isFalse()
        assertThat(plan.enableRule).isFalse()
        assertThat(plan.clearSnooze).isFalse()
        assertThat(GreyscaleLogic.status(snap(exists = true, enabled = true, active = true)))
            .isEqualTo(GreyscaleLogic.Status.On)
    }

    @Test
    fun offTurnsOn() {
        val plan = GreyscaleLogic.plan(snap(exists = true, enabled = true, active = false))
        assertThat(plan.action).isEqualTo(GreyscaleLogic.Action.TurnOn)
        assertThat(plan.createRule).isFalse()
        assertThat(plan.enableRule).isFalse()
        assertThat(plan.clearSnooze).isTrue()
        assertThat(GreyscaleLogic.status(snap(exists = true, enabled = true, active = false)))
            .isEqualTo(GreyscaleLogic.Status.Off)
    }

    @Test
    fun onOffFollowsPlatformStateNotASavedFlag() {
        val off = snap(exists = true, enabled = true, active = false)
        val on = snap(exists = true, enabled = true, active = true)
        assertThat(GreyscaleLogic.currentlyOn(off)).isFalse()
        assertThat(GreyscaleLogic.currentlyOn(on)).isTrue()
        assertThat(GreyscaleLogic.plan(off).action).isEqualTo(GreyscaleLogic.Action.TurnOn)
        assertThat(GreyscaleLogic.plan(on).action).isEqualTo(GreyscaleLogic.Action.TurnOff)
    }

    @Test
    fun thrownExceptionIsFailedNotNeedsAccess() {
        assertThat(GreyscaleLogic.resultForApplyFailure(accessGranted = true))
            .isEqualTo(GreyscaleLogic.Action.Failed)
        assertThat(GreyscaleLogic.shouldOpenAccessSettings(GreyscaleLogic.Action.Failed)).isFalse()
    }

    @Test
    fun accessGrantedNeverOpensSettings() {
        assertThat(GreyscaleLogic.shouldOpenAccessSettings(GreyscaleLogic.Action.TurnOn)).isFalse()
        assertThat(GreyscaleLogic.shouldOpenAccessSettings(GreyscaleLogic.Action.TurnOff)).isFalse()
        assertThat(GreyscaleLogic.shouldOpenAccessSettings(GreyscaleLogic.Action.Failed)).isFalse()
        assertThat(GreyscaleLogic.shouldOpenAccessSettings(GreyscaleLogic.Action.Unsupported)).isFalse()
        assertThat(GreyscaleLogic.shouldOpenAccessSettings(GreyscaleLogic.Action.NeedsAccess)).isTrue()
        assertThat(GreyscaleLogic.resultForApplyFailure(accessGranted = false))
            .isEqualTo(GreyscaleLogic.Action.NeedsAccess)
    }

    @Test
    fun includeInOwnDrawerKeepsGreyscaleHidesLauncher() {
        val appId = "com.pradhul.forge"
        assertThat(
            Greyscale.includeInOwnDrawer(appId, "com.sduduzog.slimlauncher.MainActivity", appId)
        ).isFalse()
        assertThat(
            Greyscale.includeInOwnDrawer(appId, Greyscale.ACTIVITY_CLASS, appId)
        ).isTrue()
        assertThat(
            Greyscale.includeInOwnDrawer("com.android.chrome", "Main", appId)
        ).isTrue()
    }
}
