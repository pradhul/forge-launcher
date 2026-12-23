package com.pradhul.forge.wallpaper

import android.content.Intent
import android.net.Uri
import android.os.Build

object ShareIntents {
    fun payload(intent: Intent?): SharePayload {
        if (intent == null) return SharePayload(null, null, null)
        val mime = intent.type
        val text = extraText(intent)
        val uri = streamUri(intent)?.toString()
        return SharePayload(imageUri = uri, text = text, mime = mime)
    }

    fun extraText(intent: Intent): String? {
        val extra = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
        val clip = intent.clipData?.let { data ->
            (0 until data.itemCount).mapNotNull { data.getItemAt(it).text?.toString() }
                .joinToString(" ")
        }.orEmpty()
        val joined = listOf(extra, subject, clip).filter { it.isNotBlank() }.joinToString(" ")
        return joined.ifBlank { null }
    }

    fun streamUri(intent: Intent): Uri? {
        parcelableUri(intent, Intent.EXTRA_STREAM)?.let { return it }
        intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri?.let { return it }
        val data = intent.data
        val type = intent.type.orEmpty()
        if (data != null && type.startsWith("image/")) return data
        return null
    }

    @Suppress("DEPRECATION")
    private fun parcelableUri(intent: Intent, key: String): Uri? {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(key, Uri::class.java)
        } else {
            intent.getParcelableExtra(key)
        }
    }
}
