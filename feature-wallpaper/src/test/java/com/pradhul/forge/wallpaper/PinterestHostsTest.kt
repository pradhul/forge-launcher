package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PinterestHostsTest {
    @Test
    fun allowsPinterestAndPinimgAndPinit() {
        assertThat(PinterestHosts.allowed("pinterest.com")).isTrue()
        assertThat(PinterestHosts.allowed("www.pinterest.com")).isTrue()
        assertThat(PinterestHosts.allowed("in.pinterest.com")).isTrue()
        assertThat(PinterestHosts.allowed("uk.pinterest.com")).isTrue()
        assertThat(PinterestHosts.allowed("pinterest.co.uk")).isTrue()
        assertThat(PinterestHosts.allowed("www.pinterest.co.uk")).isTrue()
        assertThat(PinterestHosts.allowed("pinterest.com.au")).isTrue()
        assertThat(PinterestHosts.allowed("pinterest.de")).isTrue()
        assertThat(PinterestHosts.allowed("pin.it")).isTrue()
        assertThat(PinterestHosts.allowed("www.pin.it")).isTrue()
        assertThat(PinterestHosts.allowed("i.pinimg.com")).isTrue()
        assertThat(PinterestHosts.allowed("i.pinimg.com.")).isTrue()
    }

    @Test
    fun rejectsLookalikes() {
        assertThat(PinterestHosts.allowed("pinterest.com.evil.com")).isFalse()
        assertThat(PinterestHosts.allowed("notpinterest.com")).isFalse()
        assertThat(PinterestHosts.allowed("pinterest.evil.com")).isFalse()
        assertThat(PinterestHosts.allowed("evilpinterest.com")).isFalse()
        assertThat(PinterestHosts.allowed("pin.it.evil.com")).isFalse()
        assertThat(PinterestHosts.allowed("i.pinimg.com.evil.com")).isFalse()
        assertThat(PinterestHosts.allowed("pinimg.com.attacker.net")).isFalse()
        assertThat(PinterestHosts.allowed("pinterest.com.pinterest.com.evil.com")).isFalse()
        assertThat(PinterestHosts.allowed("example.com")).isFalse()
        assertThat(PinterestHosts.allowed("localhost")).isFalse()
        assertThat(PinterestHosts.allowed("")).isFalse()
        assertThat(PinterestHosts.allowed(null)).isFalse()
    }
}
