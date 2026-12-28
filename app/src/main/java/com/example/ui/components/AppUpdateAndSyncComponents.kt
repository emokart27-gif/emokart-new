package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import com.example.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.auth.GoogleSignInButton
import com.example.model.AppReleaseConfig
import com.example.model.AuthorizedReviewAdmin
import com.example.model.SyncBroadcastEvent
import com.example.model.SyncHealthState
import com.example.update.AppUpdateDirective
import com.example.update.PlayUpdateUiState
import com.example.util.FormatUtils

/**
 * Clean M3 blocking maintenance screen triggered remotely via `app_settings/app_release`.
 * Verified Admins bypass this overlay in MainActivity so they can always end maintenance mode.
 */
@Composable
fun MaintenanceBlockingScreen(
    title: String,
    message: String,
    onRetryCheck: () -> Unit,
    onAdminSignInClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("maintenance_blocking_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = "Scheduled Maintenance",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRetryCheck,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("maintenance_retry_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Check Again")
                    }
                    TextButton(
                        onClick = onAdminSignInClick,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("maintenance_admin_portal_button")
                    ) {
                        Text("Admin Console Access")
                    }
                }
            }
        }
    }
}

/**
 * Clean Play-compliant blocking upgrade screen shown when `currentVersionCode < minSupportedVersionCode`
 * or an immediate release is required. Routes exclusively to Google Play In-App Updates / Play Store.
 */
@Composable
fun MandatoryUpdateBlockingScreen(
    directive: AppUpdateDirective.MandatoryImmediateUpdate,
    currentVersionCode: Int,
    onUpdateViaPlay: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("mandatory_update_blocking_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Google Play App Update Required",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = directive.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = directive.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Installed Build: v$currentVersionCode  •  Required: v${directive.minSupportedVersionCode}+",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (directive.releaseNotes.isNotBlank()) {
                                Text(
                                    text = directive.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onUpdateViaPlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("mandatory_play_update_button")
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Update on Google Play")
                    }
                    Text(
                        text = "Updates are verified and delivered securely via Google Play.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Non-blocking M3 banner for Flexible Google Play updates (available, downloading, or ready to install).
 */
@Composable
fun FlexibleUpdateBanner(
    uiState: PlayUpdateUiState,
    onStartFlexibleUpdate: () -> Unit,
    onCompleteFlexibleUpdate: () -> Unit,
    onDismissForSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val directive = uiState.directive
    val showDownloaded = directive is AppUpdateDirective.FlexibleUpdateReadyToInstall
    val showAvailable = directive is AppUpdateDirective.FlexibleUpdateAvailable && !uiState.flexibleDismissedForSession

    AnimatedVisibility(visible = showDownloaded || showAvailable, modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("flexible_play_update_banner")
        ) {
            Column(
                modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (showDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.SystemUpdate,
                        contentDescription = "Google Play update",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (showDownloaded) {
                                "Update Downloaded"
                            } else {
                                (directive as? AppUpdateDirective.FlexibleUpdateAvailable)?.title ?: "Update Available"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (showDownloaded) {
                                "Restart Aaharee to finish installing the Google Play update."
                            } else if (uiState.isDownloadingFlexible) {
                                "Downloading update from Google Play (${(uiState.downloadProgress * 100).toInt()}%)..."
                            } else {
                                (directive as? AppUpdateDirective.FlexibleUpdateAvailable)?.message.orEmpty()
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (!showDownloaded && !uiState.isDownloadingFlexible) {
                        IconButton(
                            onClick = onDismissForSession,
                            modifier = Modifier.testTag("dismiss_flexible_update_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss update banner",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (uiState.isDownloadingFlexible) {
                    LinearProgressIndicator(
                        progress = { uiState.downloadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = if (showDownloaded) onCompleteFlexibleUpdate else onStartFlexibleUpdate,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag(if (showDownloaded) "restart_to_install_update_button" else "start_flexible_update_button")
                        ) {
                            Text(if (showDownloaded) "Restart & Install" else "Update via Play")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Admin Console tab to manage Google Play In-App Update rollout policy, Maintenance Mode,
 * and inspect real-time Two-Way Firestore Sync health & broadcast history.
 */
@Composable
fun AdminAppReleaseAndSyncTab(
    releaseConfig: AppReleaseConfig,
    liveCloudReleaseConfig: AppReleaseConfig = releaseConfig,
    updateUiState: PlayUpdateUiState = PlayUpdateUiState(currentVersionCode = BuildConfig.VERSION_CODE),
    syncHealth: SyncHealthState,
    recentSyncEvents: List<SyncBroadcastEvent>,
    isPlayReviewSession: Boolean = false,
    playReviewEditedCount: Int = 0,
    authorizedReviewAdmins: List<AuthorizedReviewAdmin> = emptyList(),
    onAddAuthorizedReviewAdmin: (email: String, label: String) -> Unit = { _, _ -> },
    onRemoveAuthorizedReviewAdmin: (emailKey: String) -> Unit = {},
    onUpgradeToLiveGoogleAdmin: () -> Unit = {},
    onSyncLiveCloudIntoReview: () -> Unit = {},
    onResetPlayReviewOverrides: () -> Unit = {},
    onSaveReleaseConfig: (AppReleaseConfig) -> Unit,
    onCheckLivePlayUpdate: () -> Unit = {},
    onLaunchPlayUpdate: (Boolean) -> Unit = {},
    onCompleteFlexibleUpdate: () -> Unit = {},
    onOpenPlayStoreListing: (String) -> Unit = {},
    onPreviewUpdateOverlay: (String) -> Unit = {},
    onGoogleAdminSignInStarted: () -> Unit = {},
    onGoogleAdminSignInCancelled: () -> Unit = {}
) {
    var minVersionInput by remember(releaseConfig) { mutableStateOf(releaseConfig.minSupportedVersionCode.toString()) }
    var latestVersionInput by remember(releaseConfig) { mutableStateOf(releaseConfig.latestVersionCode.toString()) }
    var updateMode by remember(releaseConfig) { mutableStateOf(releaseConfig.recommendedUpdateMode.ifBlank { "FLEXIBLE" }) }
    var maintenanceMode by remember(releaseConfig) { mutableStateOf(releaseConfig.maintenanceMode) }
    var playRecoveryEnabled by remember(releaseConfig) { mutableStateOf(releaseConfig.playRecoveryPromptEnabled) }
    var maintenanceTitle by remember(releaseConfig) { mutableStateOf(releaseConfig.maintenanceTitle) }
    var maintenanceMessage by remember(releaseConfig) { mutableStateOf(releaseConfig.maintenanceMessage) }
    var updateTitle by remember(releaseConfig) { mutableStateOf(releaseConfig.updateTitle) }
    var updateMessage by remember(releaseConfig) { mutableStateOf(releaseConfig.updateMessage) }
    var releaseNotes by remember(releaseConfig) { mutableStateOf(releaseConfig.releaseNotes) }
    var packageName by remember(releaseConfig) {
        mutableStateOf(releaseConfig.playStorePackageName.ifBlank { BuildConfig.APPLICATION_ID })
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var reviewerEmailInput by remember { mutableStateOf("") }
    var reviewerLabelInput by remember { mutableStateOf("Google Play Console Reviewer") }
    var reviewerFormError by remember { mutableStateOf<String?>(null) }
    var upgradeGoogleError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(releaseConfig.updatedAt) {
        validationError = null
    }

    val directiveLabel = when (updateUiState.directive) {
        is AppUpdateDirective.UpToDate -> "Up to Date"
        is AppUpdateDirective.MaintenanceBlocking -> "Maintenance Mode Active"
        is AppUpdateDirective.ResumeImmediateUpdateInProgress -> "Immediate Update Resuming"
        is AppUpdateDirective.FlexibleUpdateReadyToInstall -> "Flexible Update Downloaded (Ready to Install)"
        is AppUpdateDirective.MandatoryImmediateUpdate -> "Mandatory Update Required"
        is AppUpdateDirective.FlexibleUpdateAvailable -> "Flexible Update Available"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Live Play Store & Cloud Update Check (Unrestricted for Admin & Play Console Review Team)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "Live Google Play Update Check",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                "Live Google Play & Cloud Update Check",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Available with full access for Admins & Play Console Review Team.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SyncMetricPill(
                            label = "Installed",
                            value = "v${updateUiState.currentVersionCode}",
                            modifier = Modifier.weight(1f)
                        )
                        SyncMetricPill(
                            label = "Live Cloud",
                            value = "v${liveCloudReleaseConfig.latestVersionCode} (${liveCloudReleaseConfig.recommendedUpdateMode})",
                            modifier = Modifier.weight(1f)
                        )
                        SyncMetricPill(
                            label = "Play Store",
                            value = if (updateUiState.playAvailableVersionCode > 0) "v${updateUiState.playAvailableVersionCode}" else "Checked",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Live Status: $directiveLabel • Cloud Min: v${liveCloudReleaseConfig.minSupportedVersionCode} • Maintenance: ${if (liveCloudReleaseConfig.maintenanceMode) "ON" else "OFF"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCheckLivePlayUpdate,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_check_live_update_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Check Live Update")
                        }
                        if (updateUiState.directive is AppUpdateDirective.FlexibleUpdateReadyToInstall) {
                            Button(
                                onClick = onCompleteFlexibleUpdate,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_complete_flexible_update_button")
                            ) {
                                Text("Restart & Install")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val forceImmediate = updateMode == "IMMEDIATE" ||
                                        updateUiState.directive is AppUpdateDirective.MandatoryImmediateUpdate
                                    onLaunchPlayUpdate(forceImmediate)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_launch_play_update_button")
                            ) {
                                Text("Run Play Update")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onOpenPlayStoreListing(
                                packageName.trim().ifBlank { BuildConfig.APPLICATION_ID }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_open_play_store_button")
                    ) {
                        Text("Open Official Google Play Listing")
                    }

                    HorizontalDivider()
                    Text(
                        "Test & Preview Update Screens (1-Tap Review)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPreviewUpdateOverlay("FLEXIBLE") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_preview_flexible_button")
                        ) {
                            Text("Flexible", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onPreviewUpdateOverlay("MANDATORY") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_preview_mandatory_button")
                        ) {
                            Text("Immediate", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onPreviewUpdateOverlay("MAINTENANCE") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_preview_maintenance_button")
                        ) {
                            Text("Maintenance", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 0b. Google Play Console Review Team — Live Cloud Sync Access (Play Policy Compliant)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Google Play Console Review Live Cloud Sync",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                "Google Play Review Team • Live Cloud Sync",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (isPlayReviewSession) {
                                    "Live App Sync active ($playReviewEditedCount updated section${if (playReviewEditedCount == 1) "" else "s"}) • Sign in with Google for multi-device Cloud writes."
                                } else {
                                    "Authorize a Play Console review Google email for full live two-way Firestore sync."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isPlayReviewSession) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Live App Sync Active: Changes made here (Packaging Charges, Delivery Fees, Banners, Categories, Products, Vendors, Coupons, Release Policy) immediately reflect across Customer, Vendor, and Partner screens on this device even after exiting Admin. Sign in below with an authorized Google account to broadcast changes to all other devices via Cloud Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = onSyncLiveCloudIntoReview,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("play_review_sync_live_cloud_button")
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sync Live Cloud Settings Now")
                        }
                        if (playReviewEditedCount > 0) {
                            OutlinedButton(
                                onClick = onResetPlayReviewOverrides,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("play_review_reset_overrides_button")
                            ) {
                                Text("Reset $playReviewEditedCount Local Review Override${if (playReviewEditedCount == 1) "" else "s"} to Cloud")
                            }
                        }
                        GoogleSignInButton(
                            onClickStarted = {
                                upgradeGoogleError = null
                                onGoogleAdminSignInStarted()
                            },
                            onAuthSuccess = {
                                upgradeGoogleError = null
                                onUpgradeToLiveGoogleAdmin()
                            },
                            onAuthError = { err ->
                                onGoogleAdminSignInCancelled()
                                upgradeGoogleError = err
                            },
                            onAuthCancelled = {
                                onGoogleAdminSignInCancelled()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("play_review_upgrade_google_sync_button")
                        )
                        upgradeGoogleError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Text(
                            "Add the Google test account entered in Google Play Console (App content → App access). Authorized reviewers get live two-way Cloud Firestore sync across orders, catalog, fees, release policy & updates, while private payment gateway secrets and Primary Admin credentials remain strictly protected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = reviewerEmailInput,
                            onValueChange = {
                                reviewerEmailInput = it.trim().take(160)
                                reviewerFormError = null
                            },
                            label = { Text("Play Reviewer Google Email") },
                            placeholder = { Text("reviewer@example.com") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_play_reviewer_email_input")
                        )
                        OutlinedTextField(
                            value = reviewerLabelInput,
                            onValueChange = { reviewerLabelInput = it.take(120) },
                            label = { Text("Reviewer Label") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_play_reviewer_label_input")
                        )
                        reviewerFormError?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Button(
                            onClick = {
                                val normalized = reviewerEmailInput.trim().lowercase()
                                val emailRegex = Regex("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$")
                                if (!emailRegex.matches(normalized)) {
                                    reviewerFormError = "Enter a valid Google account email address."
                                } else {
                                    reviewerFormError = null
                                    onAddAuthorizedReviewAdmin(
                                        normalized,
                                        reviewerLabelInput.trim().ifBlank { "Google Play Console Reviewer" }
                                    )
                                    reviewerEmailInput = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_add_play_reviewer_button")
                        ) {
                            Text("Authorize Play Reviewer for Live Sync")
                        }

                        HorizontalDivider()
                        Text(
                            "Authorized Play Review Accounts (${authorizedReviewAdmins.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (authorizedReviewAdmins.isEmpty()) {
                            Text(
                                "No temporary Play Console reviewer Google emails added yet. Add one above before submitting to Play Console App Access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                authorizedReviewAdmins.forEach { reviewer ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = reviewer.email,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "${reviewer.label} • Added by ${reviewer.addedByEmail.ifBlank { "Primary Admin" }}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRemoveAuthorizedReviewAdmin(reviewer.id.ifBlank { reviewer.email }) },
                                                modifier = Modifier.testTag("admin_revoke_play_reviewer_${reviewer.email}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Revoke Play reviewer ${reviewer.email}",
                                                    tint = MaterialTheme.colorScheme.error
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

        // 1. Live Two-Way Sync Health Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (syncHealth.pendingOfflineWrites > 0) Icons.Rounded.CloudSync else Icons.Rounded.CloudDone,
                            contentDescription = "Real-Time Sync Status",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Two-Way Real-Time Sync Health", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Installed Build: v${BuildConfig.VERSION_CODE} (${BuildConfig.VERSION_NAME}) • Revision #${releaseConfig.catalogRevision}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SyncMetricPill(
                            label = "Offline Cache",
                            value = if (syncHealth.isOfflinePersistenceEnabled) "Active" else "Off",
                            modifier = Modifier.weight(1f)
                        )
                        SyncMetricPill(
                            label = "Pending Writes",
                            value = syncHealth.pendingOfflineWrites.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        SyncMetricPill(
                            label = "Retries",
                            value = syncHealth.retryCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (syncHealth.lastBroadcastSummary.isNotBlank()) {
                        Text(
                            "Last Broadcast: ${syncHealth.lastBroadcastSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!syncHealth.lastErrorMessage.isNullOrBlank()) {
                        Text(
                            "Last Sync Notice: ${syncHealth.lastErrorMessage}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // 2. Play Console Version & Maintenance Policy Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Play Console App Version & Maintenance Control",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Prompts all installed devices via official Google Play In-App Updates (Flexible / Immediate) or Play App Signing recovery — never external APKs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = minVersionInput,
                            onValueChange = { minVersionInput = it.filter(Char::isDigit).take(9) },
                            label = { Text("Min Supported Code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_min_version_input")
                        )
                        OutlinedTextField(
                            value = latestVersionInput,
                            onValueChange = { latestVersionInput = it.filter(Char::isDigit).take(9) },
                            label = { Text("Latest Version Code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_latest_version_input")
                        )
                    }

                    Text("Recommended Play Update Mode", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("FLEXIBLE", "IMMEDIATE", "NONE").forEach { mode ->
                            FilterChip(
                                selected = updateMode == mode,
                                onClick = { updateMode = mode },
                                label = { Text(mode) },
                                modifier = Modifier.testTag("admin_update_mode_${mode.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance Mode (Non-Admin Users)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Displays maintenance screen on customer/vendor/partner devices immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = maintenanceMode,
                            onCheckedChange = { maintenanceMode = it },
                            modifier = Modifier.testTag("admin_maintenance_mode_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Play App Signing Legacy Recovery Prompt", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Prompts older AAB/Play-signed builds below Latest Version Code to update on Play.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = playRecoveryEnabled,
                            onCheckedChange = { playRecoveryEnabled = it },
                            modifier = Modifier.testTag("admin_play_recovery_switch")
                        )
                    }

                    OutlinedTextField(
                        value = updateTitle,
                        onValueChange = { updateTitle = it.take(100) },
                        label = { Text("Update Prompt Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = updateMessage,
                        onValueChange = { updateMessage = it.take(400) },
                        label = { Text("Update Prompt Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = releaseNotes,
                        onValueChange = { releaseNotes = it.take(500) },
                        label = { Text("Release Notes (Optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maintenanceTitle,
                        onValueChange = { maintenanceTitle = it.take(100) },
                        label = { Text("Maintenance Screen Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maintenanceMessage,
                        onValueChange = { maintenanceMessage = it.take(400) },
                        label = { Text("Maintenance Screen Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = packageName,
                        onValueChange = { packageName = it.trim().take(120) },
                        label = { Text("Google Play Package ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    validationError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    Button(
                        onClick = {
                            val minCode = minVersionInput.toIntOrNull()
                            val latestCode = latestVersionInput.toIntOrNull()
                            if (minCode == null || minCode < 1) {
                                validationError = "Min Supported Version Code must be at least 1."
                            } else if (latestCode == null || latestCode < minCode) {
                                validationError = "Latest Version Code must be greater than or equal to Min Supported Version Code."
                            } else {
                                validationError = null
                                onSaveReleaseConfig(
                                    releaseConfig.copy(
                                        minSupportedVersionCode = minCode,
                                        latestVersionCode = latestCode,
                                        recommendedUpdateMode = updateMode,
                                        maintenanceMode = maintenanceMode,
                                        playRecoveryPromptEnabled = playRecoveryEnabled,
                                        maintenanceTitle = maintenanceTitle.trim(),
                                        maintenanceMessage = maintenanceMessage.trim(),
                                        updateTitle = updateTitle.trim(),
                                        updateMessage = updateMessage.trim(),
                                        releaseNotes = releaseNotes.trim(),
                                        playStorePackageName = packageName.trim().ifBlank { BuildConfig.APPLICATION_ID }
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_release_config_button")
                    ) {
                        Text("Broadcast Release Policy to All Devices")
                    }
                }
            }
        }

        // 3. Recent Two-Way Sync Broadcast Feed
        item {
            Text(
                "Recent Two-Way Sync Broadcasts (${recentSyncEvents.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (recentSyncEvents.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        "No recent sync broadcasts yet. Admin settings changes and user mutations appear here in real time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                recentSyncEvents.take(20),
                key = { idx, evt -> "${evt.id.ifBlank { evt.idempotencyKey }}_$idx" }
            ) { _, evt ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${evt.scope} • ${evt.eventType}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                FormatUtils.dateTime(evt.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(evt.summary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Role: ${evt.actorRole} • Entity: ${evt.entityType} • Key: ${evt.idempotencyKey.take(20)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Local Device Sync Logs (Debug Telemetry)
        if (syncHealth.recentLogs.isNotEmpty()) {
            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                Text(
                    "Local Device Sync Telemetry (${syncHealth.recentLogs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(syncHealth.recentLogs.take(12)) { log ->
                Text(
                    "[${log.direction}][${log.status}] ${log.tag}: ${log.message}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (log.status == "ERROR") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SyncMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
