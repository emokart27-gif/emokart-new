package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * User-selectable appearance modes persisted locally via SharedPreferences.
 * Defaults to [SYSTEM] to respect the Android OS-level dark mode setting.
 */
enum class AppThemeMode(
    val code: String,
    val label: String,
    val description: String
) {
    SYSTEM(
        code = "system",
        label = "System Default",
        description = "Automatically matches your device display theme"
    ),
    DAY(
        code = "day",
        label = "Day Mode",
        description = "Warm cream ivory and royal maroon surfaces for daytime clarity"
    ),
    NIGHT(
        code = "night",
        label = "Night Mode",
        description = "Deep espresso-burgundy surfaces with warm amber accents for night comfort"
    );

    companion object {
        fun fromCode(raw: String?): AppThemeMode {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.code == clean } ?: SYSTEM
        }
    }
}

// ============================================================================
// DAY MODE (LIGHT THEME) TOKENS — Warm Cream Ivory & Royal Maroon (WCAG AA/AAA)
// ============================================================================
val DayPrimary = Color(0xFF8E1420)             // Royal Maroon / Wine Crimson: 8.2:1 with #FFFFFF
val DayOnPrimary = Color(0xFFFFFFFF)
val DayPrimaryContainer = Color(0xFFFBE4DF)    // Soft warm blush-peach pill tint
val DayOnPrimaryContainer = Color(0xFF5A0B13)  // Deep burgundy ink: 11.4:1 on DayPrimaryContainer

val DaySecondary = Color(0xFF2E7D32)           // Fresh Leaf Veg/Open green: 5.1:1 with #FFFFFF
val DayOnSecondary = Color(0xFFFFFFFF)
val DaySecondaryContainer = Color(0xFFEAF5E4)  // Soft warm sage-cream container
val DayOnSecondaryContainer = Color(0xFF144218)

val DayTertiary = Color(0xFFB45309)            // Warm golden-amber accent: 5.02:1 with #FFFFFF
val DayOnTertiary = Color(0xFFFFFFFF)
val DayTertiaryContainer = Color(0xFFFEF0D5)
val DayOnTertiaryContainer = Color(0xFF572705)

val DayBackground = Color(0xFFFFF8F1)          // Warm creamy ivory canvas
val DaySurface = Color(0xFFFFFDF9)             // Crisp warm ivory-white elevated card
val DaySurfaceVariant = Color(0xFFF7ECE1)      // Warm soft sand-cream search/pill surface
val DaySurfaceContainerLowest = Color(0xFFFFFFFF)
val DaySurfaceContainerLow = Color(0xFFFFFAF4) // Bottom navigation bar warm cream
val DaySurfaceContainer = Color(0xFFF9EFE4)
val DaySurfaceContainerHigh = Color(0xFFF3E4D5)
val DaySurfaceContainerHighest = Color(0xFFEAD7C5)

val DayOnBackground = Color(0xFF1E120E)        // Deep espresso ink: 17.5:1 on DayBackground
val DayOnSurface = Color(0xFF1E120E)           // 18.0:1 on DaySurface
val DayOnSurfaceVariant = Color(0xFF6B5347)    // Warm cocoa-taupe muted text: 6.4:1 on DaySurface
val DayOutline = Color(0xFFE0C7B2)             // Warm biscuit-tan card & chip outline
val DayOutlineVariant = Color(0xFFEDD9C8)      // Soft cream-tan divider & inner border
val DayInverseSurface = Color(0xFF26140E)
val DayInverseOnSurface = Color(0xFFFFF7EF)

val DayError = Color(0xFFB91C1C)               // Deep crimson Non-Veg / SOS / Error: 6.47:1 with #FFFFFF
val DayOnError = Color(0xFFFFFFFF)
val DayErrorContainer = Color(0xFFFCE8E3)      // Soft warm peach-rose container
val DayOnErrorContainer = Color(0xFF6B0E15)

// ============================================================================
// NIGHT MODE (DARK THEME) TOKENS — Deep Espresso Burgundy + Glowing Sunset Amber
// ============================================================================
val NightPrimary = Color(0xFFFB923C)           // Luminous Sunset Amber-Orange: 8.9:1 with NightOnPrimary
val NightOnPrimary = Color(0xFF1D0B04)         // Deep espresso ink on bright amber controls
val NightPrimaryContainer = Color(0xFF3E1C0C)  // Deep roasted amber-bronze glass container
val NightOnPrimaryContainer = Color(0xFFFFDFC4)

val NightSecondary = Color(0xFF4ADE80)         // Vibrant leaf emerald: 9.8:1 with NightOnSecondary
val NightOnSecondary = Color(0xFF062310)
val NightSecondaryContainer = Color(0xFF24160B)// Warm deep olive-espresso container
val NightOnSecondaryContainer = Color(0xFFD9F99D)

val NightTertiary = Color(0xFFFBBF24)          // Warm glowing golden star/badge amber
val NightOnTertiary = Color(0xFF241400)
val NightTertiaryContainer = Color(0xFF3A2208)
val NightOnTertiaryContainer = Color(0xFFFDE68A)

val NightBackground = Color(0xFF140906)        // Deep espresso-mahogany obsidian (never pure #000000)
val NightSurface = Color(0xFF1F100B)           // Elevated dark roasted cocoa card surface
val NightSurfaceVariant = Color(0xFF28150E)    // Search bar & pill interior
val NightSurfaceContainerLowest = Color(0xFF100705)
val NightSurfaceContainerLow = Color(0xFF190C08) // Deep espresso bottom navigation bar
val NightSurfaceContainer = Color(0xFF22120C)
val NightSurfaceContainerHigh = Color(0xFF2C170F)
val NightSurfaceContainerHighest = Color(0xFF381E14)

val NightOnBackground = Color(0xFFFFF7EF)      // Crisp warm cream-white: 17.6:1 on NightBackground
val NightOnSurface = Color(0xFFFFF7EF)         // 16.4:1 on NightSurface
val NightOnSurfaceVariant = Color(0xFFD1B6A5)  // Warm latte-sand muted text: 8.9:1 on NightSurface
val NightOutline = Color(0xFFD96B27)           // Luminous copper-amber outline for night cards & chips
val NightOutlineVariant = Color(0xFF5C2914)    // Subtle burnt-copper divider & inner border
val NightInverseSurface = Color(0xFFF7EADF)
val NightInverseOnSurface = Color(0xFF1E120E)

val NightError = Color(0xFFF87171)             // Luminous coral-red: 6.1:1 on NightSurface
val NightOnError = Color(0xFF2B0606)
val NightErrorContainer = Color(0xFF3A100C)    // Deep crimson-espresso glass
val NightOnErrorContainer = Color(0xFFFFDAD6)

// ============================================================================
// LEGACY COMPATIBILITY ALIASES (harmonized with Royal Maroon / Sunset Amber)
// ============================================================================
val ZomatoRed = DayPrimary
val ZomatoOnRed = DayOnPrimary
val ZomatoBlushContainer = DayPrimaryContainer
val ZomatoOnBlushContainer = DayOnPrimaryContainer

val ZomatoEmerald = DaySecondary
val ZomatoOnEmerald = DayOnSecondary
val ZomatoEmeraldContainer = NightSecondaryContainer
val ZomatoOnEmeraldContainer = NightOnSecondaryContainer

val ZomatoAmber = DayTertiary
val ZomatoOnAmber = DayOnTertiary
val ZomatoAmberContainer = NightTertiaryContainer
val ZomatoOnAmberContainer = NightOnTertiaryContainer

val ZomatoCanvas = NightBackground
val ZomatoCardSurface = NightSurface
val ZomatoSurfaceSoft = NightSurfaceVariant
val ZomatoBorder = NightOutline
val ZomatoInk = NightOnBackground
val ZomatoSlate = NightOnSurfaceVariant

val DarkBackground = NightBackground
val DarkSurface = NightSurface
val DarkSurfaceVariant = NightSurfaceVariant
val DarkOutline = NightOutline
val DarkText = NightOnBackground
val DarkMutedText = NightOnSurfaceVariant

val CrimsonContainerDark = NightPrimaryContainer
val CrimsonBorderDark = Color(0xFF7A3316)
val CrimsonGlowDark = Color(0xFF421C0D)

val ErrorRed = NightError
val ErrorContainer = NightErrorContainer
val OnErrorContainer = NightOnErrorContainer
