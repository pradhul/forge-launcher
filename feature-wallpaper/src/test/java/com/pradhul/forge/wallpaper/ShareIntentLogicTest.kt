package com.pradhul.forge.wallpaper

import android.content.Intent
import android.net.Uri
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ShareIntentLogicTest {
    @Test
    fun plansImageThenPinWhenBothPresent() {
        val payload = SharePayload("content://img", "https://pin.it/x", "image/jpeg")
        assertThat(ShareIntentLogic.plan(payload)).isEqualTo(SharePlan.IMAGE_THEN_PIN)
    }

    @Test
    fun plansImageOnly() {
        assertThat(ShareIntentLogic.plan(SharePayload("content://img", null, "image/png")))
            .isEqualTo(SharePlan.IMAGE)
    }

    @Test
    fun plansPinOnly() {
        assertThat(ShareIntentLogic.plan(SharePayload(null, "see pin.it/ab", "text/plain")))
            .isEqualTo(SharePlan.PIN)
    }

    @Test
    fun readsStreamAndTextFromSend() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, Uri.parse("content://media/1"))
            putExtra(Intent.EXTRA_TEXT, "https://www.pinterest.com/pin/9/")
        }
        val payload = ShareIntents.payload(intent)
        assertThat(payload.imageUri).isEqualTo("content://media/1")
        assertThat(payload.text).contains("pinterest.com/pin/9")
    }
}

class PinErrorsTest {
    @Test
    fun mapsTimeoutAndStatus() {
        assertThat(PinErrors.from(java.net.SocketTimeoutException("read")))
            .isEqualTo(WallpaperMessages.TIMEOUT)
        assertThat(PinErrors.from(java.net.UnknownHostException("x")))
            .isEqualTo(WallpaperMessages.NO_INTERNET)
        assertThat(PinErrors.forStatus(403)).isEqualTo(WallpaperMessages.REFUSED)
        assertThat(PinErrors.forStatus(404)).isEqualTo(WallpaperMessages.UNAVAILABLE)
        assertThat(PinErrors.forStatus(500)).isEqualTo(WallpaperMessages.FETCH_FAILED)
    }
}
