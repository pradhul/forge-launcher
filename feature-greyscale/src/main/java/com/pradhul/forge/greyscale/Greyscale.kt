package com.pradhul.forge.greyscale

/** Public constants. Kept free of Android types so :app unit tests can import them. */
object Greyscale {
    const val VERSION = "1.0.0"
    const val LABEL = "Greyscale"
    const val ACTIVITY_CLASS = "com.pradhul.forge.greyscale.GreyscaleActivity"
    const val MIN_SDK = 35

    /** Hide Forge's own HOME/LAUNCHER activity from the drawer, but keep Greyscale. */
    fun includeInOwnDrawer(packageName: String, activityName: String, applicationId: String): Boolean {
        if (packageName != applicationId) return true
        return activityName == ACTIVITY_CLASS
    }
}
