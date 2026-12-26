package com.example

import com.example.model.BannerDisplaySettings
import com.example.model.BannerScrollMode
import com.example.ui.components.BannerAutoRunEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BannerDisplaySettingsTest {

    @Test
    fun bannerScrollMode_resolvesValidCodesAndFallsBackToAutoSlide() {
        assertEquals(BannerScrollMode.AUTO_SLIDE, BannerScrollMode.fromCode("AUTO_SLIDE"))
        assertEquals(BannerScrollMode.CONTINUOUS_MARQUEE, BannerScrollMode.fromCode("continuous_marquee"))
        assertEquals(BannerScrollMode.FADE_TRANSITION, BannerScrollMode.fromCode("FADE_TRANSITION"))
        assertEquals(BannerScrollMode.VERTICAL_SLIDE, BannerScrollMode.fromCode("VERTICAL_SLIDE"))
        assertEquals(BannerScrollMode.MANUAL_ONLY, BannerScrollMode.fromCode("MANUAL_ONLY"))
        assertEquals(BannerScrollMode.AUTO_SLIDE, BannerScrollMode.fromCode("UNKNOWN"))
        assertEquals(BannerScrollMode.AUTO_SLIDE, BannerScrollMode.fromCode(null))
    }

    @Test
    fun bannerDisplaySettings_clampsIntervalAndRespectsManualOnlyMode() {
        val defaultSettings = BannerDisplaySettings()
        assertTrue(defaultSettings.isAutoRunning())
        assertEquals(4, defaultSettings.effectiveIntervalSeconds())
        assertEquals(4000L, defaultSettings.effectiveIntervalMillis())

        val tooFast = BannerDisplaySettings(scrollMode = "AUTO_SLIDE", autoPlayEnabled = true, intervalSeconds = 0)
        assertEquals(2, tooFast.effectiveIntervalSeconds())

        val tooSlow = BannerDisplaySettings(scrollMode = "FADE_TRANSITION", autoPlayEnabled = true, intervalSeconds = 99)
        assertEquals(15, tooSlow.effectiveIntervalSeconds())

        val manual = BannerDisplaySettings(scrollMode = "MANUAL_ONLY", autoPlayEnabled = true, intervalSeconds = 4)
        assertFalse(manual.isAutoRunning())

        val paused = BannerDisplaySettings(scrollMode = "AUTO_SLIDE", autoPlayEnabled = false, intervalSeconds = 4)
        assertFalse(paused.isAutoRunning())
    }

    @Test
    fun bannerAutoRunEngine_advancesAndWrapsIndicesAndCalculatesMarqueeSpeed() {
        assertEquals(0, BannerAutoRunEngine.nextBannerIndex(0, 1))
        assertEquals(1, BannerAutoRunEngine.nextBannerIndex(0, 3))
        assertEquals(2, BannerAutoRunEngine.nextBannerIndex(1, 3))
        assertEquals(0, BannerAutoRunEngine.nextBannerIndex(2, 3))

        assertEquals(2, BannerAutoRunEngine.previousBannerIndex(0, 3))
        assertEquals(0, BannerAutoRunEngine.previousBannerIndex(1, 3))

        val fastSpeed = BannerAutoRunEngine.marqueeSpeedDpPerSecond(2)
        val normalSpeed = BannerAutoRunEngine.marqueeSpeedDpPerSecond(4)
        val slowSpeed = BannerAutoRunEngine.marqueeSpeedDpPerSecond(12)
        assertTrue(fastSpeed > normalSpeed)
        assertTrue(normalSpeed > slowSpeed)
        assertTrue(slowSpeed >= 28f)
        assertTrue(fastSpeed <= 150f)
    }
}
