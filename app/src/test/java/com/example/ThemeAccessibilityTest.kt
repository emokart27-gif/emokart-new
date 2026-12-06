package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DayExtendedColors
import com.example.ui.theme.EmoKartDayColorScheme
import com.example.ui.theme.EmoKartNightColorScheme
import com.example.ui.theme.NightExtendedColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeAccessibilityTest {

    private fun srgbChannelToLinear(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun relativeLuminance(color: Color): Double {
        val r = srgbChannelToLinear(color.red)
        val g = srgbChannelToLinear(color.green)
        val b = srgbChannelToLinear(color.blue)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertWcagAA(label: String, fg: Color, bg: Color, minRatio: Double = 4.5) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "$label contrast ratio was ${"%.2f".format(ratio)}:1, expected >= $minRatio:1",
            ratio >= minRatio
        )
    }

    @Test
    fun appThemeMode_defaultsToSystemAndParsesAllModes() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode(""))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode("unknown"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode("system"))
        assertEquals(AppThemeMode.DAY, AppThemeMode.fromCode("DAY"))
        assertEquals(AppThemeMode.NIGHT, AppThemeMode.fromCode("night"))
    }

    @Test
    fun nightMode_avoidsPureBlackSurfacesAndHasElevatedCardSeparation() {
        val pureBlack = Color(0xFF000000)
        assertNotEquals("Night background must not be pure black", pureBlack, EmoKartNightColorScheme.background)
        assertNotEquals("Night surface must not be pure black", pureBlack, EmoKartNightColorScheme.surface)
        assertNotEquals("Night lowest container must not be pure black", pureBlack, EmoKartNightColorScheme.surfaceContainerLowest)
        assertTrue(
            "Elevated card surface should be lighter than base dark gray background",
            relativeLuminance(EmoKartNightColorScheme.surface) > relativeLuminance(EmoKartNightColorScheme.background)
        )
    }

    @Test
    fun dayMode_meetsWcagAAForAllCoreFoodDeliveryAndLegalPairs() {
        val c = EmoKartDayColorScheme
        assertWcagAA("Day onBackground / background", c.onBackground, c.background)
        assertWcagAA("Day onSurface / surface", c.onSurface, c.surface)
        assertWcagAA("Day onSurfaceVariant / surface", c.onSurfaceVariant, c.surface)
        assertWcagAA("Day onSurfaceVariant / background", c.onSurfaceVariant, c.background)
        assertWcagAA("Day onPrimary / primary button", c.onPrimary, c.primary)
        assertWcagAA("Day primary pricing / surface", c.primary, c.surface)
        assertWcagAA("Day onPrimaryContainer / primaryContainer", c.onPrimaryContainer, c.primaryContainer)
        assertWcagAA("Day onSecondary / secondary", c.onSecondary, c.secondary)
        assertWcagAA("Day onSecondaryContainer / secondaryContainer", c.onSecondaryContainer, c.secondaryContainer)
        assertWcagAA("Day onTertiaryContainer / tertiaryContainer", c.onTertiaryContainer, c.tertiaryContainer)
        assertWcagAA("Day error / surface", c.error, c.surface)
        assertWcagAA("Day onErrorContainer / errorContainer", c.onErrorContainer, c.errorContainer)
        assertWcagAA("Day rating badge text / bg", DayExtendedColors.onRatingBadge, DayExtendedColors.ratingBadgeBg)
        assertWcagAA("Day legal link / surfaceContainerLow", DayExtendedColors.legalLink, c.surfaceContainerLow)
    }

    @Test
    fun nightMode_meetsWcagAAForAllCoreFoodDeliveryAndLegalPairs() {
        val c = EmoKartNightColorScheme
        assertWcagAA("Night onBackground / background", c.onBackground, c.background)
        assertWcagAA("Night onSurface / surface", c.onSurface, c.surface)
        assertWcagAA("Night onSurfaceVariant / surface", c.onSurfaceVariant, c.surface)
        assertWcagAA("Night onSurfaceVariant / background", c.onSurfaceVariant, c.background)
        assertWcagAA("Night onPrimary / primary button", c.onPrimary, c.primary)
        assertWcagAA("Night primary pricing / surface", c.primary, c.surface)
        assertWcagAA("Night onPrimaryContainer / primaryContainer", c.onPrimaryContainer, c.primaryContainer)
        assertWcagAA("Night onSecondary / secondary", c.onSecondary, c.secondary)
        assertWcagAA("Night onSecondaryContainer / secondaryContainer", c.onSecondaryContainer, c.secondaryContainer)
        assertWcagAA("Night onTertiaryContainer / tertiaryContainer", c.onTertiaryContainer, c.tertiaryContainer)
        assertWcagAA("Night error / surface", c.error, c.surface)
        assertWcagAA("Night onErrorContainer / errorContainer", c.onErrorContainer, c.errorContainer)
        assertWcagAA("Night rating badge text / bg", NightExtendedColors.onRatingBadge, NightExtendedColors.ratingBadgeBg)
        assertWcagAA("Night legal link / surfaceContainerLow", NightExtendedColors.legalLink, c.surfaceContainerLow)
    }
}
