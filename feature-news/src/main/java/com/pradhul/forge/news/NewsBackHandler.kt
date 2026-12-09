package com.pradhul.forge.news

/** Lets :app ask the News page whether back was consumed (reader/settings/saved). */
class NewsBackHandler {
    @Volatile
    var inner: () -> Boolean = { false }

    fun onBack(): Boolean = inner()
}
