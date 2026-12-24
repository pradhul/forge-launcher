package com.pradhul.forge.settings

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object SettingsLogic {
    const val HOME_FADE_MIN = 0
    const val HOME_FADE_MAX = 100
    const val HOME_FADE_DEFAULT = 0
    const val DRAWER_BLUR_MIN = 0
    const val DRAWER_BLUR_MAX = 100
    const val DRAWER_BLUR_DEFAULT = 50
    const val STYLE_STRENGTH_MIN = 0.2f
    const val STYLE_STRENGTH_MAX = 1f
    const val STYLE_STRENGTH_DEFAULT = 0.7f
    const val KEYBOARD_DEFAULT = true
    const val BING_ENABLED_DEFAULT = false
    const val BING_UNMETERED_DEFAULT = true
    const val STYLED_ICONS_DEFAULT = true
    const val ICON_STYLE_DEFAULT = "themed"

    /**
     * Refresh still runs with KEY_FORCE when Daily Bing is off, and Wi-Fi only
     * still gates that download. Keep both child rows usable.
     */
    const val BING_WIFI_INDEPENDENT = true
    const val BING_REFRESH_INDEPENDENT = true

    const val STYLE_ORIGINAL = "original"
    const val RESTYLE_NEEDS_STYLED = "Turn on Wallpaper-styled icons first"
    const val RESTYLE_ORIGINAL_UNAVAILABLE = "Not available with Original icons"

    fun clampPercent(value: Int): Int = value.coerceIn(0, 100)

    fun clampStrength(value: Float): Float =
        value.coerceIn(STYLE_STRENGTH_MIN, STYLE_STRENGTH_MAX)

    fun strengthToPercent(strength: Float): Int =
        (clampStrength(strength) * 100f).roundToInt().coerceIn(20, 100)

    fun percentToStrength(percent: Int): Float =
        clampStrength(percent.coerceIn(20, 100) / 100f)

    fun wallpaperSummary(bingEnabled: Boolean, fadePercent: Int): String {
        val bing = if (bingEnabled) "Daily Bing on" else "Daily Bing off"
        return "$bing · Home fade ${clampPercent(fadePercent)}%"
    }

    fun iconsSummary(styleId: String, styledOn: Boolean): String {
        val style = iconStyleOption(styleId)?.label ?: iconStyleOption(ICON_STYLE_DEFAULT)!!.label
        val styled = if (styledOn) "on" else "off"
        return "$style · Wallpaper-styled $styled"
    }

    fun homeAppCountLabel(count: Int): String {
        val n = count.coerceAtLeast(0)
        return if (n == 1) "1 app" else "$n apps"
    }

    fun versionLabel(versionName: String, versionCode: Int): String =
        "Version $versionName ($versionCode)"

    fun bingChildEnabled(bingEnabled: Boolean, independent: Boolean): Boolean =
        independent || bingEnabled

    /**
     * applyTheme returns before using strength or starting a restyle when
     * wallpaper-styled icons are off or the style is Original. Original
     * rendering also ignores strength.
     */
    fun iconStylingApplies(styledOn: Boolean, styleId: String): Boolean =
        styledOn && resolveIconStyleId(styleId) != STYLE_ORIGINAL

    fun strengthRowEnabled(styledOn: Boolean, styleId: String): Boolean =
        iconStylingApplies(styledOn, styleId)

    fun restyleRowEnabled(styledOn: Boolean, styleId: String): Boolean =
        iconStylingApplies(styledOn, styleId)

    fun restyleDisabledReason(styledOn: Boolean, styleId: String): String? {
        if (!styledOn) return RESTYLE_NEEDS_STYLED
        if (resolveIconStyleId(styleId) == STYLE_ORIGINAL) return RESTYLE_ORIGINAL_UNAVAILABLE
        return null
    }

    fun restyleStatusText(
        styledOn: Boolean,
        styleId: String,
        restyledAtMillis: Long,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String? {
        restyleDisabledReason(styledOn, styleId)?.let { return it }
        return restyleStatusLine(restyledAtMillis, nowMillis, timeZone)
    }

    fun restyleCompletedCount(succeeded: Int): Int = succeeded.coerceAtLeast(0)

    fun shouldRecordRestyleTimestamp(
        applyWhenDone: Boolean,
        succeeded: Int,
        cancelled: Boolean
    ): Boolean = applyWhenDone && succeeded > 0 && !cancelled

    fun shouldApplyQueuedStyle(submittedId: String, latestId: String?): Boolean =
        latestId != null && submittedId == latestId

    fun iconStyleOptions(): List<IconStyleOption> = ICON_STYLES

    fun iconStyleOption(id: String): IconStyleOption? =
        ICON_STYLES.firstOrNull { it.id == id }

    fun resolveIconStyleId(stored: String?): String {
        if (stored != null && ICON_STYLES.any { it.id == stored }) return stored
        return ICON_STYLE_DEFAULT
    }

    fun greyscaleHint(status: GreyscaleDisplay): String = when (status) {
        GreyscaleDisplay.Off, GreyscaleDisplay.On ->
            "Quick Tap: double-tap the back of your phone"
        GreyscaleDisplay.NeedsAccess ->
            "Allow Do Not Disturb access to use greyscale"
        GreyscaleDisplay.NeedsAndroid15 ->
            "Not available on this Android version"
    }

    fun greyscalePill(status: GreyscaleDisplay): String = when (status) {
        GreyscaleDisplay.Off -> "Off"
        GreyscaleDisplay.On -> "On"
        GreyscaleDisplay.NeedsAccess -> "Needs access"
        GreyscaleDisplay.NeedsAndroid15 -> "Needs Android 15"
    }

    fun greyscaleRowEnabled(status: GreyscaleDisplay): Boolean =
        status != GreyscaleDisplay.NeedsAndroid15

    fun greyscaleShowAllowAccess(status: GreyscaleDisplay): Boolean =
        status == GreyscaleDisplay.NeedsAccess

    fun bingStatusLine(
        updatedAtMillis: Long,
        lastError: String?,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): StatusLine {
        val error = plainBingError(lastError)
        if (error != null) return StatusLine(text = error, isError = true)
        if (updatedAtMillis <= 0L) return StatusLine.HIDDEN
        return StatusLine(
            text = formatTimestamp("Updated", updatedAtMillis, nowMillis, timeZone),
            isError = false
        )
    }

    fun restyleStatusLine(
        restyledAtMillis: Long,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String? {
        if (restyledAtMillis <= 0L) return null
        return formatTimestamp("Last restyled", restyledAtMillis, nowMillis, timeZone)
    }

    fun restyleProgressLabel(current: Int, total: Int): String {
        val shown = current.coerceAtLeast(0)
        val cap = total.coerceAtLeast(0)
        return "$shown of $cap"
    }

    fun restyleProgressFraction(current: Int, total: Int): Float {
        if (total <= 0) return 0f
        return (current.coerceAtLeast(0).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    fun plainBingError(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val lower = raw.lowercase(Locale.US)
        return when {
            isNoInternet(lower) -> "Couldn't update · No internet connection"
            "timeout" in lower || "timed out" in lower -> "Couldn't update · Timed out"
            "http 429" in lower || "too many" in lower -> "Couldn't update · Try again later"
            lower.startsWith("http ") || "empty archive" in lower ->
                "Couldn't update · Bing is unavailable"
            "could not download bing image" in lower ->
                "Couldn't update · Couldn't download the photo"
            else -> "Couldn't update · Something went wrong"
        }
    }

    fun formatTimestamp(
        prefix: String,
        atMillis: Long,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val time = formatClock(atMillis, timeZone)
        val day = dayRelation(atMillis, nowMillis, timeZone)
        return when (day) {
            DayRelation.Today -> "$prefix today, $time"
            DayRelation.Yesterday -> "$prefix yesterday, $time"
            DayRelation.Other -> "$prefix ${formatDate(atMillis, timeZone)}, $time"
        }
    }

    private fun isNoInternet(lower: String): Boolean {
        return "unable to resolve host" in lower ||
            "unknownhost" in lower ||
            "no address associated" in lower ||
            "network is unreachable" in lower ||
            "failed to connect" in lower ||
            "eai_nodata" in lower ||
            "enotconn" in lower ||
            "software caused connection abort" in lower ||
            "cleartext" in lower ||
            "no internet" in lower ||
            "unknown host" in lower
    }

    private fun formatClock(atMillis: Long, timeZone: TimeZone): String {
        val cal = Calendar.getInstance(timeZone)
        cal.timeInMillis = atMillis
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        return "$hour12:${minute.toString().padStart(2, '0')} $amPm"
    }

    private fun formatDate(atMillis: Long, timeZone: TimeZone): String {
        val cal = Calendar.getInstance(timeZone)
        cal.timeInMillis = atMillis
        val month = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.US) ?: ""
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return "$month $day"
    }

    private fun dayRelation(atMillis: Long, nowMillis: Long, timeZone: TimeZone): DayRelation {
        val at = Calendar.getInstance(timeZone).apply {
            timeInMillis = atMillis
            truncateToDay()
        }
        val now = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            truncateToDay()
        }
        val days = ((now.timeInMillis - at.timeInMillis) / 86_400_000L).toInt()
        return when (days) {
            0 -> DayRelation.Today
            1 -> DayRelation.Yesterday
            else -> DayRelation.Other
        }
    }

    private fun Calendar.truncateToDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private enum class DayRelation { Today, Yesterday, Other }

    private val ICON_STYLES = listOf(
        IconStyleOption(
            id = "themed",
            label = "Themed",
            description = "Logos in one wallpaper colour on a matching background"
        ),
        IconStyleOption(
            id = "tinted",
            label = "Tinted",
            description = "Real app icons with a wallpaper colour tint"
        ),
        IconStyleOption(
            id = "original",
            label = "Original",
            description = "Unchanged app icons, no theming"
        ),
        IconStyleOption(
            id = "artistic",
            label = "Artistic",
            description = "Icons repainted with an on-device art style"
        )
    )
}

data class IconStyleOption(
    val id: String,
    val label: String,
    val description: String
)

enum class GreyscaleDisplay {
    Off,
    On,
    NeedsAccess,
    NeedsAndroid15
}

data class StatusLine(
    val text: String?,
    val isError: Boolean
) {
    companion object {
        val HIDDEN = StatusLine(text = null, isError = false)
    }
}

enum class OverflowDestination {
    ApplyTheme,
    Icons,
    Wallpaper,
    Settings,
    About
}

object OverflowMenuLogic {
    fun destinations(): List<OverflowDestination> = listOf(
        OverflowDestination.ApplyTheme,
        OverflowDestination.Icons,
        OverflowDestination.Wallpaper,
        OverflowDestination.Settings,
        OverflowDestination.About
    )
}
