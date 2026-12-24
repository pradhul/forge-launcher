package com.pradhul.forge.news

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

fun interface NewsFetcher {
    fun get(url: String): String
}

class OkHttpNewsFetcher(
    private val client: OkHttpClient = defaultClient()
) : NewsFetcher {
    override fun get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html;q=0.8, */*;q=0.5")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body?.string().orEmpty()
        }
    }

    companion object {
        const val USER_AGENT =
            "ForgeLauncher/1.0 (Android; News) AppleWebKit/537.36"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}

class MapNewsFetcher(private val pages: Map<String, String>) : NewsFetcher {
    override fun get(url: String): String = pages[url] ?: error("missing $url")
}
