package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Account
import com.example.model.CancellationAbuseEngine
import com.example.model.CancellationFeePolicy
import com.example.model.CancellationLog
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

private enum class FlaggedFilter(val label: String) {
    FLAGGED_OR_BLOCKED("Flagged / Blocked"),
    ACTIVE_COOLDOWN("24h Cooldown"),
    COD_DISABLED("COD Disabled"),
    SUSPENDED("Suspended"),
    ANY_CANCELS("Any Cancels")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFlaggedUsersTab(
    vm: EmoKartViewModel,
    accounts: List<Account>,
    selectedAccountLogs: List<CancellationLog>,
    cancellationPolicy: CancellationFeePolicy = CancellationFeePolicy()
) {
    var selectedFilter by remember { mutableStateOf(FlaggedFilter.FLAGGED_OR_BLOCKED) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectingAccount by remember { mutableStateOf<Account?>(null) }
    var suspendConfirmAccount by remember { mutableStateOf<Account?>(null) }
    var policyExpanded by remember { mutableStateOf(false) }

    val nowMillis = System.currentTimeMillis()
    val flaggedTotal = remember(accounts, nowMillis) {
        accounts.count { it.isFlaggedOrBlocked(nowMillis) }
    }
    val activeCooldownCount = remember(accounts, nowMillis) {
        accounts.count { it.isTemporarilyBlocked(nowMillis) }
    }
    val codDisabledCount = remember(accounts) {
        accounts.count { it.codDisabled }
    }
    val suspendedCount = remember(accounts) {
        accounts.count { it.blocked }
    }

    val filteredAccounts = remember(accounts, selectedFilter, searchQuery, nowMillis) {
        val base = when (selectedFilter) {
            FlaggedFilter.FLAGGED_OR_BLOCKED -> accounts.filter { it.isFlaggedOrBlocked(nowMillis) }
            FlaggedFilter.ACTIVE_COOLDOWN -> accounts.filter { it.isTemporarilyBlocked(nowMillis) }
            FlaggedFilter.COD_DISABLED -> accounts.filter { it.codDisabled }
            FlaggedFilter.SUSPENDED -> accounts.filter { it.blocked }
            FlaggedFilter.ANY_CANCELS -> accounts.filter {
                it.cancellationCount24h > 0 || it.isFlaggedOrBlocked(nowMillis)
            }
        }
        val q = searchQuery.trim().lowercase()
        val searched = if (q.isBlank()) base else base.filter { acc ->
            acc.fullName.lowercase().contains(q) ||
                acc.username.lowercase().contains(q) ||
                acc.phone.lowercase().contains(q)
        }
        searched.sortedWith(
            compareByDescending<Account> { it.blocked }
                .thenByDescending { it.isTemporarilyBlocked(nowMillis) }
                .thenByDescending { it.isFlagged }
                .thenByDescending { it.cancellationCount24h }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_flagged_users_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = "Abuse protection overview",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                "Order & Cancel Abuse Protection",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Auto-triggers on ≥3 cancellations in 24h or ≥2 place-and-cancel orders in 15 min (server time).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AbuseMetricTile(
                            label = "Flagged",
                            value = flaggedTotal.toString(),
                            highlighted = flaggedTotal > 0,
                            modifier = Modifier.weight(1f)
                        )
                        AbuseMetricTile(
                            label = "24h Block",
                            value = activeCooldownCount.toString(),
                            highlighted = activeCooldownCount > 0,
                            modifier = Modifier.weight(1f)
                        )
                        AbuseMetricTile(
                            label = "No COD",
                            value = codDisabledCount.toString(),
                            highlighted = codDisabledCount > 0,
                            modifier = Modifier.weight(1f)
                        )
                        AbuseMetricTile(
                            label = "Suspended",
                            value = suspendedCount.toString(),
                            highlighted = suspendedCount > 0,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search user by name, @username, or phone") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search users") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flagged_users_search_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlaggedFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("flagged_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item {
            AdminCancellationFeePolicyCard(
                policy = cancellationPolicy,
                expanded = policyExpanded,
                onToggleExpanded = { policyExpanded = !policyExpanded },
                onSavePolicy = { vm.adminSaveCancellationFeePolicy(it) }
            )
        }

        if (filteredAccounts.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "All clear",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            "No accounts match the selected abuse filter right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredAccounts, key = { it.id }) { acc ->
                val isTempBlocked = acc.isTemporarilyBlocked(nowMillis)
                val unlockLabel = acc.blockedUntil?.toDate()?.time?.let {
                    CancellationAbuseEngine.formatUnlockTime(it)
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (acc.blocked || isTempBlocked) 1.5.dp else 1.dp,
                        color = if (acc.blocked || isTempBlocked) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier.testTag("flagged_user_card_${acc.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${acc.fullName} (@${acc.username})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${acc.role} • ${acc.phone} • PIN ${acc.pinCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (acc.cancellationCount24h >= CancellationAbuseEngine.MAX_CANCELS_24H) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "${acc.cancellationCount24h} cancels / 24h",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (acc.cancellationCount24h >= CancellationAbuseEngine.MAX_CANCELS_24H) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (acc.blocked) {
                                AbuseStatusBadge(
                                    text = "PERMANENTLY SUSPENDED",
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                )
                            }
                            if (isTempBlocked && unlockLabel != null) {
                                AbuseStatusBadge(
                                    text = "BLOCKED UNTIL $unlockLabel",
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            if (acc.isFlagged) {
                                AbuseStatusBadge(
                                    text = "FLAGGED",
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            if (acc.codDisabled) {
                                AbuseStatusBadge(
                                    text = "COD DISABLED",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            if (acc.pendingCancellationFee > 0.0) {
                                AbuseStatusBadge(
                                    text = "PENDING FEE: ${FormatUtils.inr(acc.pendingCancellationFee)}",
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }

                        Text(
                            text = if (acc.lastCancellationAt != null) {
                                "Last cancellation: ${FormatUtils.dateTime(acc.lastCancellationAt)}"
                            } else {
                                "No recent cancellation timestamp recorded"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = {
                                inspectingAccount = acc
                                vm.selectFlaggedAccountForLogs(acc.id)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_view_cancel_logs_${acc.id}")
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = "View cancellation logs",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("View Recent Cancellation Logs")
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { vm.adminResetUserCancellationWarnings(acc) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_reset_unblock_${acc.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Reset / Unblock")
                            }
                            OutlinedButton(
                                onClick = { vm.adminReEnableUserCod(acc) },
                                enabled = acc.codDisabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_reenable_cod_${acc.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Re-enable COD")
                            }
                        }

                        if (acc.pendingCancellationFee > 0.0) {
                            OutlinedButton(
                                onClick = { vm.adminWaiveUserCancellationFee(acc) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_waive_fee_${acc.id}")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = "Waive pending cancellation fee",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Waive Pending Fee (${FormatUtils.inr(acc.pendingCancellationFee)})")
                            }
                        }

                        OutlinedButton(
                            onClick = { suspendConfirmAccount = acc },
                            enabled = !acc.blocked,
                            border = BorderStroke(
                                1.dp,
                                if (acc.blocked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_suspend_user_${acc.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Block,
                                contentDescription = "Permanently suspend user",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (acc.blocked) "Already Permanently Suspended" else "Permanently Suspend User")
                        }
                    }
                }
            }
        }
    }

    inspectingAccount?.let { target ->
        AdminCancellationLogsDialog(
            account = target,
            logs = selectedAccountLogs,
            onDismiss = {
                inspectingAccount = null
                vm.selectFlaggedAccountForLogs(null)
            }
        )
    }

    suspendConfirmAccount?.let { target ->
        AlertDialog(
            onDismissRequest = { suspendConfirmAccount = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.GppBad,
                        contentDescription = "Permanent suspension warning",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text("Permanently Suspend Account?", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    "Suspend ${target.fullName} (@${target.username})? They will be blocked from placing any orders and Cash on Delivery will remain disabled until manually unblocked by Admin."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        suspendConfirmAccount = null
                        vm.adminPermanentlySuspendUser(target)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_permanent_suspend_button")
                ) {
                    Text("Suspend Permanently")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { suspendConfirmAccount = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AbuseMetricTile(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlighted) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlighted) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AbuseStatusBadge(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(color = containerColor, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun AdminCancellationLogsDialog(
    account: Account,
    logs: List<CancellationLog>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = "Cancellation logs",
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        "Cancellation Logs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${account.fullName} (@${account.username})",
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
                if (logs.isEmpty()) {
                    Text(
                        "No cancellation logs found in accounts/${account.id}/cancellationLogs yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    logs.forEach { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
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
                                        "Order #${log.orderId.takeLast(6)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            log.orderStatusAtCancel.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (log.vendorName.isNotBlank() || log.orderTotal > 0.0) {
                                    Text(
                                        "${log.vendorName.ifBlank { "Store" }} • ${FormatUtils.inr(log.orderTotal)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (log.cancellationFeeAmount > 0.0) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (log.cancellationFeeAmount > 0.0) {
                                                "FEE: ${FormatUtils.inr(log.cancellationFeeAmount)}"
                                            } else {
                                                "FREE (₹0)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (log.cancellationFeeAmount > 0.0) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (log.suspiciousAlertSent) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.error,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "PARTNER ALERTED",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onError,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "Reason: ${log.reason.ifBlank { "Not specified" }}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Cancelled: ${FormatUtils.dateTime(log.timestamp)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("close_cancellation_logs_dialog")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun AdminCancellationFeePolicyCard(
    policy: CancellationFeePolicy,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSavePolicy: (CancellationFeePolicy) -> Unit
) {
    var enabled by remember(policy) { mutableStateOf(policy.enabled) }
    var freeBeforeAccept by remember(policy) { mutableStateOf(policy.freeBeforeVendorAccept) }
    var afterAcceptPct by remember(policy) { mutableStateOf(policy.afterAcceptPercent.toString()) }
    var afterPrepPct by remember(policy) { mutableStateOf(policy.afterPreparingPercent.toString()) }
    var afterReadyPct by remember(policy) { mutableStateOf(policy.afterReadyOrPickedUpPercent.toString()) }
    var minFee by remember(policy) { mutableStateOf(policy.flatMinimumFee.toString()) }
    var maxCap by remember(policy) { mutableStateOf(policy.maxPenaltyCap.toString()) }
    var notifyVendor by remember(policy) { mutableStateOf(policy.notifyVendorOnSuspiciousCancel) }
    var notifyRider by remember(policy) { mutableStateOf(policy.notifyRiderOnSuspiciousCancel) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_cancellation_policy_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        Icons.Rounded.Tune,
                        contentDescription = "Stage-based cancellation fees and alerts",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            "Stage Fees & Partner Alert Policy",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (policy.enabled) {
                                "Accept ${policy.afterAcceptPercent.toInt()}% • Cooking ${policy.afterPreparingPercent.toInt()}% • Ready ${policy.afterReadyOrPickedUpPercent.toInt()}% (Cap ₹${policy.maxPenaltyCap.toInt()})"
                            } else {
                                "Stage-based cancellation fees disabled"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_toggle_cancellation_policy_editor")
                ) {
                    Text(if (expanded) "Hide" else "Configure")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse policy editor" else "Expand policy editor",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (expanded) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Stage-Based Cancellation Fees", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        modifier = Modifier.testTag("policy_switch_enabled")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Free Cancel Before Vendor Accepts", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = freeBeforeAccept,
                        onCheckedChange = { freeBeforeAccept = it },
                        modifier = Modifier.testTag("policy_switch_free_before_accept")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = afterAcceptPct,
                        onValueChange = { afterAcceptPct = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Accept %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("policy_input_accept_pct")
                    )
                    OutlinedTextField(
                        value = afterPrepPct,
                        onValueChange = { afterPrepPct = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Cooking %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("policy_input_prep_pct")
                    )
                    OutlinedTextField(
                        value = afterReadyPct,
                        onValueChange = { afterReadyPct = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("Ready %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("policy_input_ready_pct")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = minFee,
                        onValueChange = { minFee = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                        label = { Text("Min Fee (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("policy_input_min_fee")
                    )
                    OutlinedTextField(
                        value = maxCap,
                        onValueChange = { maxCap = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                        label = { Text("Max Cap (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("policy_input_max_cap")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Alert Vendor on Suspicious Cancel", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = notifyVendor,
                        onCheckedChange = { notifyVendor = it },
                        modifier = Modifier.testTag("policy_switch_notify_vendor")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Alert Rider on Suspicious Cancel", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = notifyRider,
                        onCheckedChange = { notifyRider = it },
                        modifier = Modifier.testTag("policy_switch_notify_rider")
                    )
                }

                Button(
                    onClick = {
                        onSavePolicy(
                            CancellationFeePolicy(
                                enabled = enabled,
                                freeBeforeVendorAccept = freeBeforeAccept,
                                afterAcceptPercent = (afterAcceptPct.toDoubleOrNull() ?: 10.0).coerceIn(0.0, 100.0),
                                afterPreparingPercent = (afterPrepPct.toDoubleOrNull() ?: 50.0).coerceIn(0.0, 100.0),
                                afterReadyOrPickedUpPercent = (afterReadyPct.toDoubleOrNull() ?: 100.0).coerceIn(0.0, 100.0),
                                flatMinimumFee = (minFee.toDoubleOrNull() ?: 20.0).coerceIn(0.0, 500.0),
                                maxPenaltyCap = (maxCap.toDoubleOrNull() ?: 250.0).coerceIn(0.0, 5000.0),
                                notifyVendorOnSuspiciousCancel = notifyVendor,
                                notifyRiderOnSuspiciousCancel = notifyRider
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_save_cancellation_policy_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Stage Fee & Alert Policy")
                }
            }
        }
    }
}
