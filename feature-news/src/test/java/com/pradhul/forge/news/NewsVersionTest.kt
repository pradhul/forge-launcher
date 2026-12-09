package com.pradhul.forge.news

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NewsVersionTest {
    @Test
    fun versionIs100() {
        assertThat(News.VERSION).isEqualTo("1.0.0")
        assertThat(BuildConfig.NEWS_VERSION).isEqualTo("1.0.0")
    }
}
