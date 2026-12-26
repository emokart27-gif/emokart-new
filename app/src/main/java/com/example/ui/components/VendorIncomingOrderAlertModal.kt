package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Timer
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.Order
import com.example.model.VendorScheduleUtils
import com.example.notifications.OrderAlertRinger
import com.example.ui.theme.ZomatoEmerald
import com.example.ui.theme.ZomatoRed
import com.example.util.FormatUtils

/**
 * Urgent loud-ringing incoming order acceptance popup for Vendors.
 *
 * Continuously plays [OrderAlertRinger] until the Vendor taps Accept, Reject, Review in Queue,
 * or Mute Ring, or until the order leaves the `PLACED` state.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendorIncomingOrderAlertModal(
    order: Order,
    soundEnabled: Boolean,
    defaultPrepMinutes: Int = VendorScheduleUtils.DEFAULT_PREP_MINUTES,
    onAccept: (prepTimeMinutes: Int) -> Unit,
    onReject: () -> Unit,
    onDismissToQueue: () -> Unit
) {
    val context = LocalContext.current
    var ringMuted by remember(order.id) { mutableStateOf(false) }
    var selectedPrepMinutes by remember(order.id, defaultPrepMinutes) {
        mutableIntStateOf(VendorScheduleUtils.clampPrepMinutes(order.prepTimeMinutes ?: defaultPrepMinutes))
    }
    val ringKey = remember(order.id) { "vendor_${order.id}" }
    val items = remember(order.items) { order.parsedItems() }
    val totalItemCount = remember(items) { items.sumOf { it.qty } }

    DisposableEffect(ringKey, soundEnabled, ringMuted) {
        if (soundEnabled && !ringMuted) {
            OrderAlertRinger.startRinging(context, ringKey)
        } else {
            OrderAlertRinger.stopIfKeyMatches(ringKey)
        }
        onDispose {
            OrderAlertRinger.stopIfKeyMatches(ringKey)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "vendor_ring_pulse")
    val bellScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (soundEnabled && !ringMuted) 1.14f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vendor_bell_scale"
    )

    Dialog(
        onDismissRequest = {
            OrderAlertRinger.stopRinging()
            onDismissToQueue()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("vendor_incoming_order_modal"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, ZomatoRed),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with pulsing bell & payment badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = ZomatoRed.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(46.dp)
                                .scale(bellScale)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = ZomatoRed,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.vendor_incoming_order_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ZomatoRed,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Order #${order.id.takeLast(6)} • $totalItemCount ${if (totalItemCount == 1) "item" else "items"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = if (order.paymentMethod.equals("COD", ignoreCase = true)) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            ZomatoEmerald.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = order.paymentMethod.ifBlank { "ONLINE" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (order.paymentMethod.equals("COD", ignoreCase = true)) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                ZomatoEmerald
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Loud ring status + accessible Mute Ring button
                if (soundEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (ringMuted) MaterialTheme.colorScheme.surfaceVariant else ZomatoRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (ringMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = if (ringMuted) MaterialTheme.colorScheme.onSurfaceVariant else ZomatoRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (ringMuted) stringResource(R.string.order_ring_muted) else stringResource(R.string.order_ring_active_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ringMuted) MaterialTheme.colorScheme.onSurfaceVariant else ZomatoRed
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { ringMuted = !ringMuted },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vendor_incoming_mute_ring")
                        ) {
                            Icon(
                                imageVector = if (ringMuted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = stringResource(if (ringMuted) R.string.order_ring_muted else R.string.order_ring_mute),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (ringMuted) "Unmute" else stringResource(R.string.order_ring_mute),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Net Payout & Order Total Highlight
                Card(
                    colors = CardDefaults.cardColors(containerColor = ZomatoEmerald.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Your Net Payout",
                                style = MaterialTheme.typography.labelLarge,
                                color = ZomatoEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(color = ZomatoEmerald, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "Total ${FormatUtils.inr(order.totalAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = FormatUtils.inr(
                                if (order.vendorNetAmount > 0.0) order.vendorNetAmount else order.subtotal
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ZomatoEmerald
                        )
                        Text(
                            text = "Items Subtotal: ${FormatUtils.inr(order.subtotal)}" +
                                if (order.packagingFee > 0.0) " • Packaging: ${FormatUtils.inr(order.packagingFee)}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Customer & Itemized Order Summary
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = order.customerName.ifBlank { "Customer" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Delivery PIN ${order.pinCode}" +
                                        if (order.distanceKm > 0.0) " • ${order.distanceKm} km away" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Receipt,
                                contentDescription = null,
                                tint = ZomatoEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Order Items ($totalItemCount)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items.take(6).forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.qty}x ${item.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = FormatUtils.inr(item.price * item.qty),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (items.size > 6) {
                            Text(
                                text = "+${items.size - 6} more items in queue",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Order Preparation Time Selector before accepting
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = ZomatoEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.vendor_prep_time_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "$selectedPrepMinutes mins",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ZomatoEmerald
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    selectedPrepMinutes = VendorScheduleUtils.clampPrepMinutes(selectedPrepMinutes - 5)
                                },
                                enabled = selectedPrepMinutes > VendorScheduleUtils.MIN_PREP_MINUTES,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("vendor_incoming_prep_minus")
                            ) { Text("-5 min") }
                            OutlinedButton(
                                onClick = {
                                    selectedPrepMinutes = VendorScheduleUtils.clampPrepMinutes(selectedPrepMinutes + 5)
                                },
                                enabled = selectedPrepMinutes < VendorScheduleUtils.MAX_PREP_MINUTES,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("vendor_incoming_prep_plus")
                            ) { Text("+5 min") }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(10, 15, 20, 30, 45, 60).forEach { preset ->
                                FilterChip(
                                    selected = selectedPrepMinutes == preset,
                                    onClick = { selectedPrepMinutes = preset },
                                    label = { Text("${preset}m") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                // Accept / Reject Action Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            OrderAlertRinger.stopRinging()
                            onReject()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("vendor_incoming_reject_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.vendor_incoming_order_decline))
                    }
                    Button(
                        onClick = {
                            OrderAlertRinger.stopRinging()
                            onAccept(selectedPrepMinutes)
                        },
                        modifier = Modifier
                            .weight(1.35f)
                            .height(50.dp)
                            .testTag("vendor_incoming_accept_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${stringResource(R.string.vendor_incoming_order_accept)} (${selectedPrepMinutes}m)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                TextButton(
                    onClick = {
                        OrderAlertRinger.stopRinging()
                        onDismissToQueue()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("vendor_incoming_review_later")
                ) {
                    Text(stringResource(R.string.vendor_incoming_order_review_later))
                }
            }
        }
    }
}
