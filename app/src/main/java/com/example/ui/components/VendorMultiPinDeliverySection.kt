package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.location.LocationTracker
import com.example.model.VendorDeliveryPinUtils
import com.example.ui.theme.LocalEmoKartExtendedColors

/**
 * Interactive multi-PIN delivery location manager for Vendors (and Admin vendor editor).
 * Supports adding single or comma/space-separated 6-digit Indian PIN codes, optional foreground GPS
 * PIN capture, live area name preview per PIN, and removing any non-primary delivery PIN.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendorMultiPinDeliverySection(
    primaryPin: String,
    deliveryPins: List<String>,
    onDeliveryPinsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    onRequestAddCurrentGpsPin: (() -> Unit)? = null,
    testTagPrefix: String = "vendor_multi_pin"
) {
    val context = LocalContext.current
    val tracker = remember(context) { LocationTracker(context) }
    val ext = LocalEmoKartExtendedColors.current

    val cleanPrimary = primaryPin.trim()
    val effectivePins = remember(cleanPrimary, deliveryPins) {
        VendorDeliveryPinUtils.mergeDeliveryPins(cleanPrimary, deliveryPins)
    }
    val extraPinCount = remember(cleanPrimary, effectivePins) {
        effectivePins.count { it != cleanPrimary }
    }

    var pinDraft by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    val pinAreaLabels = remember { mutableStateMapOf<String, String>() }

    // Resolve human-readable city/area names for displayed PIN codes
    LaunchedEffect(effectivePins) {
        effectivePins.forEach { pin ->
            if (pin !in pinAreaLabels && VendorDeliveryPinUtils.isValidPin(pin)) {
                tracker.lookupLocationFromPin(pin).onSuccess { loc ->
                    val shortArea = loc.locality
                        .trim()
                        .takeIf { it.isNotBlank() && !it.equals("PIN $pin", ignoreCase = true) }
                        ?.take(22)
                    if (!shortArea.isNullOrBlank()) {
                        pinAreaLabels[pin] = shortArea
                    }
                }
            }
        }
    }

    fun submitDraftPins() {
        val raw = pinDraft.trim()
        if (raw.isEmpty()) {
            feedbackMessage = "Enter a 6-digit PIN code to add a delivery location."
            feedbackIsError = true
            return
        }
        val parsed = VendorDeliveryPinUtils.extractValidPins(raw)
        if (parsed.isEmpty()) {
            feedbackMessage = "Enter valid 6-digit Indian PIN code(s), e.g. 751001 or 751002, 751003."
            feedbackIsError = true
            return
        }
        val existingSet = effectivePins.toSet()
        val newlyAdded = parsed.filter { it !in existingSet }
        if (newlyAdded.isEmpty()) {
            feedbackMessage = if (parsed.size == 1) {
                "PIN ${parsed.first()} is already in your delivery locations."
            } else {
                "All entered PIN codes are already in your delivery locations."
            }
            feedbackIsError = false
            pinDraft = ""
            return
        }
        val merged = VendorDeliveryPinUtils.mergeDeliveryPins(cleanPrimary, effectivePins + newlyAdded)
        val actualAddedCount = merged.size - effectivePins.size
        onDeliveryPinsChange(merged)
        pinDraft = ""
        if (actualAddedCount <= 0) {
            feedbackMessage = "Maximum ${VendorDeliveryPinUtils.MAX_DELIVERY_PINS} delivery PIN codes reached."
            feedbackIsError = true
        } else {
            feedbackMessage = if (actualAddedCount == 1) {
                "Added delivery PIN ${newlyAdded.first()} (${merged.size} locations active)."
            } else {
                "Added $actualAddedCount delivery PINs (${merged.size} locations active)."
            }
            feedbackIsError = false
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.AddLocationAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.vendor_multi_pin_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.statusSuccessBg,
                    border = BorderStroke(1.dp, ext.statusSuccess.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = ext.statusSuccess,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${effectivePins.size} ${if (effectivePins.size == 1) "PIN" else "PINs"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ext.statusSuccess,
                            modifier = Modifier.testTag("${testTagPrefix}_count")
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.vendor_multi_pin_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Add PIN input + primary button (supports single 6-digit PIN or comma-separated bulk entry)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = pinDraft,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == ',' || it == ' ' || it == ';' }
                        pinDraft = filtered.take(160)
                        if (feedbackMessage != null) feedbackMessage = null
                    },
                    label = { Text(stringResource(R.string.vendor_multi_pin_input_label)) },
                    placeholder = { Text("e.g. 751002 or 751002, 751003") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitDraftPins() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_input")
                )
                Button(
                    onClick = { submitDraftPins() },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.vendor_multi_pin_add_button))
                }
            }

            // Quick Actions: Add Current GPS PIN / Clear Extra PINs
            if (onRequestAddCurrentGpsPin != null || extraPinCount > 0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onRequestAddCurrentGpsPin != null) {
                        OutlinedButton(
                            onClick = onRequestAddCurrentGpsPin,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("${testTagPrefix}_add_gps_button")
                        ) {
                            Icon(
                                Icons.Rounded.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.vendor_multi_pin_add_gps))
                        }
                    }
                    if (extraPinCount > 0) {
                        OutlinedButton(
                            onClick = {
                                val primaryOnly = VendorDeliveryPinUtils.mergeDeliveryPins(cleanPrimary, emptyList())
                                onDeliveryPinsChange(primaryOnly)
                                feedbackMessage = "Cleared extra delivery PINs. Primary store PIN remains active."
                                feedbackIsError = false
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("${testTagPrefix}_clear_extra_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.vendor_multi_pin_clear_extra))
                        }
                    }
                }
            }

            // Feedback banner (paired icon + text for accessibility)
            feedbackMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (feedbackIsError) MaterialTheme.colorScheme.errorContainer else ext.statusSuccessBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (feedbackIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (feedbackIsError) MaterialTheme.colorScheme.onErrorContainer else ext.statusSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (feedbackIsError) MaterialTheme.colorScheme.onErrorContainer else ext.statusSuccess
                        )
                    }
                }
            }

            // Active delivery PIN chips
            if (effectivePins.isEmpty()) {
                Text(
                    text = "Enter your primary 6-digit store PIN first, then add any extra delivery PIN codes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    effectivePins.forEach { pin ->
                        val isPrimary = pin == cleanPrimary
                        val area = pinAreaLabels[pin]
                        val displayLabel = if (!area.isNullOrBlank()) "$pin • $area" else pin
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isPrimary) ext.statusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isPrimary) ext.statusSuccess.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.testTag("${testTagPrefix}_chip_$pin")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(
                                    start = 10.dp,
                                    end = if (isPrimary) 10.dp else 2.dp,
                                    top = if (isPrimary) 8.dp else 0.dp,
                                    bottom = if (isPrimary) 8.dp else 0.dp
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPrimary) Icons.Rounded.Store else Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = if (isPrimary) ext.statusSuccess else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isPrimary) "${stringResource(R.string.vendor_multi_pin_primary_badge)} • $displayLabel" else displayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isPrimary) ext.statusSuccess else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!isPrimary) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                val updated = VendorDeliveryPinUtils.removeDeliveryPin(
                                                    primaryPin = cleanPrimary,
                                                    currentPins = effectivePins,
                                                    pinToRemove = pin
                                                )
                                                onDeliveryPinsChange(updated)
                                                feedbackMessage = "Removed delivery PIN $pin."
                                                feedbackIsError = false
                                            }
                                            .testTag("${testTagPrefix}_remove_$pin"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove delivery PIN $pin",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
