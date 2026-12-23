package com.pradhul.forge.wallpaper

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayInputStream

object AndroidImages {
    fun readUri(resolver: ContentResolver, uri: String): ByteArray? {
        val parsed = Uri.parse(uri)
        resolver.openInputStream(parsed)?.use { stream ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val n = stream.read(chunk)
                if (n < 0) break
                total += n
                if (total > ImageDecodeLogic.MAX_BYTES) {
                    error(WallpaperMessages.TOO_LARGE)
                }
                buffer.write(chunk, 0, n)
            }
            return buffer.toByteArray()
        }
        return null
    }

    fun check(bytes: ByteArray): ImageCheck {
        if (ImageDecodeLogic.tooLarge(bytes.size.toLong())) {
            return ImageCheck(false, WallpaperMessages.TOO_LARGE)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return ImageCheck(false, WallpaperMessages.UNREADABLE)
        }
        return ImageCheck(true)
    }

    fun decode(bytes: ByteArray): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error(WallpaperMessages.UNREADABLE)
        }
        val sample = ImageDecodeLogic.sampleSize(bounds.outWidth, bounds.outHeight)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inPremultiplied = true
            inDither = false
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: ByteArrayInputStream(bytes).use {
                BitmapFactory.decodeStream(it, null, options)
            }
            ?: error(WallpaperMessages.UNREADABLE)
        return if (bitmap.config == Bitmap.Config.ARGB_8888) {
            bitmap
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        }
    }

    fun crop(source: Bitmap, window: CropWindow): Bitmap {
        val rect = window.sourceRect()
        return Bitmap.createBitmap(source, rect.left, rect.top, rect.width, rect.height)
    }
}
