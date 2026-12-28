package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import com.example.BuildConfig
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AssistChip
import com.example.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ChatMessage
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.model.OrderStatus
import com.example.ui.theme.LocalEmoKartExtendedColors
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.util.GeoUtils

@Composable
fun OrderStatusTimeline(statusRaw: String, modifier: Modifier = Modifier) {
    val currentStatus = OrderStatus.fromRaw(statusRaw)
    val steps = listOf(
        OrderStatus.PLACED to Icons.AutoMirrored.Rounded.ReceiptLong,
        OrderStatus.PREPARING to Icons.Rounded.Restaurant,
        OrderStatus.DRIVER_ASSIGNED to Icons.Rounded.LocationOn,
        OrderStatus.OUT_FOR_DELIVERY to Icons.Rounded.DeliveryDining,
        OrderStatus.DELIVERED to Icons.Rounded.CheckCircle
    )
    val progressTarget = when (currentStatus) {
        OrderStatus.PAYMENT_PENDING -> 0.04f
        OrderStatus.PLACED -> 0.10f
        OrderStatus.ACCEPTED -> 0.22f
        OrderStatus.PREPARING -> 0.36f
        OrderStatus.READY_FOR_PICKUP -> 0.50f
        OrderStatus.DRIVER_ASSIGNED -> 0.60f
        OrderStatus.REACHED_SHOP -> 0.70f
        OrderStatus.PICKED_UP -> 0.80f
        OrderStatus.OUT_FOR_DELIVERY -> 0.90f
        OrderStatus.DELIVERED -> 1f
        OrderStatus.CANCELLED, OrderStatus.REFUNDED -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "order_progress"
    )

    val ext = LocalEmoKartExtendedColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (currentStatus == OrderStatus.PAYMENT_PENDING) {
            StatusBadge(
                label = "Payment Pending — Complete Payment to Confirm Order",
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                tone = StatusTone.WARNING
            )
            return
        }
        if (currentStatus == OrderStatus.CANCELLED || currentStatus == OrderStatus.REFUNDED) {
            StatusBadge(
                label = if (currentStatus == OrderStatus.REFUNDED) "Order Refunded" else "Order Cancelled",
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                tone = StatusTone.ERROR
            )
            return
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            strokeCap = StrokeCap.Round
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            steps.forEach { (step, icon) ->
                val done = currentStatus.stepIndex >= step.stepIndex
                val active = currentStatus == step
                val nodeBg = when {
                    active && step == OrderStatus.PREPARING -> ext.statusWarning
                    active -> MaterialTheme.colorScheme.primary
                    done -> ext.statusSuccess
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val nodeLabelColor = when {
                    active && step == OrderStatus.PREPARING -> ext.statusWarning
                    active || done -> ext.statusSuccess
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = nodeBg,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = step.label,
                                tint = if (done || active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = step.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = nodeLabelColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveDeliveryTrackerCard(
    order: Order,
    googleMapsApiKey: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val distKm = remember(order.partnerLat, order.partnerLng, order.customerLat, order.customerLng) {
        GeoUtils.haversineKm(order.partnerLat, order.partnerLng, order.customerLat, order.customerLng)
    }
    val etaMin = remember(distKm) { GeoUtils.estimateEtaMinutes(distKm) }

    val pulseTransition = rememberInfiniteTransition(label = "partner_pulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 12f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Live Delivery Tracker", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    "${"%.2f".format(distKm)} km • ~$etaMin min",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }

            var webViewInitFailed by remember(googleMapsApiKey) { mutableStateOf(false) }
            if (googleMapsApiKey.isNotBlank() && !webViewInitFailed) {
                val safeApiKey = remember(googleMapsApiKey) { Uri.encode(googleMapsApiKey.trim()) }
                val mapHtml = remember(order.partnerLat, order.partnerLng, safeApiKey) {
                    """
                    <!DOCTYPE html><html><body style="margin:0;padding:0;">
                    <iframe width="100%" height="180" style="border:0" loading="lazy"
                      src="https://www.google.com/maps/embed/v1/directions?key=${safeApiKey}&origin=${order.partnerLat},${order.partnerLng}&destination=${order.customerLat},${order.customerLng}&mode=driving">
                    </iframe></body></html>
                    """.trimIndent()
                }
                var mapWebViewRef by remember { mutableStateOf<WebView?>(null) }
                androidx.compose.runtime.DisposableEffect(Unit) {
                    onDispose {
                        runCatching {
                            mapWebViewRef?.apply {
                                stopLoading()
                                destroy()
                            }
                        }
                        mapWebViewRef = null
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        runCatching {
                            WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
                            WebView(ctx).apply {
                                mapWebViewRef = this
                                settings.apply {
                                    javaScriptEnabled = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    @Suppress("DEPRECATION")
                                    allowFileAccessFromFileURLs = false
                                    @Suppress("DEPRECATION")
                                    allowUniversalAccessFromFileURLs = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    setSupportMultipleWindows(false)
                                }
                                webViewClient = WebViewClient()
                                loadDataWithBaseURL("https://maps.google.com", mapHtml, "text/html", "UTF-8", null)
                            }
                        }.getOrElse {
                            webViewInitFailed = true
                            android.view.View(ctx)
                        }
                    },
                    update = { view ->
                        if (view is WebView) {
                            runCatching {
                                view.loadDataWithBaseURL("https://maps.google.com", mapHtml, "text/html", "UTF-8", null)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                )
            } else {
                // Free interactive Compose route tracker requiring zero paid Maps API key
                val ext = LocalEmoKartExtendedColors.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(ext.mapCanvasBg, RoundedCornerShape(14.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(22.dp)) {
                        val start = Offset(0f, size.height * 0.72f)
                        val end = Offset(size.width, size.height * 0.25f)

                        // Grid lines for map atmosphere
                        val gridStep = 40f
                        var gx = 0f
                        while (gx < size.width) {
                            drawLine(ext.mapGridLine, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.5f)
                            gx += gridStep
                        }
                        var gy = 0f
                        while (gy < size.height) {
                            drawLine(ext.mapGridLine, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.5f)
                            gy += gridStep
                        }

                        // Dashed route path
                        drawLine(
                            color = primaryColor.copy(alpha = 0.75f),
                            start = start,
                            end = end,
                            strokeWidth = 6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))
                        )

                        // Compute partner interpolation ratio from vendor -> customer
                        val totalDist = GeoUtils.haversineKm(order.vendorLat, order.vendorLng, order.customerLat, order.customerLng)
                            .coerceAtLeast(0.05)
                        val remaining = GeoUtils.haversineKm(order.partnerLat, order.partnerLng, order.customerLat, order.customerLng)
                        val ratio = (1.0 - (remaining / totalDist)).coerceIn(0.05, 0.98).toFloat()
                        val partnerPos = Offset(
                            x = start.x + (end.x - start.x) * ratio,
                            y = start.y + (end.y - start.y) * ratio
                        )

                        // Vendor dot
                        drawCircle(tertiaryColor, radius = 12f, center = start)
                        // Customer dot
                        drawCircle(secondaryColor, radius = 14f, center = end)
                        // Partner pulse + dot
                        drawCircle(primaryColor.copy(alpha = 0.25f), radius = pulseRadius, center = partnerPos)
                        drawCircle(primaryColor, radius = 12f, center = partnerPos)
                    }

                    Row(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                "Shop: ${"%.4f".format(order.vendorLat)}, ${"%.4f".format(order.vendorLng)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                "Partner: ${"%.4f".format(order.partnerLat)}, ${"%.4f".format(order.partnerLng)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (order.partnerName.isNotBlank()) "Partner: ${order.partnerName}" else "Assigning nearby partner...",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = {
                        val uri = "geo:${order.partnerLat},${order.partnerLng}?q=${order.partnerLat},${order.partnerLng}(Aaharee+Delivery)".toUri()
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        runCatching { context.startActivity(intent) }
                    }
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = "Open Google Maps", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Google Maps")
                }
            }
        }
    }
}

@Composable
fun OrderChatDialog(
    order: Order,
    viewerRole: String,
    messages: List<ChatMessage>,
    currentAuthUid: String,
    onSendMessage: (OrderChatChannel, String) -> Unit,
    onDismiss: () -> Unit
) {
    val allowedChannels = remember(viewerRole) {
        OrderChatChannel.allowedChannelsForRole(viewerRole)
    }
    var selectedChannel by remember(order.id, viewerRole) {
        mutableStateOf(allowedChannels.firstOrNull() ?: OrderChatChannel.CUSTOMER_VENDOR)
    }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val channelMessages = remember(messages, selectedChannel) {
        messages.filter { it.resolvedChannel() == selectedChannel }
    }
    val countsByChannel = remember(messages) {
        messages.groupingBy { it.resolvedChannel() }.eachCount()
    }

    val requiresRider = selectedChannel == OrderChatChannel.CUSTOMER_PARTNER ||
        selectedChannel == OrderChatChannel.PARTNER_ADMIN
    val isOrderActive = OrderChatChannel.isOrderEligibleForFreeChat(order)
    val riderUnassigned = requiresRider && order.partnerAuthUid.isBlank()
    val canSend = isOrderActive && !riderUnassigned

    LaunchedEffect(channelMessages.size, selectedChannel) {
        if (channelMessages.isNotEmpty()) {
            listState.animateScrollToItem(channelMessages.lastIndex)
        }
    }

    val counterpartyName = remember(selectedChannel, viewerRole, order) {
        when (selectedChannel.counterpartyRoleFor(viewerRole)) {
            "CUSTOMER" -> order.customerName.ifBlank { "Customer" }
            "VENDOR" -> order.vendorName.ifBlank { "Vendor" }
            "PARTNER" -> order.partnerName.ifBlank { "Awaiting Rider" }
            "ADMIN" -> "Aaharee Admin"
            else -> "Support"
        }
    }

    val quickReplies = remember(viewerRole, selectedChannel) {
        when (viewerRole.trim().uppercase()) {
            "CUSTOMER" -> when (selectedChannel) {
                OrderChatChannel.CUSTOMER_VENDOR -> listOf("How long to prepare?", "No cutlery needed", "Please pack extra napkins")
                OrderChatChannel.CUSTOMER_PARTNER -> listOf("Where have you reached?", "Call on WhatsApp at gate", "Leave at security desk")
                else -> listOf("Need help with this order", "Delay update please", "Order issue")
            }
            "VENDOR" -> when (selectedChannel) {
                OrderChatChannel.CUSTOMER_VENDOR -> listOf("Preparing your order fresh!", "Ready in 5 minutes", "Packed & waiting for rider")
                else -> listOf("Need rider assignment", "Order update for Admin")
            }
            "PARTNER" -> when (selectedChannel) {
                OrderChatChannel.CUSTOMER_PARTNER -> listOf("Picked up & on my way!", "Reached your gate", "Please share delivery OTP")
                else -> listOf("Customer unreachable", "Need dispatch support")
            }
            "ADMIN" -> listOf("Admin here — how can we help?", "Escalated for priority resolution", "Issue resolved")
            else -> emptyList()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(600.dp)
                .navigationBarsPadding(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Live Order Chat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "FREE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "Order #${order.id.takeLast(6)} • ${order.status.replace("_", " ")} • Chat with $counterpartyName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close chat")
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Role-scoped channel switcher chips (strictly matches user's allowed chat counterparties)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(allowedChannels, key = { it.code }) { channel ->
                        val count = countsByChannel[channel] ?: 0
                        val targetRole = channel.counterpartyRoleFor(viewerRole)
                        val icon = when (targetRole) {
                            "VENDOR" -> Icons.Rounded.Storefront
                            "PARTNER" -> Icons.Rounded.DeliveryDining
                            "ADMIN" -> Icons.Rounded.AdminPanelSettings
                            else -> Icons.Rounded.Person
                        }
                        val label = buildString {
                            append(channel.counterpartyLabelFor(viewerRole))
                            if (count > 0) append(" ($count)")
                        }
                        FilterChip(
                            selected = selectedChannel == channel,
                            onClick = { selectedChannel = channel },
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("chat_channel_${channel.code}")
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (!isOrderActive) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Text(
                            OrderChatChannel.ineligibleReasonFor(order),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (riderUnassigned) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Text(
                            "A Rider Partner hasn't been assigned to Order #${order.id.takeLast(6)} yet. Once assigned, live chat with the rider unlocks automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Message Feed
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (channelMessages.isEmpty()) {
                        item {
                            Text(
                                "Live active-order chat with $counterpartyName (${selectedChannel.counterpartyLabelFor(viewerRole)}). Available only while this order is active.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    items(channelMessages, key = { it.id }) { msg ->
                        val isMine = msg.senderAuthUid == currentAuthUid ||
                            msg.senderRole.equals(viewerRole, ignoreCase = true)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                        ) {
                            Surface(
                                color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        "${msg.senderName} (${msg.senderRole})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (msg.senderRole == "ADMIN") ZomatoEmerald else MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        FormatUtils.dateTime(msg.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (canSend && quickReplies.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(quickReplies) { quick ->
                            AssistChip(
                                onClick = { onSendMessage(selectedChannel, quick) },
                                label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        enabled = canSend,
                        placeholder = {
                            Text(
                                when {
                                    !isOrderActive -> "Live chat is closed for this order."
                                    riderUnassigned -> "Waiting for rider assignment..."
                                    else -> "Message $counterpartyName..."
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("chat_message_input")
                    )
                    Button(
                        onClick = {
                            val trimmed = input.trim()
                            if (trimmed.isNotEmpty() && canSend) {
                                onSendMessage(selectedChannel, trimmed)
                                input = ""
                            }
                        },
                        enabled = canSend && input.isNotBlank(),
                        modifier = Modifier.height(52.dp).testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }
}
