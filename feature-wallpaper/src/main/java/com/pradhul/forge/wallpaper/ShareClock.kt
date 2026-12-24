package com.pradhul.forge.wallpaper

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShareClock {
    const val DATE_PATTERN = "EEE, MMM d"

    fun time(now: Date = Date(), locale: Locale = Locale.getDefault()): String {
        return DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(now)
    }

    fun date(now: Date = Date(), locale: Locale = Locale.getDefault()): String {
        val language = locale.takeUnless {
            it.language.isNullOrBlank() || it == Locale.ROOT
        } ?: Locale.US
        return SimpleDateFormat(DATE_PATTERN, language).format(now)
    }
}
