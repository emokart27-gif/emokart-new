package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.OutlinedButton as M3OutlinedButton
import androidx.compose.material3.Switch as M3Switch

/**
 * Centralized accessible button & switch color presets for the Material 3 Dark Red color system.
 */
object AahareeControlDefaults {

    /**
     * Compact yet spacious Material 3 button padding so button labels never wrap mid-word
     * on compact phone screens while preserving 48dp minimum touch targets.
     */
    val DefaultButtonPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp)

    /**
     * High-contrast FilterChip colors that stay clearly visible even inside secondaryContainer cards
     * in both Day and Night modes.
     */
    @Composable
    fun filterChipColors(): SelectableChipColors {
        return FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
            labelColor = MaterialTheme.colorScheme.onSurface
        )
    }

    /**
     * Visible border for both selected and unselected FilterChips in Day and Night modes.
     */
    @Composable
    fun filterChipBorder(selected: Boolean, enabled: Boolean = true): BorderStroke {
        return if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f))
        }
    }

    /**
     * Accent / Promo / Pending status action buttons (#B45309 background, #FFFFFF text).
     */
    @Composable
    fun accentButtonColors(): ButtonColors {
        val ext = LocalEmoKartExtendedColors.current
        return ButtonDefaults.buttonColors(
            containerColor = AccentPromoAmber,
            contentColor = OnAccentPromoAmber,
            disabledContainerColor = ext.disabledButtonContainer,
            disabledContentColor = ext.disabledButtonContent
        )
    }

    /**
     * Destructive outlined button colors (#B91C1C border & text on transparent background).
     */
    @Composable
    fun destructiveOutlinedButtonColors(): ButtonColors {
        val ext = LocalEmoKartExtendedColors.current
        return ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.error,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = ext.disabledButtonContent
        )
    }

    /**
     * Destructive text button colors (#B91C1C text).
     */
    @Composable
    fun destructiveTextButtonColors(): ButtonColors {
        val ext = LocalEmoKartExtendedColors.current
        return ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.error,
            disabledContentColor = ext.disabledButtonContent
        )
    }

    /**
     * Accessible Toggle Switch colors:
     * - Checked (ON): Emerald Green #15803D track, White #FFFFFF thumb
     * - Unchecked (OFF): #E4E4E7 track, #71717A 2dp border, #52525B thumb
     * - Disabled: 38% opacity
     */
    @Composable
    fun switchColors(): SwitchColors {
        val ext = LocalEmoKartExtendedColors.current
        return SwitchDefaults.colors(
            checkedThumbColor = ext.switchCheckedThumb,
            checkedTrackColor = ext.switchCheckedTrack,
            checkedBorderColor = Color.Transparent,
            checkedIconColor = ext.switchCheckedTrack,
            uncheckedThumbColor = ext.switchUncheckedThumb,
            uncheckedTrackColor = ext.switchUncheckedTrack,
            uncheckedBorderColor = ext.switchUncheckedBorder,
            uncheckedIconColor = ext.switchUncheckedTrack,
            disabledCheckedThumbColor = ext.switchCheckedThumb.copy(alpha = 0.38f),
            disabledCheckedTrackColor = ext.switchCheckedTrack.copy(alpha = 0.38f),
            disabledCheckedBorderColor = Color.Transparent,
            disabledCheckedIconColor = ext.switchCheckedTrack.copy(alpha = 0.38f),
            disabledUncheckedThumbColor = ext.switchUncheckedThumb.copy(alpha = 0.38f),
            disabledUncheckedTrackColor = ext.switchUncheckedTrack.copy(alpha = 0.38f),
            disabledUncheckedBorderColor = ext.switchUncheckedBorder.copy(alpha = 0.38f),
            disabledUncheckedIconColor = ext.switchUncheckedTrack.copy(alpha = 0.38f)
        )
    }
}

/**
 * Drop-in theme-consistent Primary CTA Button:
 * - Resting: #991B1B background, #FFFFFF text/icon
 * - Pressed: #7F1D1D background
 * - Disabled: #E4E4E7 background, #71717A text/icon
 * - Guaranteed >= 48dp touch target
 */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = AahareeControlDefaults.DefaultButtonPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val ext = LocalEmoKartExtendedColors.current
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by resolvedInteractionSource.collectIsPressedAsState()

    val resolvedColors = if (colors == null) {
        ButtonDefaults.buttonColors(
            containerColor = if (isPressed && enabled) ext.primaryPressed else MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = ext.disabledButtonContainer,
            disabledContentColor = ext.disabledButtonContent
        )
    } else {
        val pressedContainer = if (isPressed && enabled && colors.containerColor == MaterialTheme.colorScheme.primary) {
            ext.primaryPressed
        } else {
            colors.containerColor
        }
        ButtonDefaults.buttonColors(
            containerColor = pressedContainer,
            contentColor = colors.contentColor,
            disabledContainerColor = ext.disabledButtonContainer,
            disabledContentColor = ext.disabledButtonContent
        )
    }

    M3Button(
        onClick = onClick,
        modifier = Modifier.minimumInteractiveComponentSize().then(modifier),
        enabled = enabled,
        shape = shape,
        colors = resolvedColors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = resolvedInteractionSource,
        content = content
    )
}

/**
 * Drop-in theme-consistent Secondary / Outlined Button:
 * - Transparent background, 1dp border #991B1B (or #B91C1C when styled as destructive), matching text/icon
 * - Disabled: 1dp #E4E4E7 border, #71717A text/icon
 * - Guaranteed >= 48dp touch target
 */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = AahareeControlDefaults.DefaultButtonPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val ext = LocalEmoKartExtendedColors.current
    val baseContentColor = colors?.contentColor ?: MaterialTheme.colorScheme.primary
    val resolvedColors = ButtonDefaults.outlinedButtonColors(
        containerColor = colors?.containerColor ?: Color.Transparent,
        contentColor = baseContentColor,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = ext.disabledButtonContent
    )
    val resolvedBorder = border ?: if (!enabled) {
        BorderStroke(1.dp, ext.disabledButtonContainer)
    } else if (baseContentColor == MaterialTheme.colorScheme.error) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.error)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    }

    M3OutlinedButton(
        onClick = onClick,
        modifier = Modifier.minimumInteractiveComponentSize().then(modifier),
        enabled = enabled,
        shape = shape,
        colors = resolvedColors,
        elevation = elevation,
        border = resolvedBorder,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * Drop-in theme-consistent Accessible Toggle Switch:
 * - Checked (ON): #15803D Emerald Green track, #FFFFFF thumb
 * - Unchecked (OFF): #E4E4E7 track, #71717A 2dp border, #52525B thumb
 * - Disabled: 38% opacity with no tap response
 * - Guaranteed >= 48dp touch target
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors? = null,
    interactionSource: MutableInteractionSource? = null
) {
    M3Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.minimumInteractiveComponentSize().then(modifier),
        thumbContent = thumbContent,
        enabled = enabled,
        colors = colors ?: AahareeControlDefaults.switchColors(),
        interactionSource = interactionSource
    )
}
