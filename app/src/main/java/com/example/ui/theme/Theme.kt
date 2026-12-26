package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Semantic extended color tokens for the accessible Material 3 Dark Red (#991B1B)
 * food delivery color system across Customer, Vendor, Rider, and Admin portals.
 */
@Immutable
data class EmoKartExtendedColors(
    val isDark: Boolean,
    val primaryPressed: Color,
    val disabledButtonContainer: Color,
    val disabledButtonContent: Color,
    val switchCheckedTrack: Color,
    val switchCheckedThumb: Color,
    val switchUncheckedTrack: Color,
    val switchUncheckedBorder: Color,
    val switchUncheckedThumb: Color,
    val vegGreen: Color,
    val onVegGreen: Color,
    val vegToggleBg: Color,
    val vegToggleBorder: Color,
    val vegSwitchTrack: Color,
    val nonVegRed: Color,
    val nonVegToggleBg: Color,
    val nonVegToggleBorder: Color,
    val nonVegSwitchTrack: Color,
    val sosRed: Color,
    val starGold: Color,
    val ratingBadgeBg: Color,
    val onRatingBadge: Color,
    val amberAccent: Color,
    val onAmberAccent: Color,
    val amberText: Color,
    val statusSuccess: Color,
    val statusSuccessBg: Color,
    val onStatusSuccessBg: Color,
    val statusWarning: Color,
    val statusWarningBg: Color,
    val onStatusWarningBg: Color,
    val statusError: Color,
    val statusErrorBg: Color,
    val onStatusErrorBg: Color,
    val priceHighlight: Color,
    val legalLink: Color,
    val cardGlowBorder: Color,
    val chipBorder: Color,
    val categoryTileBgStart: Color,
    val categoryTileBgEnd: Color,
    val categorySelectedStart: Color,
    val categorySelectedEnd: Color,
    val addButtonStart: Color,
    val addButtonEnd: Color,
    val onAddButton: Color,
    val bannerScrimStart: Color,
    val bannerScrimEnd: Color,
    val bannerBorder: Color,
    val mapCanvasBg: Color,
    val mapGridLine: Color,
    val subtleCardBorder: Color
)

val DayExtendedColors = EmoKartExtendedColors(
    isDark = false,
    primaryPressed = BrandPrimaryPressed,       // #7F1D1D
    disabledButtonContainer = ButtonDisabledContainerDay, // #E4E4E7
    disabledButtonContent = ButtonDisabledContentDay,     // #71717A
    switchCheckedTrack = SwitchCheckedTrackGreen,         // #15803D
    switchCheckedThumb = SwitchCheckedThumbWhite,         // #FFFFFF
    switchUncheckedTrack = SwitchUncheckedTrackDay,       // #E4E4E7
    switchUncheckedBorder = SwitchUncheckedBorderDay,     // #71717A (2dp outline)
    switchUncheckedThumb = SwitchUncheckedThumbDay,       // #52525B
    vegGreen = StatusSuccessGreen,              // #15803D (5.02:1 on #FFFFFF)
    onVegGreen = Color(0xFFFFFFFF),
    vegToggleBg = StatusSuccessBgDay,           // #DCFCE7
    vegToggleBorder = StatusSuccessGreen,       // #15803D
    vegSwitchTrack = SwitchCheckedTrackGreen,   // #15803D
    nonVegRed = StatusErrorRed,                 // #B91C1C (6.47:1 on #FFFFFF)
    nonVegToggleBg = StatusErrorBgDay,          // #FEE2E2
    nonVegToggleBorder = StatusErrorRed,        // #B91C1C
    nonVegSwitchTrack = StatusErrorRed,         // #B91C1C
    sosRed = StatusErrorRed,                    // #B91C1C
    starGold = AccentPromoAmber,                // #B45309
    ratingBadgeBg = AccentPromoAmber,           // #B45309 badge
    onRatingBadge = OnAccentPromoAmber,         // #FFFFFF (5.02:1 WCAG AA)
    amberAccent = AccentPromoAmber,             // #B45309
    onAmberAccent = OnAccentPromoAmber,         // #FFFFFF
    amberText = StatusWarningAmber,             // #B45309 (5.02:1 on #FFFFFF)
    statusSuccess = StatusSuccessGreen,         // #15803D Open / In Stock / Delivered
    statusSuccessBg = StatusSuccessBgDay,       // #DCFCE7
    onStatusSuccessBg = StatusOnSuccessBgDay,   // #14532D
    statusWarning = StatusWarningAmber,         // #B45309 Preparing / Pending / Promo
    statusWarningBg = StatusWarningBgDay,       // #FEF3C7
    onStatusWarningBg = StatusOnWarningBgDay,   // #78350F
    statusError = StatusErrorRed,               // #B91C1C Cancelled / Out of Stock / Error
    statusErrorBg = StatusErrorBgDay,           // #FEE2E2
    onStatusErrorBg = StatusOnErrorBgDay,       // #450A0A
    priceHighlight = DayOnSurface,              // #18181B primary text for prices & headings
    legalLink = DayPrimary,                     // #991B1B (8.08:1 AAA link)
    cardGlowBorder = DayOutline,                // #E4E4E7 subtle border
    chipBorder = DayOutline,                    // #E4E4E7 subtle border
    categoryTileBgStart = Color(0xFFFFFFFF),
    categoryTileBgEnd = Color(0xFFFAFAFA),
    categorySelectedStart = DayPrimary,         // #991B1B
    categorySelectedEnd = BrandPrimaryPressed,  // #7F1D1D
    addButtonStart = DayPrimary,                // #991B1B primary CTA
    addButtonEnd = DayPrimary,                  // #991B1B solid dark red
    onAddButton = DayOnPrimary,                 // #FFFFFF
    bannerScrimStart = Color(0xD918181B),       // Deep zinc scrim for crisp white banner copy
    bannerScrimEnd = Color(0x52991B1B),         // Warm Dark Red highlight glow
    bannerBorder = DayOutline,                  // #E4E4E7
    mapCanvasBg = Color(0xFFF4F4F5),
    mapGridLine = Color(0xFFE4E4E7),
    subtleCardBorder = DayOutline               // #E4E4E7
)

val NightExtendedColors = EmoKartExtendedColors(
    isDark = true,
    primaryPressed = NightPrimaryPressed,
    disabledButtonContainer = ButtonDisabledContainerNight,
    disabledButtonContent = ButtonDisabledContentNight,
    switchCheckedTrack = SwitchCheckedTrackGreen, // #15803D Emerald Green
    switchCheckedThumb = SwitchCheckedThumbWhite, // #FFFFFF
    switchUncheckedTrack = SwitchUncheckedTrackNight,
    switchUncheckedBorder = SwitchUncheckedBorderNight,
    switchUncheckedThumb = SwitchUncheckedThumbNight,
    vegGreen = Color(0xFF4ADE80),
    onVegGreen = Color(0xFF052E16),
    vegToggleBg = Color(0xFF052E16),
    vegToggleBorder = Color(0xFF22C55E),
    vegSwitchTrack = SwitchCheckedTrackGreen,
    nonVegRed = Color(0xFFFCA5A5),
    nonVegToggleBg = Color(0xFF450A0A),
    nonVegToggleBorder = Color(0xFFEF4444),
    nonVegSwitchTrack = Color(0xFFEF4444),
    sosRed = Color(0xFFB91C1C),
    starGold = Color(0xFFFBBF24),
    ratingBadgeBg = AccentPromoAmber,
    onRatingBadge = OnAccentPromoAmber,
    amberAccent = AccentPromoAmber,
    onAmberAccent = OnAccentPromoAmber,
    amberText = Color(0xFFFBBF24),
    statusSuccess = Color(0xFF4ADE80),
    statusSuccessBg = Color(0xFF052E16),
    onStatusSuccessBg = Color(0xFFDCFCE7),
    statusWarning = Color(0xFFFBBF24),
    statusWarningBg = Color(0xFF451A03),
    onStatusWarningBg = Color(0xFFFEF3C7),
    statusError = Color(0xFFFCA5A5),
    statusErrorBg = Color(0xFF450A0A),
    onStatusErrorBg = Color(0xFFFEE2E2),
    priceHighlight = NightOnSurface,
    legalLink = NightPrimary,
    cardGlowBorder = NightOutline,
    chipBorder = NightOutline,
    categoryTileBgStart = Color(0xFF27272A),
    categoryTileBgEnd = Color(0xFF18181B),
    categorySelectedStart = BrandPrimaryRed,
    categorySelectedEnd = BrandPrimaryPressed,
    addButtonStart = BrandPrimaryRed,
    addButtonEnd = BrandPrimaryRed,
    onAddButton = Color(0xFFFFFFFF),
    bannerScrimStart = Color(0xE018181B),
    bannerScrimEnd = Color(0x59991B1B),
    bannerBorder = NightOutline,
    mapCanvasBg = Color(0xFF18181B),
    mapGridLine = Color(0xFF27272A),
    subtleCardBorder = NightOutlineVariant
)

val LocalEmoKartExtendedColors = staticCompositionLocalOf { DayExtendedColors }

val EmoKartDayColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = DayOnPrimary,
    primaryContainer = DayPrimaryContainer,
    onPrimaryContainer = DayOnPrimaryContainer,
    secondary = DaySecondary,
    onSecondary = DayOnSecondary,
    secondaryContainer = DaySecondaryContainer,
    onSecondaryContainer = DayOnSecondaryContainer,
    tertiary = DayTertiary,
    onTertiary = DayOnTertiary,
    tertiaryContainer = DayTertiaryContainer,
    onTertiaryContainer = DayOnTertiaryContainer,
    background = DayBackground,
    onBackground = DayOnBackground,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = DaySurfaceVariant,
    onSurfaceVariant = DayOnSurfaceVariant,
    surfaceContainerLowest = DaySurfaceContainerLowest,
    surfaceContainerLow = DaySurfaceContainerLow,
    surfaceContainer = DaySurfaceContainer,
    surfaceContainerHigh = DaySurfaceContainerHigh,
    surfaceContainerHighest = DaySurfaceContainerHighest,
    outline = DayOutline,
    outlineVariant = DayOutlineVariant,
    inverseSurface = DayInverseSurface,
    inverseOnSurface = DayInverseOnSurface,
    inversePrimary = NightPrimary,
    error = DayError,
    onError = DayOnError,
    errorContainer = DayErrorContainer,
    onErrorContainer = DayOnErrorContainer
)

val EmoKartNightColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightOnPrimaryContainer,
    secondary = NightSecondary,
    onSecondary = NightOnSecondary,
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = NightOnSecondaryContainer,
    tertiary = NightTertiary,
    onTertiary = NightOnTertiary,
    tertiaryContainer = NightTertiaryContainer,
    onTertiaryContainer = NightOnTertiaryContainer,
    background = NightBackground,
    onBackground = NightOnBackground,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    surfaceContainerLowest = NightSurfaceContainerLowest,
    surfaceContainerLow = NightSurfaceContainerLow,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceContainerHigh,
    surfaceContainerHighest = NightSurfaceContainerHighest,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    inverseSurface = NightInverseSurface,
    inverseOnSurface = NightInverseOnSurface,
    inversePrimary = DayPrimary,
    error = NightError,
    onError = NightOnError,
    errorContainer = NightErrorContainer,
    onErrorContainer = NightOnErrorContainer
)

/**
 * Consistent corner radii per design guidelines:
 * - 8.dp for buttons & compact badges (small)
 * - 12.dp for cards, category tiles & containers (medium / large)
 * - 16.dp for modal bottom sheets & dialogs (extraLarge)
 */
private val EmoKartShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun resolveUseDarkTheme(themeMode: AppThemeMode): Boolean {
    return when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DAY -> false
        AppThemeMode.NIGHT -> true
    }
}

@Composable
fun EmoKartTheme(
    themeMode: AppThemeMode = AppThemeMode.DAY,
    darkTheme: Boolean = resolveUseDarkTheme(themeMode),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EmoKartNightColorScheme else EmoKartDayColorScheme
    val extendedColors = if (darkTheme) NightExtendedColors else DayExtendedColors

    CompositionLocalProvider(LocalEmoKartExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EmoKartTypography,
            shapes = EmoKartShapes,
            content = content
        )
    }
}
