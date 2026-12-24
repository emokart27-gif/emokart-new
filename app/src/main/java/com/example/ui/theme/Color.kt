package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * User-selectable appearance modes persisted locally via SharedPreferences.
 * Defaults to [SYSTEM] so the app respects the user's device display theme on first launch,
 * while allowing manual override to Day Mode or Night Mode at any time.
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
        description = "Clean off-white canvas with Fresh Emerald Green and Warm Amber highlights"
    ),
    NIGHT(
        code = "night",
        label = "Night Mode",
        description = "Deep slate dark surfaces with Fresh Emerald and Warm Amber accents"
    );

    companion object {
        fun fromCode(raw: String?): AppThemeMode {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.code == clean } ?: SYSTEM
        }
    }
}

// ============================================================================
// STATUS SEMANTIC COLORS — Accessible WCAG AA (4.5:1+ on white/off-white)
// ============================================================================
val StatusSuccessGreen = Color(0xFF15803D)      // In Stock / Delivered (5.02:1 on #FFFFFF)
val StatusSuccessBgDay = Color(0xFFDCFCE7)      // Soft emerald tint container
val StatusOnSuccessBgDay = Color(0xFF14532D)    // Deep forest text (9.3:1 on #DCFCE7)

val StatusWarningAmber = Color(0xFFB45309)      // Preparing / Low Stock (5.02:1 on #FFFFFF)
val StatusWarningBgDay = Color(0xFFFEF3C7)      // Soft amber tint container
val StatusOnWarningBgDay = Color(0xFF78350F)    // Deep amber ink (8.1:1 on #FEF3C7)

val StatusErrorRed = Color(0xFFDC2626)          // Out of Stock / Errors (4.83:1 on #FFFFFF)
val StatusErrorBgDay = Color(0xFFFEE2E2)        // Soft red tint container
val StatusOnErrorBgDay = Color(0xFF7F1D1D)      // Deep crimson text (8.4:1 on #FEE2E2)

// ============================================================================
// DAY MODE (LIGHT THEME) TOKENS — Fresh Emerald Green & Warm Appetite Amber
// ============================================================================
val DayPrimary = Color(0xFF15803D)              // Fresh Emerald Green (5.02:1 WCAG AA on #FFFFFF): primary actions, active tabs, trust badges
val DayOnPrimary = Color(0xFFFFFFFF)            // Pure White text on #15803D buttons (5.02:1 WCAG AA)
val DayPrimaryContainer = Color(0xFFDCFCE7)     // Soft emerald pill & active nav indicator
val DayOnPrimaryContainer = Color(0xFF14532D)   // Deep emerald ink: 9.3:1 on DayPrimaryContainer

val DaySecondary = Color(0xFFF59E0B)            // Warm Appetite Amber: bakery/hot food, discounts, ratings, banners
val DayOnSecondary = Color(0xFF0F172A)          // Deep Charcoal text on #F59E0B badges (8.72:1 AAA)
val DaySecondaryContainer = Color(0xFFFEF3C7)   // Soft warm amber container
val DayOnSecondaryContainer = Color(0xFF78350F) // Deep amber-brown text (8.1:1 AAA)

val DayTertiary = StatusWarningAmber            // #B45309: Preparing / Low Stock / high-contrast amber text (5.02:1)
val DayOnTertiary = Color(0xFFFFFFFF)           // Pure white (5.02:1 on #B45309)
val DayTertiaryContainer = StatusWarningBgDay   // #FEF3C7
val DayOnTertiaryContainer = StatusOnWarningBgDay // #78350F

val DayBackground = Color(0xFFF8FAFC)           // Clean Off-White main screen background
val DaySurface = Color(0xFFFFFFFF)              // Pure White cards, category tiles, bottom sheets
val DaySurfaceVariant = Color(0xFFF1F5F9)       // Subtle slate-100 search bar & subtle surfaces
val DaySurfaceContainerLowest = Color(0xFFFFFFFF)
val DaySurfaceContainerLow = Color(0xFFFFFFFF)  // Pure White bottom navigation bar
val DaySurfaceContainer = Color(0xFFF8FAFC)
val DaySurfaceContainerHigh = Color(0xFFF1F5F9)
val DaySurfaceContainerHighest = Color(0xFFE2E8F0)

val DayOnBackground = Color(0xFF0F172A)         // Deep Charcoal headings, prices, product titles (17.1:1 AAA)
val DayOnSurface = Color(0xFF0F172A)            // Deep Charcoal on Pure White (17.8:1 AAA)
val DayOnSurfaceVariant = Color(0xFF475569)     // Slate Gray descriptions, weights, delivery times (7.58:1 AAA)
val DayOutline = Color(0xFFE2E8F0)              // Subtle light-gray border for cards, tiles, inputs
val DayOutlineVariant = Color(0xFFE2E8F0)       // Subtle light-gray divider & inner border
val DayInverseSurface = Color(0xFF0F172A)
val DayInverseOnSurface = Color(0xFFF8FAFC)

val DayError = StatusErrorRed                   // #DC2626 Out of Stock / Errors (4.83:1 with #FFFFFF)
val DayOnError = Color(0xFFFFFFFF)
val DayErrorContainer = StatusErrorBgDay        // #FEE2E2
val DayOnErrorContainer = StatusOnErrorBgDay    // #7F1D1D

// ============================================================================
// NIGHT MODE (DARK THEME) TOKENS — Deep Slate + Fresh Emerald + Warm Amber
// ============================================================================
val NightPrimary = Color(0xFF22C55E)            // Luminous Fresh Emerald on dark slate (9.8:1 with NightOnPrimary)
val NightOnPrimary = Color(0xFF052E16)          // Deep forest ink on luminous emerald
val NightPrimaryContainer = Color(0xFF14532D)   // Deep emerald pill container
val NightOnPrimaryContainer = Color(0xFFDCFCE7) // Crisp mint-white text

val NightSecondary = Color(0xFFF59E0B)          // Warm Appetite Amber (8.72:1 with #0F172A)
val NightOnSecondary = Color(0xFF0F172A)        // Deep Charcoal ink on #F59E0B
val NightSecondaryContainer = Color(0xFF451A03) // Deep warm amber container
val NightOnSecondaryContainer = Color(0xFFFEF3C7)

val NightTertiary = Color(0xFFFBBF24)           // Accessible warm amber highlight on dark slate
val NightOnTertiary = Color(0xFF0F172A)
val NightTertiaryContainer = Color(0xFF451A03)
val NightOnTertiaryContainer = Color(0xFFFEF3C7)

val NightBackground = Color(0xFF0F172A)         // Deep Charcoal Slate canvas
val NightSurface = Color(0xFF1E293B)            // Elevated Slate card surface
val NightSurfaceVariant = Color(0xFF273449)     // Search bar & pill interior
val NightSurfaceContainerLowest = Color(0xFF0B1120)
val NightSurfaceContainerLow = Color(0xFF152033)// Bottom navigation bar
val NightSurfaceContainer = Color(0xFF1E293B)
val NightSurfaceContainerHigh = Color(0xFF273449)
val NightSurfaceContainerHighest = Color(0xFF334155)

val NightOnBackground = Color(0xFFF8FAFC)       // Crisp off-white text (17.1:1 AAA)
val NightOnSurface = Color(0xFFF8FAFC)          // Crisp off-white text (14.4:1 AAA)
val NightOnSurfaceVariant = Color(0xFFCBD5E1)   // Muted slate-300 text (10.5:1 AAA)
val NightOutline = Color(0xFF334155)            // Slate-700 card & chip borders
val NightOutlineVariant = Color(0xFF334155)     // Subtle divider border
val NightInverseSurface = Color(0xFFF8FAFC)
val NightInverseOnSurface = Color(0xFF0F172A)

val NightError = Color(0xFFF87171)              // Accessible coral-red on dark slate (6.8:1)
val NightOnError = Color(0xFF450A0A)
val NightErrorContainer = Color(0xFF450A0A)
val NightOnErrorContainer = Color(0xFFFEE2E2)

// ============================================================================
// LEGACY COMPATIBILITY ALIASES (Harmonized with Fresh Emerald & Warm Amber)
// ============================================================================
val ZomatoRed = DayPrimary                      // #16A34A Primary Brand Emerald
val ZomatoOnRed = DayOnPrimary                  // #FFFFFF
val ZomatoBlushContainer = DayPrimaryContainer  // #DCFCE7
val ZomatoOnBlushContainer = DayOnPrimaryContainer

val ZomatoEmerald = StatusSuccessGreen          // #15803D In Stock / Delivered / Accessible Emerald Text
val ZomatoOnEmerald = Color(0xFFFFFFFF)
val ZomatoEmeraldContainer = StatusSuccessBgDay
val ZomatoOnEmeraldContainer = StatusOnSuccessBgDay

val ZomatoAmber = DaySecondary                  // #F59E0B Warm Appetite Amber
val ZomatoOnAmber = DayOnSecondary              // #0F172A Deep Charcoal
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
