package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.location.LocationTracker
import com.example.model.Account
import com.example.model.CancellationAbuseEngine
import com.example.model.CancellationFeePolicy
import com.example.model.LedgerTransaction
import com.example.model.LegalSettings
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.model.Rating
import com.example.model.ReferEarnSettings
import com.example.model.ReferralRecord
import com.example.ui.components.GoogleAddressAutocompleteField
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.components.LiveDeliveryTrackerCard
import com.example.ui.components.OrderStatusTimeline
import com.example.ui.components.RatingEditorDialog
import com.example.ui.components.SosEmergencyPillButton
import com.example.ui.components.ThemeSelectorCard
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentGatewayProvider
import com.example.payment.PaymentGatewayPublicConfig
import com.example.util.FormatUtils
import com.example.util.IndianLanguage
import com.example.util.LocalAppStrings
import com.example.util.OrderBillPdfGenerator
import com.example.viewmodel.EmoKartViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun rememberOrderBillDownloader(
    onMessage: (String, Boolean) -> Unit
): Pair<Boolean, (Order) -> Unit> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var pendingLegacyOrder by remember { mutableStateOf<Order?>(null) }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val targetOrder = pendingLegacyOrder
        pendingLegacyOrder = null
        if (uri == null || targetOrder == null) return@rememberLauncherForActivityResult
        isSaving = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        OrderBillPdfGenerator.writePdfToStream(targetOrder, out)
                    } ?: error("Unable to open destination file")
                    OrderBillPdfGenerator.suggestedFileName(targetOrder)
                }
            }
            isSaving = false
            result.onSuccess { name ->
                onMessage("Bill downloaded: $name", false)
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: "Failed to save PDF bill", true)
            }
        }
    }

    val downloadAction: (Order) -> Unit = { order ->
        if (!OrderBillPdfGenerator.isBillDownloadAllowed(order)) {
            onMessage("Bill can only be downloaded after the order is delivered.", true)
        } else if (!isSaving) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                isSaving = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        OrderBillPdfGenerator.saveBillToDownloads(context, order)
                    }
                    isSaving = false
                    result.onSuccess { name ->
                        onMessage("Bill saved to Downloads: $name", false)
                    }.onFailure { err ->
                        onMessage(err.localizedMessage ?: "Failed to save PDF bill", true)
                    }
                }
            } else {
                pendingLegacyOrder = order
                runCatching {
                    createPdfLauncher.launch(OrderBillPdfGenerator.suggestedFileName(order))
                }.onFailure {
                    pendingLegacyOrder = null
                    onMessage("No file save app available on this device.", true)
                }
            }
        }
    }

    return isSaving to downloadAction
}

@Composable
private fun OrderBillPreviewDialog(
    order: Order,
    isSaving: Boolean,
    onDownloadPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val items = remember(order.items) { order.parsedItems() }
    val paymentSummary = remember(order) { OrderBillPdfGenerator.buildPaymentSummary(order) }
    val canDownloadBill = remember(order.status) { OrderBillPdfGenerator.isBillDownloadAllowed(order) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = "Tax Invoice",
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        if (paymentSummary.isCod) "COD Tax Invoice / Bill" else "Online Payment Invoice / Bill",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${OrderBillPdfGenerator.invoiceNumber(order)} • ${FormatUtils.dateTime(order.updatedAt ?: order.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            order.vendorName.ifBlank { "Aaharee Partner Store" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Customer: ${order.customerName.ifBlank { "Customer" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${order.deliveryAddress} • PIN ${order.pinCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Payment Preference Summary Card (COD vs Online Payment)
                Surface(
                    color = if (paymentSummary.isCod) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_payment_preference_card")
                ) {
                    val containerTextColor = if (paymentSummary.isCod) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            "Payment Preference: ${paymentSummary.preferenceTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = containerTextColor
                        )
                        Text(
                            "Channel: ${paymentSummary.paymentChannel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = containerTextColor
                        )
                        Text(
                            "Status: ${paymentSummary.paymentStatusBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = containerTextColor
                        )
                        if (paymentSummary.isCod) {
                            paymentSummary.collectedByLabel?.let { collector ->
                                Text(
                                    "Collected By: $collector",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = containerTextColor
                                )
                            }
                        } else {
                            paymentSummary.paymentReference?.let { ref ->
                                Text(
                                    "Payment Ref: $ref",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = containerTextColor
                                )
                            }
                            paymentSummary.gatewayOrderReference?.let { gwRef ->
                                Text(
                                    "Gateway Order Ref: $gwRef",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = containerTextColor
                                )
                            }
                        }
                    }
                }

                Text(
                    "Items",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${item.qty}× ${item.name}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            FormatUtils.inr(item.price * item.qty),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                HorizontalDivider()

                BillDetailRow("Item Subtotal", FormatUtils.inr(order.subtotal))
                BillDetailRow(
                    "Packaging Charges",
                    if (order.packagingFee > 0.0) FormatUtils.inr(order.packagingFee) else "FREE"
                )
                BillDetailRow(
                    "Delivery Fee",
                    if (order.deliveryFee <= 0.0) "FREE" else FormatUtils.inr(order.deliveryFee)
                )
                if (order.platformFee > 0.0) {
                    BillDetailRow("Platform Fee", FormatUtils.inr(order.platformFee))
                }
                if (order.orderGstAmount > 0.0) {
                    val pct = OrderBillPdfGenerator.formatPercent(order.orderGstPercent)
                    val halfPct = OrderBillPdfGenerator.formatPercent(order.orderGstPercent / 2.0)
                    BillDetailRow(
                        "Order GST ($pct% • CGST $halfPct% + SGST $halfPct%)",
                        FormatUtils.inr(order.orderGstAmount),
                        highlight = true
                    )
                } else {
                    BillDetailRow("Order GST (0%)", FormatUtils.inr(0.0))
                }
                if (order.tipAmount > 0.0) {
                    BillDetailRow("Partner Tip", FormatUtils.inr(order.tipAmount))
                }
                if (order.previousCancellationFeeDue > 0.0) {
                    BillDetailRow("Previous Cancellation Fee", FormatUtils.inr(order.previousCancellationFeeDue))
                }
                if (order.couponDiscountAmount > 0.0) {
                    val code = order.appliedCouponCode?.let { " ($it)" } ?: ""
                    BillDetailRow("Coupon Discount$code", "-${FormatUtils.inr(order.couponDiscountAmount)}")
                }
                if (order.walletDiscountAmount > 0.0) {
                    BillDetailRow("Wallet Discount", "-${FormatUtils.inr(order.walletDiscountAmount)}")
                } else if (order.discountAmount > 0.0 && order.couponDiscountAmount <= 0.0) {
                    BillDetailRow("Discount", "-${FormatUtils.inr(order.discountAmount)}")
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Grand Total",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        FormatUtils.inr(order.totalAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                BillDetailRow(
                    paymentSummary.settlementLineLabel,
                    FormatUtils.inr(paymentSummary.amountPaid),
                    highlight = true
                )
                BillDetailRow("Balance Due", FormatUtils.inr(paymentSummary.balanceDue))
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadPdf,
                enabled = !isSaving && canDownloadBill,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_download_pdf_bill")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download PDF")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_bill_preview_button")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun BillDetailRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlight) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerTrackOrdersTab(
    orders: List<Order>,
    googleMapsApiKey: String,
    paymentGatewayConfig: PaymentGatewayPublicConfig = PaymentGatewayPublicConfig(),
    cancellationPolicy: CancellationFeePolicy = CancellationFeePolicy(),
    onOpenChat: (Order) -> Unit,
    onCancelOrder: (Order, String) -> Unit,
    onRetryPendingPayment: (Order, PaymentGatewayProvider, GatewayPaymentMethod) -> Unit = { _, _, _ -> },
    onOpenSos: () -> Unit = {},
    onMessage: (String, Boolean) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current
    var billPreviewOrder by remember { mutableStateOf<Order?>(null) }
    var cancelTargetOrder by remember { mutableStateOf<Order?>(null) }
    val (isSavingBill, downloadOrderBill) = rememberOrderBillDownloader(onMessage)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    strings.trackOrders,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                SosEmergencyPillButton(onClick = onOpenSos)
            }
        }

        if (orders.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                    Text("No orders yet. Add items from Market to start tracking live delivery!", modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(orders, key = { it.id }) { order ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.vendorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Order #${order.id.takeLast(6)} • ${FormatUtils.dateTime(order.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    FormatUtils.inr(order.totalAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                com.example.ui.components.OrderStatusBadge(statusRaw = order.status)
                            }
                        }

                        Text(
                            order.parsedItems().joinToString(", ") { "${it.qty}× ${it.name}" },
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (order.orderGstAmount > 0.0) {
                            Text(
                                "Includes Order GST (${OrderBillPdfGenerator.formatPercent(order.orderGstPercent)}%): ${FormatUtils.inr(order.orderGstAmount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (order.status == "CANCELLED" && order.cancellationFeeAmount > 0.0) {
                            Text(
                                "Stage Cancellation Fee Charged: ${FormatUtils.inr(order.cancellationFeeAmount)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        OrderStatusTimeline(statusRaw = order.status)

                        if (order.status == "PAYMENT_PENDING") {
                            val activeGateways = paymentGatewayConfig.checkoutSelectableGateways()
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth().testTag("pending_payment_card_${order.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Payment Pending — Order Not Confirmed Yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    if (!order.paymentFailureReason.isNullOrBlank()) {
                                        Text(
                                            order.paymentFailureReason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (activeGateways.isNotEmpty()) {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            activeGateways.forEach { gw ->
                                                val method = paymentGatewayConfig.methodsFor(gw).firstOrNull() ?: GatewayPaymentMethod.UPI
                                                Button(
                                                    onClick = { onRetryPendingPayment(order, gw, method) },
                                                    modifier = Modifier.testTag("retry_order_${order.id}_${gw.code.lowercase()}")
                                                ) {
                                                    Text("Pay via ${gw.displayName}", maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (order.status != "DELIVERED" && order.status != "CANCELLED") {
                            if (order.deliveryOtp.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth().testTag("customer_delivery_otp_${order.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Delivery Verification OTP",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "Share this 4-digit PIN with your rider at handover",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                                            )
                                        }
                                        Surface(color = MaterialTheme.colorScheme.secondary, shape = RoundedCornerShape(10.dp)) {
                                            Text(
                                                order.deliveryOtp,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSecondary,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (!order.upiTransactionRef.isNullOrBlank()) {
                                Text(
                                    "Payment Ref: ${order.upiTransactionRef} (${order.paymentGateway ?: order.paymentMethod} • ${order.paymentStatus})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LiveDeliveryTrackerCard(order = order, googleMapsApiKey = googleMapsApiKey)
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (OrderChatChannel.isOrderEligibleForFreeChat(order)) {
                                Button(
                                    onClick = { onOpenChat(order) },
                                    modifier = Modifier.testTag("open_chat_${order.id}")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Live Chat", maxLines = 1, softWrap = false)
                                }
                            }
                            if (OrderBillPdfGenerator.isBillDownloadAllowed(order)) {
                                OutlinedButton(
                                    onClick = { billPreviewOrder = order },
                                    modifier = Modifier.testTag("view_bill_${order.id}")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = "View and download bill PDF", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bill", maxLines = 1, softWrap = false)
                                }
                            }
                            if (order.status in listOf("PLACED", "PAYMENT_PENDING", "ACCEPTED", "PREPARING")) {
                                OutlinedButton(
                                    onClick = { cancelTargetOrder = order },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("cancel_order_${order.id}")
                                ) {
                                    Text("Cancel", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        if (!OrderBillPdfGenerator.isBillDownloadAllowed(order) &&
                            order.status !in listOf("CANCELLED", "REFUNDED")
                        ) {
                            Text(
                                "Tax bill will be available to download once this order is delivered.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    billPreviewOrder?.let { targetOrder ->
        OrderBillPreviewDialog(
            order = targetOrder,
            isSaving = isSavingBill,
            onDownloadPdf = { downloadOrderBill(targetOrder) },
            onDismiss = { billPreviewOrder = null }
        )
    }

    cancelTargetOrder?.let { targetOrder ->
        CancelOrderReasonDialog(
            order = targetOrder,
            cancellationPolicy = cancellationPolicy,
            onConfirmCancel = { reason ->
                cancelTargetOrder = null
                onCancelOrder(targetOrder, reason)
            },
            onDismiss = { cancelTargetOrder = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CancelOrderReasonDialog(
    order: Order,
    cancellationPolicy: CancellationFeePolicy,
    onConfirmCancel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedReason by remember(order.id) { mutableStateOf(CancellationAbuseEngine.quickCancelReasons.first()) }
    var customNote by remember(order.id) { mutableStateOf("") }
    val feeEstimate = remember(order.id, order.status, order.subtotal, order.totalAmount, cancellationPolicy) {
        CancellationAbuseEngine.calculateCancellationFee(
            rawStatus = order.status,
            orderSubtotal = order.subtotal,
            orderTotal = order.totalAmount,
            policy = cancellationPolicy
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = "Cancel order warning",
                    tint = MaterialTheme.colorScheme.error
                )
                Column {
                    Text(
                        "Cancel Order #${order.id.takeLast(6)}?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${order.vendorName} • Stage: ${feeEstimate.stageLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = if (feeEstimate.isFree) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (feeEstimate.isFree) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cancel_stage_fee_preview")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (feeEstimate.isFree) "Free Cancellation" else "Stage Cancellation Fee",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (feeEstimate.isFree) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                            Text(
                                text = if (feeEstimate.isFree) "₹0" else FormatUtils.inr(feeEstimate.feeAmount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (feeEstimate.isFree) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                        }
                        Text(
                            text = feeEstimate.explanation + if (!feeEstimate.isFree) {
                                " (${OrderBillPdfGenerator.formatPercent(feeEstimate.feePercent)}% stage rate, transparently added to your next order.)"
                            } else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (feeEstimate.isFree) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }

                Text(
                    "Select a cancellation reason",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CancellationAbuseEngine.quickCancelReasons.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) },
                            modifier = Modifier.testTag("cancel_reason_chip_${reason.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                OutlinedTextField(
                    value = customNote,
                    onValueChange = { customNote = it.take(240) },
                    label = { Text("Additional details (optional)") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cancel_reason_input")
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Fair-use policy: 3+ cancellations in 24 hours or 2 orders placed & cancelled within 15 minutes automatically pauses ordering for 24 hours, disables COD, and notifies store/rider partners.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = {
                    val finalReason = buildString {
                        append(selectedReason)
                        if (customNote.isNotBlank()) {
                            append(" — ")
                            append(customNote.trim())
                        }
                    }
                    onConfirmCancel(finalReason)
                },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_cancel_order_button")
            ) {
                Text(if (feeEstimate.isFree) "Cancel Order" else "Cancel (${FormatUtils.inr(feeEstimate.feeAmount)} Fee)")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dismiss_cancel_order_button")
            ) {
                Text("Keep Order")
            }
        }
    )
}

@Composable
fun CustomerHistoryAndRatingsTab(
    orders: List<Order>,
    transactions: List<LedgerTransaction>,
    ratings: List<Rating>,
    onOpenChat: (Order) -> Unit,
    onSubmitOrUpdateRating: (existing: Rating?, order: Order, stars: Int, comment: String) -> Unit,
    onMessage: (String, Boolean) -> Unit = { _, _ -> }
) {
    var filterTx by remember { mutableStateOf(false) }
    var ratingTarget by remember { mutableStateOf<Pair<Order, Rating?>?>(null) }
    var billPreviewOrder by remember { mutableStateOf<Order?>(null) }
    val (isSavingBill, downloadOrderBill) = rememberOrderBillDownloader(onMessage)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Orders & Transactions", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = !filterTx, onClick = { filterTx = false }, label = { Text("Orders") })
                    FilterChip(selected = filterTx, onClick = { filterTx = true }, label = { Text("Ledger") })
                }
            }
        }

        if (!filterTx) {
            if (orders.isEmpty()) {
                item { Text("No order history yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(orders, key = { it.id }) { order ->
                val existingRating = ratings.firstOrNull { it.orderId == order.id }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${order.vendorName} (#${order.id.takeLast(6)})", style = MaterialTheme.typography.titleSmall)
                            Text(order.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            order.parsedItems().joinToString(", ") { "${it.qty}× ${it.name}" },
                            style = MaterialTheme.typography.bodySmall
                        )
                        val gstNote = if (order.orderGstAmount > 0.0) {
                            " • GST (${OrderBillPdfGenerator.formatPercent(order.orderGstPercent)}%): ${FormatUtils.inr(order.orderGstAmount)}"
                        } else ""
                        Text(
                            "Total: ${FormatUtils.inr(order.totalAmount)}$gstNote • Tip: ${FormatUtils.inr(order.tipAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (existingRating != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rated ${existingRating.stars}/5", style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Text("Not rated yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (OrderBillPdfGenerator.isBillDownloadAllowed(order)) {
                                OutlinedButton(
                                    onClick = { billPreviewOrder = order },
                                    modifier = Modifier.testTag("history_bill_${order.id}")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Download Order Bill PDF", modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Download Bill")
                                }
                            } else {
                                Text(
                                    text = when (order.status.uppercase()) {
                                        "CANCELLED" -> "Bill N/A (Cancelled)"
                                        "REFUNDED" -> "Bill N/A (Refunded)"
                                        else -> "Bill after delivery"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (OrderChatChannel.isOrderEligibleForFreeChat(order)) {
                                OutlinedButton(
                                    onClick = { onOpenChat(order) },
                                    modifier = Modifier.weight(1f).testTag("history_chat_${order.id}")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Live Order Chat", modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Live Chat")
                                }
                            }
                            OutlinedButton(
                                onClick = { ratingTarget = order to existingRating },
                                modifier = Modifier.weight(1f).testTag("rate_order_${order.id}")
                            ) {
                                Icon(
                                    if (existingRating == null) Icons.Rounded.Star else Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (existingRating == null) "Rate 5★" else "Edit Rating")
                            }
                        }
                    }
                }
            }
        } else {
            if (transactions.isEmpty()) {
                item { Text("No financial transactions recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(transactions, key = { it.id }) { tx ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.type.replace("_", " "), style = MaterialTheme.typography.titleSmall)
                            Text(tx.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.dateTime(tx.createdAt), style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            "${if (tx.direction == "CREDIT") "+" else "-"}${FormatUtils.inr(tx.amount)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (tx.direction == "CREDIT") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    ratingTarget?.let { (order, existing) ->
        RatingEditorDialog(
            vendorName = order.vendorName,
            existingRating = existing,
            onDismiss = { ratingTarget = null },
            onSubmit = { stars, comment ->
                onSubmitOrUpdateRating(existing, order, stars, comment)
                ratingTarget = null
            }
        )
    }

    billPreviewOrder?.let { targetOrder ->
        OrderBillPreviewDialog(
            order = targetOrder,
            isSaving = isSavingBill,
            onDownloadPdf = { downloadOrderBill(targetOrder) },
            onDismiss = { billPreviewOrder = null }
        )
    }
}

@Composable
fun CustomerProfileTab(
    vm: EmoKartViewModel,
    account: Account,
    googleMapsApiKey: String,
    referSettings: ReferEarnSettings,
    referrals: List<ReferralRecord>,
    legalSettings: LegalSettings,
    onOpenSupport: () -> Unit,
    onOpenLanguagePicker: () -> Unit = {},
    onOpenSos: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val tracker = remember(context) { LocationTracker(context) }
    val liveGpsEnabled by vm.liveGpsTrackingEnabled.collectAsStateWithLifecycle()
    val preferredLanguage by vm.preferredLanguage.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()

    var fullName by remember(account.id) { mutableStateOf(account.fullName) }
    var phone by remember(account.id) { mutableStateOf(account.phone) }
    var pinCode by remember(account.id) { mutableStateOf(account.pinCode) }
    var lastAutoPin by remember(account.id) { mutableStateOf(account.pinCode) }
    var address by remember(account.id) { mutableStateOf(account.address ?: "") }
    var pinLoading by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showGpsRationale by remember { mutableStateOf(false) }
    var legalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun detectGps() {
        scope.launch {
            tracker.detectCurrentLocation()
                .onSuccess { loc ->
                    if (loc.pinCode.length == 6 && loc.pinCode.all(Char::isDigit)) {
                        lastAutoPin = loc.pinCode
                        pinCode = loc.pinCode
                    }
                    address = loc.fullAddress
                    vm.applyDetectedLocation(loc)
                    if (loc.pinCode.length == 6) {
                        vm.showMessage("GPS updated: PIN ${loc.pinCode}")
                    }
                }
                .onFailure { vm.showMessage(it.localizedMessage ?: "Enable GPS", true) }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            detectGps()
        }
    }

    LaunchedEffect(pinCode) {
        if (pinCode.length == 6 && pinCode.all(Char::isDigit) && pinCode != lastAutoPin) {
            pinLoading = true
            tracker.lookupLocationFromPin(pinCode)
                .onSuccess { loc ->
                    lastAutoPin = loc.pinCode
                    address = loc.fullAddress
                    vm.applyDetectedLocation(loc)
                }
            pinLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.profile, style = MaterialTheme.typography.headlineSmall)
                SosEmergencyPillButton(onClick = onOpenSos)
            }
        }

        // Day Mode / Night Mode / System Default Theme Selector
        item {
            ThemeSelectorCard(
                selectedMode = themeMode,
                onSelectMode = { vm.setThemeMode(it) }
            )
        }

        // Indian App Language Preference Card
        item {
            val currentLang = IndianLanguage.fromCode(preferredLanguage)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(strings.preferredLanguage, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${currentLang.nativeName} (${currentLang.englishName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenLanguagePicker,
                        modifier = Modifier.testTag("profile_change_language_button")
                    ) {
                        Text(strings.changeLanguage)
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("@${account.username} • Wallet: ${FormatUtils.inr(account.walletBalance)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Indian WhatsApp Number (+91)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pinCode,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinCode = it },
                            label = { Text("PIN Code (auto-fetches location)") },
                            trailingIcon = {
                                if (pinLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (tracker.hasLocationPermission()) detectGps()
                                else showGpsRationale = true
                            },
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = "Detect GPS", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("GPS")
                        }
                    }
                    GoogleAddressAutocompleteField(
                        value = address,
                        onValueChange = { address = it },
                        googleMapsApiKey = googleMapsApiKey,
                        label = "Saved Delivery Address (Google suggestions)",
                        onSuggestionSelected = { resolved ->
                            if (resolved.pinCode.length == 6 && resolved.pinCode.all(Char::isDigit)) {
                                lastAutoPin = resolved.pinCode
                                pinCode = resolved.pinCode
                            }
                            address = resolved.fullAddress
                            vm.applyDetectedLocation(resolved)
                        },
                        testTag = "profile_address_autocomplete"
                    )
                    Button(
                        onClick = { vm.updateProfile(fullName, phone, pinCode, address) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Profile & Location")
                    }
                }
            }
        }

        // Refer & Earn Card
        if (referSettings.referEnabled) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Refer & Earn", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Share code ${account.referralCode} — You earn ${FormatUtils.inr(referSettings.referrerBonus)} & your friend gets ${FormatUtils.inr(referSettings.refereeBonus)}!",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("Total Referrals: ${referrals.size}", style = MaterialTheme.typography.labelMedium)
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join Aaharee India for fast Food, Grocery & Fresh Sabzi delivery! Use my referral code ${account.referralCode} to get ${FormatUtils.inr(referSettings.refereeBonus)} bonus!")
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share Referral Code")) }
                            }
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Code ${account.referralCode}")
                        }
                    }
                }
            }
        }

        // Help, Legal, Logout & Delete Request
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Help & Support FAQ / Ticket")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { legalDialog = "Terms & Conditions" to legalSettings.termsAndConditions }) { Text("Terms") }
                        TextButton(onClick = { legalDialog = "Privacy Policy" to legalSettings.privacyPolicy }) { Text("Privacy") }
                        TextButton(onClick = { legalDialog = "Refund Rules" to legalSettings.refundRules }) { Text("Refunds") }
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.logoutRoleSession() },
                            modifier = Modifier.weight(1f).testTag("customer_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Logout")
                        }
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).testTag("delete_profile_request_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete Account")
                        }
                    }
                }
            }
        }
    }

    if (showGpsRationale) {
        AlertDialog(
            onDismissRequest = { showGpsRationale = false },
            icon = {
                Icon(
                    Icons.Rounded.GpsFixed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Use Location for Delivery Address?") },
            text = {
                Text(
                    "Aaharee uses your foreground location only when you tap GPS to fill your 6-digit PIN code and delivery address accurately. You can always type your PIN and address manually if you decline."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGpsRationale = false
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showGpsRationale = false }) { Text("Enter Manually") }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Account & Data?") },
            text = {
                Text(
                    "Confirming submits permanent account deletion for @${account.username} and immediately signs you out.\n\n" +
                        "Data deleted: your profile details, WhatsApp/phone number, saved delivery address, preferences, and active login session.\n\n" +
                        "Note: Completed tax invoices and financial ledger records may be retained strictly as required by applicable law."
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        confirmDelete = false
                        vm.requestDeleteProfile()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Account") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Keep Account") }
            }
        )
    }

    legalDialog?.let { (t, b) ->
        LegalDocumentDialog(title = t, body = b, onDismiss = { legalDialog = null })
    }
}
