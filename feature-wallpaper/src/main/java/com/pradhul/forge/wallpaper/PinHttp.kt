package com.pradhul.forge.wallpaper

import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

data class PinHttpResult(
    val code: Int,
    val url: String,
    val bytes: ByteArray,
    val contentType: String?
)

fun interface PinHttp {
    fun get(url: String, accept: String, maxBytes: Long): PinHttpResult
}

class OkHttpPinHttp(
    private val client: OkHttpClient = defaultClient()
) : PinHttp {
    override fun get(url: String, accept: String, maxBytes: Long): PinHttpResult {
        var current = when (val hop = PinterestRedirects.check(url)) {
            is PinterestRedirects.Hop.Next -> hop.url
            is PinterestRedirects.Hop.Reject -> error(hop.message)
        }
        repeat(PinterestRedirects.MAX_HOPS) {
            val request = Request.Builder()
                .url(current)
                .header("User-Agent", USER_AGENT)
                .header("Accept", accept)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isRedirect) {
                    current = when (val hop = PinterestRedirects.resolve(current, response.header("Location"))) {
                        is PinterestRedirects.Hop.Next -> hop.url
                        is PinterestRedirects.Hop.Reject -> error(hop.message)
                    }
                    return@repeat
                }
                val type = response.header("Content-Type")
                val length = response.body?.contentLength() ?: -1L
                if (length > maxBytes) error(WallpaperMessages.TOO_LARGE)
                val source = response.body?.source() ?: error(WallpaperMessages.FETCH_FAILED)
                val buffer = Buffer()
                var total = 0L
                while (true) {
                    val read = source.read(buffer, 8192)
                    if (read == -1L) break
                    total += read
                    if (total > maxBytes) error(WallpaperMessages.TOO_LARGE)
                }
                val bytes = buffer.readByteArray()
                if (!response.isSuccessful) {
                    throw HttpStatusException(response.code, bytes, response.request.url.toString())
                }
                return PinHttpResult(response.code, response.request.url.toString(), bytes, type)
            }
        }
        error(WallpaperMessages.FETCH_FAILED)
    }

    companion object {
        const val USER_AGENT = "ForgeLauncher/1.0 (Android; wallpaper share)"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }
}

class HttpStatusException(
    val code: Int,
    val body: ByteArray = ByteArray(0),
    val url: String = ""
) : IOException("HTTP $code")

object PinErrors {
    fun from(error: Throwable): String {
        var current: Throwable? = error
        while (current != null) {
            when (current) {
                is HttpStatusException -> return forStatus(current.code)
                is SocketTimeoutException -> return WallpaperMessages.TIMEOUT
                is UnknownHostException, is ConnectException -> return WallpaperMessages.NO_INTERNET
                is SSLException -> return WallpaperMessages.FETCH_FAILED
            }
            val message = current.message.orEmpty()
            when {
                message == WallpaperMessages.TOO_LARGE -> return WallpaperMessages.TOO_LARGE
                message == WallpaperMessages.REFUSED -> return WallpaperMessages.REFUSED
                message == WallpaperMessages.FETCH_FAILED -> return WallpaperMessages.FETCH_FAILED
                message == WallpaperMessages.UNAVAILABLE -> return WallpaperMessages.UNAVAILABLE
                message == WallpaperMessages.BOARD -> return WallpaperMessages.BOARD
                message == WallpaperMessages.VIDEO -> return WallpaperMessages.VIDEO
                message.contains("timeout", ignoreCase = true) -> return WallpaperMessages.TIMEOUT
            }
            current = current.cause
        }
        return WallpaperMessages.FETCH_FAILED
    }

    fun forStatus(code: Int): String = when (code) {
        401, 403, 429 -> WallpaperMessages.REFUSED
        404, 410 -> WallpaperMessages.UNAVAILABLE
        else -> WallpaperMessages.FETCH_FAILED
    }
}
