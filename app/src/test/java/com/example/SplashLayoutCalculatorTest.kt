package com.example

import com.example.ui.components.SplashLayoutCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashLayoutCalculatorTest {

    private data class DeviceProfile(
        val name: String,
        val fullW: Float,
        val fullH: Float,
        val safeW: Float = fullW,
        val safeH: Float = fullH,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f
    )

    @Test
    fun wordmarkFitsUnclippedWithExactArtworkAspectAcrossAllDeviceFormFactors() {
        val devices = listOf(
            DeviceProfile("Compact 16:9 phone", 360f, 640f, 360f, 592f, 0f, 4f),
            DeviceProfile("Tall 19.5:9 phone", 393f, 852f, 393f, 774f, 0f, 12f),
            DeviceProfile("Tall 20:9 phone", 412f, 915f, 412f, 835f, 0f, 14f),
            DeviceProfile("Ultra-tall 21:9 phone", 384f, 896f, 384f, 816f, 0f, 12f),
            DeviceProfile("Landscape phone w/ cutout", 915f, 412f, 835f, 380f, 14f, 0f),
            DeviceProfile("Compact landscape phone", 640f, 360f, 600f, 336f, 0f, 0f),
            DeviceProfile("Foldable unfolded portrait", 674f, 841f, 674f, 780f),
            DeviceProfile("Foldable unfolded landscape", 841f, 674f, 841f, 620f),
            DeviceProfile("10-inch tablet portrait", 800f, 1280f, 800f, 1200f),
            DeviceProfile("10-inch tablet landscape", 1280f, 800f, 1280f, 740f),
            DeviceProfile("Split-screen multi-window", 412f, 320f, 412f, 300f),
            DeviceProfile("Ultra-short multi-window strip", 600f, 180f, 600f, 168f),
            DeviceProfile("ChromeOS desktop display", 1920f, 1080f, 1920f, 1020f)
        )

        devices.forEach { d ->
            val m = SplashLayoutCalculator.compute(
                fullWidthDp = d.fullW,
                fullHeightDp = d.fullH,
                safeWidthDp = d.safeW,
                safeHeightDp = d.safeH,
                centerOffsetXDp = d.offsetX,
                centerOffsetYDp = d.offsetY
            )

            // 1. Exact 9:16 artwork aspect ratio preserved (zero stretching or distortion)
            assertEquals(
                "Aspect ratio distorted on ${d.name}",
                SplashLayoutCalculator.ARTWORK_ASPECT,
                m.renderWidthDp / m.renderHeightDp,
                0.001f
            )

            // 2. Wordmark strictly fits inside safe viewport width & height with breathing room
            assertTrue(
                "Wordmark clipped horizontally on ${d.name}: ${m.wordmarkWidthDp} vs safeW=${d.safeW}",
                m.wordmarkWidthDp <= d.safeW * 0.80f
            )
            assertTrue(
                "Wordmark clipped vertically on ${d.name}: ${m.wordmarkHeightDp} vs safeH=${d.safeH}",
                m.wordmarkHeightDp <= d.safeH * 0.66f
            )

            // 3. Wordmark remains clearly readable (never tiny stamp) on phones, tablets, landscape, and split-screen
            val minReadableWidth = minOf(220f, d.safeH * 0.95f)
            assertTrue(
                "Wordmark too small on ${d.name}: ${m.wordmarkWidthDp}dp (min=$minReadableWidth)",
                m.wordmarkWidthDp >= minReadableWidth
            )
        }
    }

    @Test
    fun tallPhonesFeatherVerticalEdgesAndWideDisplaysFeatherHorizontalEdges() {
        // Exact 9:16 full-screen with zero offset -> no feathering needed
        val exact = SplashLayoutCalculator.compute(360f, 640f)
        assertFalse(exact.featherHorizontalEdges)
        assertFalse(exact.featherVerticalEdges)

        // Tall 20:9 phone -> vertical boundaries sit inside screen -> vertical feather active
        val tall = SplashLayoutCalculator.compute(412f, 915f, 412f, 835f)
        assertFalse(tall.featherHorizontalEdges)
        assertTrue(tall.featherVerticalEdges)

        // Landscape tablet -> horizontal boundaries sit inside screen -> horizontal feather active
        val tablet = SplashLayoutCalculator.compute(1280f, 800f, 1280f, 740f)
        assertTrue(tablet.featherHorizontalEdges)
        assertFalse(tablet.featherVerticalEdges)
    }
}
