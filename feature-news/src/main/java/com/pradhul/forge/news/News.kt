package com.pradhul.forge.news

/** Public constants. Kept free of Android types so :app unit tests can import them. */
object News {
    const val VERSION = "1.0.0"
    const val STALE_MS = 30L * 60L * 1000L
    const val WORK_INTERVAL_HOURS = 2L
    const val OG_CONCURRENCY = 2
    const val MIN_ARTICLE_WORDS = 80
}
