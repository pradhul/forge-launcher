package com.pradhul.forge.greyscale

/**
 * Toggle decision for Pixel Quick Tap / drawer launches.
 * On/off is the platform rule's current activation, not a saved flag.
 */
object GreyscaleLogic {

    enum class Action {
        Unsupported,
        NeedsAccess,
        TurnOn,
        TurnOff,
        Failed
    }

    enum class Status {
        Unsupported,
        NeedsAccess,
        On,
        Off
    }

    data class Snapshot(
        val sdkInt: Int,
        val hasAccess: Boolean,
        val ruleExists: Boolean = false,
        val ruleEnabled: Boolean = false,
        val ruleActive: Boolean = false,
        val snoozed: Boolean = false
    )

    data class Plan(
        val action: Action,
        val createRule: Boolean = false,
        val enableRule: Boolean = false,
        val clearSnooze: Boolean = false
    )

    fun currentlyOn(snapshot: Snapshot): Boolean {
        return snapshot.ruleExists && snapshot.ruleEnabled && snapshot.ruleActive && !snapshot.snoozed
    }

    fun status(snapshot: Snapshot): Status {
        if (snapshot.sdkInt < Greyscale.MIN_SDK) return Status.Unsupported
        if (!snapshot.hasAccess) return Status.NeedsAccess
        return if (currentlyOn(snapshot)) Status.On else Status.Off
    }

    fun plan(snapshot: Snapshot): Plan {
        if (snapshot.sdkInt < Greyscale.MIN_SDK) return Plan(Action.Unsupported)
        if (!snapshot.hasAccess) return Plan(Action.NeedsAccess)
        if (currentlyOn(snapshot)) return Plan(Action.TurnOff)
        return Plan(
            action = Action.TurnOn,
            createRule = !snapshot.ruleExists,
            enableRule = !snapshot.ruleExists || !snapshot.ruleEnabled,
            clearSnooze = true
        )
    }

    /** Access settings only when the platform says policy access is missing. */
    fun shouldOpenAccessSettings(action: Action): Boolean = action == Action.NeedsAccess

    /**
     * [Action.NeedsAccess] only if [accessGranted] is false. Any thrown apply
     * error with access already granted is [Action.Failed], not missing access.
     */
    fun resultForApplyFailure(accessGranted: Boolean): Action {
        return if (accessGranted) Action.Failed else Action.NeedsAccess
    }
}
