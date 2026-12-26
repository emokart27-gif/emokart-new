package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AccentPromoAmber
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BrandPrimaryPressed
import com.example.ui.theme.BrandPrimaryRed
import com.example.ui.theme.ButtonDisabledContainerDay
import com.example.ui.theme.ButtonDisabledContentDay
import com.example.ui.theme.DayExtendedColors
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.EmoKartDayColorScheme
import com.example.ui.theme.EmoKartNightColorScheme
import com.example.ui.theme.NightExtendedColors
import com.example.ui.theme.OnAccentPromoAmber
import com.example.ui.theme.SwitchCheckedThumbWhite
import com.example.ui.theme.SwitchCheckedTrackGreen
import com.example.ui.theme.SwitchUncheckedBorderDay
import com.example.ui.theme.SwitchUncheckedThumbDay
import com.example.ui.theme.SwitchUncheckedTrackDay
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
    fun appThemeMode_defaultsToLightDayModeAndParsesAllModes() {
        assertEquals(AppThemeMode.DAY, AppThemeMode.fromCode(null))
        assertEquals(AppThemeMode.DAY, AppThemeMode.fromCode(""))
        assertEquals(AppThemeMode.DAY, AppThemeMode.fromCode("unknown"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode("system"))
        assertEquals(AppThemeMode.DAY, AppThemeMode.fromCode("DAY"))
        assertEquals(AppThemeMode.NIGHT, AppThemeMode.fromCode("night"))
    }

    @Test
    fun lightMode_matchesSpecifiedDarkRedBrandAndControlHexTokens() {
        val c = EmoKartDayColorScheme
        assertEquals(Color(0xFF991B1B), c.primary)
        assertEquals(Color(0xFFFFFFFF), c.onPrimary)
        assertEquals(Color(0xFF7F1D1D), BrandPrimaryPressed)
        assertEquals(Color(0xFFFEE2E2), c.primaryContainer)
        assertEquals(Color(0xFF450A0A), c.onPrimaryContainer)
        assertEquals(Color(0xFFFAFAFA), c.background)
        assertEquals(Color(0xFFFFFFFF), c.surface)
        assertEquals(Color(0xFF18181B), c.onBackground)
        assertEquals(Color(0xFF18181B), c.onSurface)
        assertEquals(Color(0xFF52525B), c.onSurfaceVariant)
        assertEquals(Color(0xFFE4E4E7), c.outline)
        assertEquals(Color(0xFFE4E4E7), c.outlineVariant)
        assertEquals(Color(0xFFB45309), AccentPromoAmber)
        assertEquals(Color(0xFFFFFFFF), OnAccentPromoAmber)
        assertEquals(Color(0xFFB91C1C), DestructiveRed)
        assertEquals(Color(0xFFE4E4E7), ButtonDisabledContainerDay)
        assertEquals(Color(0xFF71717A), ButtonDisabledContentDay)
        assertEquals(Color(0xFF15803D), SwitchCheckedTrackGreen)
        assertEquals(Color(0xFFFFFFFF), SwitchCheckedThumbWhite)
        assertEquals(Color(0xFFE4E4E7), SwitchUncheckedTrackDay)
        assertEquals(Color(0xFF71717A), SwitchUncheckedBorderDay)
        assertEquals(Color(0xFF52525B), SwitchUncheckedThumbDay)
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
    fun dayMode_meetsWcagAAForAllCoreFoodDeliveryButtonsSwitchesAndLegalPairs() {
        val c = EmoKartDayColorScheme
        assertWcagAA("Day onBackground / background", c.onBackground, c.background)
        assertWcagAA("Day onSurface / surface", c.onSurface, c.surface)
        assertWcagAA("Day onSurfaceVariant / surface", c.onSurfaceVariant, c.surface)
        assertWcagAA("Day onSurfaceVariant / background", c.onSurfaceVariant, c.background)
        assertWcagAA("Day onPrimary / primary button", c.onPrimary, c.primary)
        assertWcagAA("Day onPrimary / primary pressed button", c.onPrimary, BrandPrimaryPressed)
        assertWcagAA("Day primary outlined / surface", c.primary, c.surface)
        assertWcagAA("Day onPrimaryContainer / primaryContainer", c.onPrimaryContainer, c.primaryContainer)
        assertWcagAA("Day onSecondary / secondary accent button", c.onSecondary, c.secondary)
        assertWcagAA("Day onSecondaryContainer / secondaryContainer", c.onSecondaryContainer, c.secondaryContainer)
        assertWcagAA("Day onTertiaryContainer / tertiaryContainer", c.onTertiaryContainer, c.tertiaryContainer)
        assertWcagAA("Day destructive error / surface", c.error, c.surface)
        assertWcagAA("Day onErrorContainer / errorContainer", c.onErrorContainer, c.errorContainer)
        assertWcagAA("Day rating badge text / bg", DayExtendedColors.onRatingBadge, DayExtendedColors.ratingBadgeBg)
        assertWcagAA("Day legal link / surfaceContainerLow", DayExtendedColors.legalLink, c.surfaceContainerLow)

        // Non-text UI component contrast >= 3.0:1 for toggle switches & outlined borders
        assertWcagAA("Switch ON track / surface", SwitchCheckedTrackGreen, c.surface, minRatio = 3.0)
        assertWcagAA("Switch ON thumb / ON track", SwitchCheckedThumbWhite, SwitchCheckedTrackGreen, minRatio = 3.0)
        assertWcagAA("Switch OFF border / surface", SwitchUncheckedBorderDay, c.surface, minRatio = 3.0)
        assertWcagAA("Switch OFF thumb / OFF track", SwitchUncheckedThumbDay, SwitchUncheckedTrackDay, minRatio = 3.0)
        assertWcagAA("Outlined primary border / surface", BrandPrimaryRed, c.surface, minRatio = 3.0)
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
