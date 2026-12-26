package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Vendor
import com.example.model.VendorScheduleUtils
import com.example.ui.theme.AahareeControlDefaults
import com.example.ui.theme.ZomatoEmerald

/**
 * Interactive Vendor Automatic Store Opening/Closing Schedule, Weekly Open/Closed Days,
 * and Order Preparation Time configuration section.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun VendorScheduleAndPrepSection(
    autoScheduleEnabled: Boolean,
    onAutoScheduleEnabledChange: (Boolean) -> Unit,
    openingTimeMinutes: Int,
    onOpeningTimeChange: (Int) -> Unit,
    closingTimeMinutes: Int,
    onClosingTimeChange: (Int) -> Unit,
    openDaysOfWeek: List<String>,
    onOpenDaysChange: (List<String>) -> Unit,
    prepTimeMinutes: Int,
    onPrepTimeMinutesChange: (Int) -> Unit,
    nowMillis: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier
) {
    var pickingOpeningTime by remember { mutableStateOf(false) }
    var pickingClosingTime by remember { mutableStateOf(false) }
    var prepInputText by remember(prepTimeMinutes) { mutableStateOf(prepTimeMinutes.toString()) }

    val normalizedDays = remember(openDaysOfWeek) {
        VendorScheduleUtils.normalizeOpenDays(openDaysOfWeek, allowEmpty = true)
    }
    val openDaySet = remember(normalizedDays) { normalizedDays.toSet() }
    val currentlyOpenBySchedule = remember(openingTimeMinutes, closingTimeMinutes, normalizedDays, nowMillis) {
        VendorScheduleUtils.isWithinSchedule(openingTimeMinutes, closingTimeMinutes, normalizedDays, nowMillis)
    }
    val transitionLabel = remember(openingTimeMinutes, closingTimeMinutes, normalizedDays, nowMillis) {
        VendorScheduleUtils.nextTransitionLabel(openingTimeMinutes, closingTimeMinutes, normalizedDays, nowMillis)
    }
    val closedSummary = remember(normalizedDays) {
        VendorScheduleUtils.closedDaysSummary(normalizedDays)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Automatic Store Opening & Closing Schedule Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (autoScheduleEnabled) ZomatoEmerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (autoScheduleEnabled) ZomatoEmerald else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.vendor_auto_schedule_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.vendor_auto_schedule_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = autoScheduleEnabled,
                        onCheckedChange = onAutoScheduleEnabledChange,
                        modifier = Modifier.testTag("vendor_auto_schedule_switch")
                    )
                }

                // Live Preview Status Banner
                Surface(
                    color = when {
                        !autoScheduleEnabled -> MaterialTheme.colorScheme.surface
                        currentlyOpenBySchedule -> ZomatoEmerald.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            !autoScheduleEnabled -> "Manual mode: Store opens/closes only when you toggle the Store Open switch."
                            currentlyOpenBySchedule -> "Auto-Schedule Active • $transitionLabel ($closedSummary)"
                            else -> "Auto-Closed Now • $transitionLabel ($closedSummary)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            !autoScheduleEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                            currentlyOpenBySchedule -> ZomatoEmerald
                            else -> MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                // Opening & Closing Time Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingOpeningTime = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .testTag("vendor_opening_time_picker")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text(
                                    text = stringResource(R.string.vendor_opening_time_label),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                text = VendorScheduleUtils.formatTime12Hour(openingTimeMinutes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { pickingClosingTime = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .testTag("vendor_closing_time_picker")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text(
                                    text = stringResource(R.string.vendor_closing_time_label),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                text = VendorScheduleUtils.formatTime12Hour(closingTimeMinutes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                if (closingTimeMinutes < openingTimeMinutes) {
                    Text(
                        text = "Overnight hours: Opens ${VendorScheduleUtils.formatTime12Hour(openingTimeMinutes)} and stays open past midnight until ${VendorScheduleUtils.formatTime12Hour(closingTimeMinutes)}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (openingTimeMinutes == closingTimeMinutes) {
                    Text(
                        text = "24-Hour operation enabled on all selected Open days.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZomatoEmerald
                    )
                }

                // Quick Hours Presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val hourPresets = listOf(
                        Triple("9 AM – 11 PM", 9 * 60, 23 * 60),
                        Triple("7 AM – 10 PM", 7 * 60, 22 * 60),
                        Triple("5 PM – 2 AM", 17 * 60, 2 * 60),
                        Triple("24 Hours", 0, 0)
                    )
                    hourPresets.forEach { (label, openMin, closeMin) ->
                        val selected = openingTimeMinutes == openMin && closingTimeMinutes == closeMin
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onOpeningTimeChange(openMin)
                                onClosingTimeChange(closeMin)
                            },
                            colors = AahareeControlDefaults.filterChipColors(),
                            border = AahareeControlDefaults.filterChipBorder(selected = selected),
                            label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                HorizontalDivider()

                // Weekly Opening & Closing Days
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.vendor_weekly_days_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = closedSummary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.vendor_weekly_days_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VendorScheduleUtils.ALL_DAYS.forEach { dayCode ->
                        val isOpenDay = dayCode in openDaySet
                        FilterChip(
                            selected = isOpenDay,
                            onClick = {
                                val next = if (isOpenDay) {
                                    normalizedDays - dayCode
                                } else {
                                    VendorScheduleUtils.normalizeOpenDays(normalizedDays + dayCode, allowEmpty = true)
                                }
                                onOpenDaysChange(next)
                            },
                            colors = AahareeControlDefaults.filterChipColors(),
                            border = AahareeControlDefaults.filterChipBorder(selected = isOpenDay),
                            leadingIcon = if (isOpenDay) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            } else null,
                            label = {
                                Text(
                                    text = "${VendorScheduleUtils.dayShortLabel(dayCode)} ${if (isOpenDay) "Open" else "Off"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isOpenDay) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vendor_day_chip_$dayCode")
                        )
                    }
                }

                // Quick weekly presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = { onOpenDaysChange(VendorScheduleUtils.ALL_DAYS) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("vendor_days_all")
                    ) { Text("All 7 Days") }
                    TextButton(
                        onClick = { onOpenDaysChange(listOf("MON", "TUE", "WED", "THU", "FRI", "SAT")) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("vendor_days_sun_off")
                    ) { Text("Sun Off") }
                    TextButton(
                        onClick = { onOpenDaysChange(listOf("MON", "TUE", "WED", "THU", "FRI")) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("vendor_days_weekdays")
                    ) { Text("Mon–Fri Only") }
                }
            }
        }

        // 2. Order Preparation Time Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = ZomatoEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.vendor_prep_time_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.vendor_prep_time_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = ZomatoEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${prepTimeMinutes}m",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = ZomatoEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Stepper + Numeric Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val next = VendorScheduleUtils.clampPrepMinutes(prepTimeMinutes - 5)
                            prepInputText = next.toString()
                            onPrepTimeMinutesChange(next)
                        },
                        enabled = prepTimeMinutes > VendorScheduleUtils.MIN_PREP_MINUTES,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vendor_prep_minus")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease preparation time by 5 minutes", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("5m", maxLines = 1, softWrap = false)
                    }

                    OutlinedTextField(
                        value = prepInputText,
                        onValueChange = { raw ->
                            val digits = raw.filter(Char::isDigit).take(3)
                            prepInputText = digits
                            digits.toIntOrNull()?.let { parsed ->
                                if (parsed in VendorScheduleUtils.MIN_PREP_MINUTES..VendorScheduleUtils.MAX_PREP_MINUTES) {
                                    onPrepTimeMinutesChange(parsed)
                                }
                            }
                        },
                        label = { Text("Minutes (5–180)", maxLines = 1) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vendor_profile_prep_time")
                    )

                    OutlinedButton(
                        onClick = {
                            val next = VendorScheduleUtils.clampPrepMinutes(prepTimeMinutes + 5)
                            prepInputText = next.toString()
                            onPrepTimeMinutesChange(next)
                        },
                        enabled = prepTimeMinutes < VendorScheduleUtils.MAX_PREP_MINUTES,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vendor_prep_plus")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase preparation time by 5 minutes", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("5m", maxLines = 1, softWrap = false)
                    }
                }

                // Quick Preset Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VendorScheduleUtils.PREP_TIME_PRESETS.forEach { preset ->
                        val isSelected = prepTimeMinutes == preset
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                prepInputText = preset.toString()
                                onPrepTimeMinutesChange(preset)
                            },
                            colors = AahareeControlDefaults.filterChipColors(),
                            border = AahareeControlDefaults.filterChipBorder(selected = isSelected),
                            label = {
                                Text(
                                    "${preset}m",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vendor_prep_preset_$preset")
                        )
                    }
                }

                Text(
                    text = "Customers see an estimated ${prepTimeMinutes}–${prepTimeMinutes + 10} mins prep window on your storefront.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (pickingOpeningTime) {
        VendorTimePickerDialog(
            title = stringResource(R.string.vendor_opening_time_label),
            initialMinutes = openingTimeMinutes,
            onDismiss = { pickingOpeningTime = false },
            onConfirm = { picked ->
                onOpeningTimeChange(picked)
                pickingOpeningTime = false
            }
        )
    }

    if (pickingClosingTime) {
        VendorTimePickerDialog(
            title = stringResource(R.string.vendor_closing_time_label),
            initialMinutes = closingTimeMinutes,
            onDismiss = { pickingClosingTime = false },
            onConfirm = { picked ->
                onClosingTimeChange(picked)
                pickingClosingTime = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val safe = VendorScheduleUtils.clampTimeMinutes(initialMinutes)
    val pickerState = rememberTimePickerState(
        initialHour = safe / 60,
        initialMinute = safe % 60,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = pickerState)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pickerState.hour * 60 + pickerState.minute) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("vendor_time_picker_confirm")
            ) { Text("Set Time") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}

/**
 * Full-featured modal dialog allowing the Vendor to edit Automatic Store Schedule,
 * Weekly Open/Close Days, and Order Preparation Time directly from the Dashboard.
 */
@Composable
fun VendorScheduleAndPrepDialog(
    vendor: Vendor,
    nowMillis: Long = System.currentTimeMillis(),
    onDismiss: () -> Unit,
    onSave: (
        autoScheduleEnabled: Boolean,
        openingTimeMinutes: Int,
        closingTimeMinutes: Int,
        openDaysOfWeek: List<String>,
        defaultPrepTimeMinutes: Int
    ) -> Unit
) {
    var autoEnabled by remember(vendor.id) { mutableStateOf(vendor.autoScheduleEnabled) }
    var openMin by remember(vendor.id) { mutableIntStateOf(vendor.openingTimeMinutes) }
    var closeMin by remember(vendor.id) { mutableIntStateOf(vendor.closingTimeMinutes) }
    var openDays by remember(vendor.id) { mutableStateOf(vendor.effectiveOpenDays()) }
    var prepMin by remember(vendor.id) { mutableIntStateOf(vendor.defaultPrepTimeMinutes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Store Schedule & Prep Time", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VendorScheduleAndPrepSection(
                    autoScheduleEnabled = autoEnabled,
                    onAutoScheduleEnabledChange = { autoEnabled = it },
                    openingTimeMinutes = openMin,
                    onOpeningTimeChange = { openMin = it },
                    closingTimeMinutes = closeMin,
                    onClosingTimeChange = { closeMin = it },
                    openDaysOfWeek = openDays,
                    onOpenDaysChange = { openDays = it },
                    prepTimeMinutes = prepMin,
                    onPrepTimeMinutesChange = { prepMin = it },
                    nowMillis = nowMillis
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(autoEnabled, openMin, closeMin, openDays, prepMin)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("vendor_schedule_dialog_save")
            ) {
                Text(stringResource(R.string.vendor_schedule_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Close") }
        }
    )
}

/**
 * Compact dialog for adjusting preparation time on a specific active order.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderPrepTimePickerDialog(
    orderId: String,
    initialPrepMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedPrep by remember(orderId) {
        mutableIntStateOf(VendorScheduleUtils.clampPrepMinutes(initialPrepMinutes))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Order Prep Time (#${orderId.takeLast(6)})", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose how many minutes your kitchen needs to prepare this order. The customer will be notified automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { selectedPrep = VendorScheduleUtils.clampPrepMinutes(selectedPrep - 5) },
                        enabled = selectedPrep > VendorScheduleUtils.MIN_PREP_MINUTES,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("order_prep_dialog_minus")
                    ) { Text("-5m", maxLines = 1, softWrap = false) }
                    Text(
                        text = "$selectedPrep mins",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = ZomatoEmerald,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
                    )
                    OutlinedButton(
                        onClick = { selectedPrep = VendorScheduleUtils.clampPrepMinutes(selectedPrep + 5) },
                        enabled = selectedPrep < VendorScheduleUtils.MAX_PREP_MINUTES,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("order_prep_dialog_plus")
                    ) { Text("+5m", maxLines = 1, softWrap = false) }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VendorScheduleUtils.PREP_TIME_PRESETS.forEach { preset ->
                        val isSelected = selectedPrep == preset
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedPrep = preset },
                            colors = AahareeControlDefaults.filterChipColors(),
                            border = AahareeControlDefaults.filterChipBorder(selected = isSelected),
                            label = { Text("${preset}m", maxLines = 1, softWrap = false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selectedPrep)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("order_prep_dialog_confirm")
            ) { Text(stringResource(R.string.vendor_prep_time_save)) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}
