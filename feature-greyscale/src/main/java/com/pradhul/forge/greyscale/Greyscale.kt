package com.pradhul.forge.greyscale

/** Public constants. Kept free of Android types so :app unit tests can import them. */
object Greyscale {
    const val VERSION = "1.0.1"
    const val LABEL = "Greyscale"
    const val ACTIVITY_CLASS = "com.pradhul.forge.greyscale.GreyscaleActivity"
    /** Existing Forge settings host. Modes must not open GreyscaleActivity (that would toggle). */
    const val CONFIG_ACTIVITY_CLASS = "com.sduduzog.slimlauncher.MainActivity"
    const val MIN_SDK = 35

    /** Hide Forge's own HOME/LAUNCHER activity from the drawer, but keep Greyscale. */
    fun includeInOwnDrawer(packageName: String, activityName: String, applicationId: String): Boolean {
        if (packageName != applicationId) return true
        return activityName == ACTIVITY_CLASS
    }
}
