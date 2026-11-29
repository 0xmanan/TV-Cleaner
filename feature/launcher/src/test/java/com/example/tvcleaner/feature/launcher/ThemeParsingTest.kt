package com.example.tvcleaner.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeParsingTest {

    @Test
    fun testUpstreamThemesInventory() {
        val themes = ThemeRepository.UPSTREAM_THEMES
        assertTrue(themes.isNotEmpty())

        val aerialTheme = themes.first { it.name == "aerial" }
        assertEquals("Aerial Earth", aerialTheme.title)
        assertTrue(aerialTheme.config.wallpaper)
        assertEquals(15, aerialTheme.config.wallpaper_rotation_minutes)

        val defaultTheme = themes.first { it.name == "default" }
        assertEquals("Minimal Clean", defaultTheme.title)
        assertEquals("#000000", defaultTheme.config.background_color)
    }

    @Test
    fun testUpstreamAddonsInventory() {
        val addons = AddonRepository.UPSTREAM_ADDONS
        assertEquals(5, addons.size)

        val adBlock = addons.first { it.name == "ad-blocking" }
        assertEquals("io.github.maxhayim.adblocking", adBlock.packageName)
        assertEquals("Privacy & Security", adBlock.category)

        val btConnect = addons.first { it.name == "bluetooth-connect" }
        assertEquals("com.gathin.btconnect", btConnect.packageName)
    }
}
