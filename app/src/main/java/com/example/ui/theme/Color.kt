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
        description = "Bright, crisp light surfaces for daytime clarity"
    ),
    NIGHT(
        code = "night",
        label = "Night Mode",
        description = "Low-glare dark gray surfaces for comfortable night browsing"
    );

    companion object {
        fun fromCode(raw: String?): AppThemeMode {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.code == clean } ?: SYSTEM
        }
    }
}

// ============================================================================
// DAY MODE (LIGHT THEME) TOKENS — WCAG AA (>= 4.5:1 normal text, >= 3:1 large)
// ============================================================================
val DayPrimary = Color(0xFFC81924)             // Deep crimson: 5.66:1 with #FFFFFF
val DayOnPrimary = Color(0xFFFFFFFF)
val DayPrimaryContainer = Color(0xFFFFE4E6)
val DayOnPrimaryContainer = Color(0xFF6F0A14)  // 11.2:1 on DayPrimaryContainer

val DaySecondary = Color(0xFF15803D)           // Accessible Veg/Success emerald: 5.14:1 with #FFFFFF
val DayOnSecondary = Color(0xFFFFFFFF)
val DaySecondaryContainer = Color(0xFFDCFCE7)
val DayOnSecondaryContainer = Color(0xFF0E4423)

val DayTertiary = Color(0xFFB45309)            // Accessible amber/rating accent: 5.02:1 with #FFFFFF
val DayOnTertiary = Color(0xFFFFFFFF)
val DayTertiaryContainer = Color(0xFFFEF3C7)
val DayOnTertiaryContainer = Color(0xFF572705)

val DayBackground = Color(0xFFF8F7F6)          // Warm off-white canvas
val DaySurface = Color(0xFFFFFFFF)             // Crisp elevated card surface
val DaySurfaceVariant = Color(0xFFF1EFEF)
val DaySurfaceContainerLowest = Color(0xFFFFFFFF)
val DaySurfaceContainerLow = Color(0xFFFAF8F8)
val DaySurfaceContainer = Color(0xFFF3F1F1)
val DaySurfaceContainerHigh = Color(0xFFEBE8E8)
val DaySurfaceContainerHighest = Color(0xFFE2DFDF)

val DayOnBackground = Color(0xFF18181B)        // 17.2:1 on DayBackground
val DayOnSurface = Color(0xFF18181B)           // 18.1:1 on DaySurface
val DayOnSurfaceVariant = Color(0xFF52525B)    // 7.1:1 on DaySurface, 6.6:1 on DayBackground
val DayOutline = Color(0xFFC4C4CC)
val DayOutlineVariant = Color(0xFFE2E2E7)
val DayInverseSurface = Color(0xFF27272A)
val DayInverseOnSurface = Color(0xFFFAFAFA)

val DayError = Color(0xFFB91C1C)               // 6.47:1 on #FFFFFF
val DayOnError = Color(0xFFFFFFFF)
val DayErrorContainer = Color(0xFFFEE2E2)
val DayOnErrorContainer = Color(0xFF7F1D1D)

// ============================================================================
// NIGHT MODE (DARK THEME) TOKENS — Dark Gray (#121212, NO #000000), Desaturated
// ============================================================================
val NightPrimary = Color(0xFFF06A73)           // Desaturated crimson coral: 6.58:1 with NightOnPrimary, 5.77:1 on #1C1C20
val NightOnPrimary = Color(0xFF180305)         // Deep burgundy ink on desaturated primary
val NightPrimaryContainer = Color(0xFF4A1920)
val NightOnPrimaryContainer = Color(0xFFFFD9DC)

val NightSecondary = Color(0xFF4ADE80)         // Desaturated mint emerald: 9.8:1 with NightOnSecondary
val NightOnSecondary = Color(0xFF042411)
val NightSecondaryContainer = Color(0xFF13311F)
val NightOnSecondaryContainer = Color(0xFFA7F3C5)

val NightTertiary = Color(0xFFFBBF24)          // Soft warm amber
val NightOnTertiary = Color(0xFF241500)
val NightTertiaryContainer = Color(0xFF382809)
val NightOnTertiaryContainer = Color(0xFFFDE68A)

val NightBackground = Color(0xFF121212)        // Material 3 dark gray base (never pure #000000)
val NightSurface = Color(0xFF1C1C20)           // Elevated dark card surface
val NightSurfaceVariant = Color(0xFF25252B)
val NightSurfaceContainerLowest = Color(0xFF121212)
val NightSurfaceContainerLow = Color(0xFF18181C)
val NightSurfaceContainer = Color(0xFF1E1E24)
val NightSurfaceContainerHigh = Color(0xFF27272F)
val NightSurfaceContainerHighest = Color(0xFF31313B)

val NightOnBackground = Color(0xFFF4F4F5)      // 17.0:1 on #121212
val NightOnSurface = Color(0xFFF4F4F5)         // 15.4:1 on #1C1C20
val NightOnSurfaceVariant = Color(0xFFB8B8C2)  // 8.5:1 on #1C1C20
val NightOutline = Color(0xFF454552)
val NightOutlineVariant = Color(0xFF2E2E38)
val NightInverseSurface = Color(0xFFE4E4E7)
val NightInverseOnSurface = Color(0xFF18181B)

val NightError = Color(0xFFF87171)             // Desaturated error red: 5.9:1 on #1C1C20
val NightOnError = Color(0xFF2B0404)
val NightErrorContainer = Color(0xFF52171B)
val NightOnErrorContainer = Color(0xFFFFDAD6)

// ============================================================================
// LEGACY COMPATIBILITY ALIASES (preserved so existing screens compile cleanly)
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
val CrimsonBorderDark = Color(0xFF5A1E26)
val CrimsonGlowDark = Color(0xFF52121A)

val ErrorRed = NightError
val ErrorContainer = NightErrorContainer
val OnErrorContainer = NightOnErrorContainer
