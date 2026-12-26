package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * User-selectable appearance modes persisted locally via SharedPreferences.
 * Defaults to [DAY] (Light Mode) with accessible Dark Red (#991B1B) brand styling,
 * while allowing manual switch to System Default or Night Mode at any time.
 */
enum class AppThemeMode(
    val code: String,
    val label: String,
    val description: String
) {
    DAY(
        code = "day",
        label = "Day Mode",
        description = "Clean light surfaces with Dark Red primary actions and crisp contrast"
    ),
    SYSTEM(
        code = "system",
        label = "System Default",
        description = "Automatically matches your device display theme"
    ),
    NIGHT(
        code = "night",
        label = "Night Mode",
        description = "Deep charcoal surfaces with accessible Crimson and Amber accents"
    );

    companion object {
        fun fromCode(raw: String?): AppThemeMode {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.code == clean } ?: DAY
        }
    }
}

// ============================================================================
// BRAND, BUTTON & TOGGLE SWITCH CORE TOKENS (WCAG AA/AAA Verified)
// ============================================================================
val BrandPrimaryRed = Color(0xFF991B1B)         // Dark Red primary CTA (8.08:1 with #FFFFFF)
val BrandPrimaryPressed = Color(0xFF7F1D1D)     // Pressed CTA state (10.17:1 with #FFFFFF)
val BrandOnPrimary = Color(0xFFFFFFFF)          // Pure White text/icons on primary buttons
val BrandPrimaryContainer = Color(0xFFFEE2E2)   // Soft tint for active chips/highlights
val BrandOnPrimaryContainer = Color(0xFF450A0A) // Deep burgundy ink (12.5:1 on #FEE2E2)

val AccentPromoAmber = Color(0xFFB45309)        // Accent / Promo / Pending actions (5.02:1 with #FFFFFF)
val OnAccentPromoAmber = Color(0xFFFFFFFF)      // White text/icons on #B45309

val DestructiveRed = Color(0xFFB91C1C)          // Destructive actions (6.47:1 on #FFFFFF)
val OnDestructiveRed = Color(0xFFFFFFFF)

val ButtonDisabledContainerDay = Color(0xFFE4E4E7) // Disabled button background (Light)
val ButtonDisabledContentDay = Color(0xFF71717A)   // Disabled button text/icon (Light)
val ButtonDisabledContainerNight = Color(0xFF3F3F46)
val ButtonDisabledContentNight = Color(0xFFA1A1AA)

val SwitchCheckedTrackGreen = Color(0xFF15803D) // Emerald Green ON track (5.02:1 with #FFFFFF)
val SwitchCheckedThumbWhite = Color(0xFFFFFFFF) // Pure White ON thumb
val SwitchUncheckedTrackDay = Color(0xFFE4E4E7) // Subtle Zinc-200 OFF track
val SwitchUncheckedBorderDay = Color(0xFF71717A)// Visible 2dp outline (4.83:1 on #FFFFFF)
val SwitchUncheckedThumbDay = Color(0xFF52525B) // High-contrast OFF thumb (6.0:1 on #E4E4E7)

val SwitchUncheckedTrackNight = Color(0xFF27272A)
val SwitchUncheckedBorderNight = Color(0xFFA1A1AA)
val SwitchUncheckedThumbNight = Color(0xFFD4D4D8)

// ============================================================================
// STATUS SEMANTIC COLORS — Accessible WCAG AA (4.5:1+ on white/off-white)
// ============================================================================
val StatusSuccessGreen = Color(0xFF15803D)      // Open / In Stock / Delivered (5.02:1 on #FFFFFF)
val StatusSuccessBgDay = Color(0xFFDCFCE7)      // Soft emerald tint container
val StatusOnSuccessBgDay = Color(0xFF14532D)    // Deep forest text (9.3:1 on #DCFCE7)

val StatusWarningAmber = AccentPromoAmber       // #B45309 Preparing / Promo / Pending (5.02:1 on #FFFFFF)
val StatusWarningBgDay = Color(0xFFFEF3C7)      // Soft amber tint container
val StatusOnWarningBgDay = Color(0xFF78350F)    // Deep amber ink (8.1:1 on #FEF3C7)

val StatusErrorRed = DestructiveRed             // #B91C1C Out of Stock / Cancelled / Destructive (6.47:1 on #FFFFFF)
val StatusErrorBgDay = Color(0xFFFEE2E2)        // Soft red tint container
val StatusOnErrorBgDay = Color(0xFF450A0A)      // Deep crimson text (12.5:1 on #FEE2E2)

// ============================================================================
// DAY MODE (LIGHT THEME — DEFAULT) TOKENS
// ============================================================================
val DayPrimary = BrandPrimaryRed                // #991B1B Dark Red
val DayOnPrimary = BrandOnPrimary               // #FFFFFF
val DayPrimaryContainer = BrandPrimaryContainer // #FEE2E2
val DayOnPrimaryContainer = BrandOnPrimaryContainer // #450A0A

val DaySecondary = AccentPromoAmber             // #B45309 Accent / Promo / Pending Status Actions
val DayOnSecondary = OnAccentPromoAmber         // #FFFFFF (5.02:1 WCAG AA on #B45309)
val DaySecondaryContainer = StatusWarningBgDay  // #FEF3C7
val DayOnSecondaryContainer = StatusOnWarningBgDay // #78350F (8.1:1 AAA)

val DayTertiary = AccentPromoAmber              // #B45309 Preparing / Low Stock / Promo
val DayOnTertiary = OnAccentPromoAmber          // #FFFFFF (5.02:1 on #B45309)
val DayTertiaryContainer = StatusWarningBgDay   // #FEF3C7
val DayOnTertiaryContainer = StatusOnWarningBgDay // #78350F

val DayBackground = Color(0xFFFAFAFA)           // App Background
val DaySurface = Color(0xFFFFFFFF)              // Card / Sheet Surface
val DaySurfaceVariant = Color(0xFFF4F4F5)       // Subtle Zinc-100 search bar & chip tint
val DaySurfaceContainerLowest = Color(0xFFFFFFFF)
val DaySurfaceContainerLow = Color(0xFFFFFFFF)  // Pure White bottom navigation bar
val DaySurfaceContainer = Color(0xFFFAFAFA)
val DaySurfaceContainerHigh = Color(0xFFF4F4F5)
val DaySurfaceContainerHighest = Color(0xFFE4E4E7)

val DayOnBackground = Color(0xFF18181B)         // Primary Body Text (16.9:1 AAA on #FAFAFA)
val DayOnSurface = Color(0xFF18181B)            // Primary Body Text (17.7:1 AAA on #FFFFFF)
val DayOnSurfaceVariant = Color(0xFF52525B)     // Secondary Muted Text (7.69:1 AAA on #FFFFFF)
val DayOutline = Color(0xFFE4E4E7)              // Divider / Subtle Border
val DayOutlineVariant = Color(0xFFE4E4E7)       // Divider / Subtle Border
val DayInverseSurface = Color(0xFF18181B)
val DayInverseOnSurface = Color(0xFFFAFAFA)

val DayError = DestructiveRed                   // #B91C1C Destructive / Errors (6.47:1 with #FFFFFF)
val DayOnError = OnDestructiveRed               // #FFFFFF
val DayErrorContainer = StatusErrorBgDay        // #FEE2E2
val DayOnErrorContainer = StatusOnErrorBgDay    // #450A0A

// ============================================================================
// NIGHT MODE (DARK THEME) TOKENS — Deep Zinc + Accessible Crimson & Amber
// ============================================================================
val NightPrimary = Color(0xFFF87171)            // Accessible soft crimson on dark surfaces (6.3:1 on #27272A)
val NightPrimaryPressed = Color(0xFFEF4444)     // Pressed dark-mode primary
val NightOnPrimary = Color(0xFF450A0A)          // Deep burgundy ink on #F87171 (7.8:1 AAA)
val NightPrimaryContainer = Color(0xFF7F1D1D)   // Deep dark-red container
val NightOnPrimaryContainer = Color(0xFFFEE2E2) // Crisp rose-white ink (8.4:1 AAA)

val NightSecondary = Color(0xFFFBBF24)          // Warm accessible amber on dark surfaces
val NightOnSecondary = Color(0xFF18181B)        // Deep zinc ink (11.5:1 AAA)
val NightSecondaryContainer = Color(0xFF451A03) // Deep warm amber container
val NightOnSecondaryContainer = Color(0xFFFEF3C7)

val NightTertiary = Color(0xFFFBBF24)           // Accessible warm amber highlight on dark surface
val NightOnTertiary = Color(0xFF18181B)
val NightTertiaryContainer = Color(0xFF451A03)
val NightOnTertiaryContainer = Color(0xFFFEF3C7)

val NightBackground = Color(0xFF18181B)         // Deep Zinc-900 canvas (avoids pure black)
val NightSurface = Color(0xFF27272A)            // Elevated Zinc-800 card surface
val NightSurfaceVariant = Color(0xFF3F3F46)     // Search bar & pill interior
val NightSurfaceContainerLowest = Color(0xFF121215)
val NightSurfaceContainerLow = Color(0xFF1F1F23)// Bottom navigation bar
val NightSurfaceContainer = Color(0xFF27272A)
val NightSurfaceContainerHigh = Color(0xFF323237)
val NightSurfaceContainerHighest = Color(0xFF3F3F46)

val NightOnBackground = Color(0xFFFAFAFA)       // Crisp off-white text (16.9:1 AAA)
val NightOnSurface = Color(0xFFFAFAFA)          // Crisp off-white text (14.4:1 AAA)
val NightOnSurfaceVariant = Color(0xFFD4D4D8)   // Muted zinc-300 text (10.1:1 AAA)
val NightOutline = Color(0xFF3F3F46)            // Zinc-700 card & chip borders
val NightOutlineVariant = Color(0xFF3F3F46)     // Subtle divider border
val NightInverseSurface = Color(0xFFFAFAFA)
val NightInverseOnSurface = Color(0xFF18181B)

val NightError = Color(0xFFFCA5A5)              // Accessible destructive coral on dark (8.6:1)
val NightOnError = Color(0xFF450A0A)
val NightErrorContainer = Color(0xFF450A0A)
val NightOnErrorContainer = Color(0xFFFEE2E2)

// ============================================================================
// LEGACY COMPATIBILITY ALIASES (Harmonized with Dark Red & Accessible Statuses)
// ============================================================================
val ZomatoRed = DayPrimary                      // #991B1B Primary Brand Dark Red
val ZomatoOnRed = DayOnPrimary                  // #FFFFFF
val ZomatoBlushContainer = DayPrimaryContainer  // #FEE2E2
val ZomatoOnBlushContainer = DayOnPrimaryContainer

val ZomatoEmerald = StatusSuccessGreen          // #15803D Open / Delivered / Switch ON Green
val ZomatoOnEmerald = Color(0xFFFFFFFF)
val ZomatoEmeraldContainer = StatusSuccessBgDay
val ZomatoOnEmeraldContainer = StatusOnSuccessBgDay

val ZomatoAmber = DaySecondary                  // #B45309 Accent / Promo / Pending Status
val ZomatoOnAmber = DayOnSecondary              // #FFFFFF
val ZomatoAmberContainer = DaySecondaryContainer
val ZomatoOnAmberContainer = DayOnSecondaryContainer

val ZomatoCanvas = DayBackground
val ZomatoCardSurface = DaySurface
val ZomatoSurfaceSoft = DaySurfaceVariant
val ZomatoBorder = DayOutline
val ZomatoInk = DayOnBackground
val ZomatoSlate = DayOnSurfaceVariant

val DarkBackground = NightBackground
val DarkSurface = NightSurface
val DarkSurfaceVariant = NightSurfaceVariant
val DarkOutline = NightOutline
val DarkText = NightOnBackground
val DarkMutedText = NightOnSurfaceVariant

val CrimsonContainerDark = NightPrimaryContainer
val CrimsonBorderDark = NightOutline
val CrimsonGlowDark = NightPrimaryContainer

val ErrorRed = StatusErrorRed
val ErrorContainer = StatusErrorBgDay
val OnErrorContainer = StatusOnErrorBgDay
