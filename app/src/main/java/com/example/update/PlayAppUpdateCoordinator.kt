package com.example.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.example.model.AppReleaseConfig
import com.example.sync.FirestoreSyncManager
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

/**
 * Play Console Policy-Compliant In-App Update Coordinator.
 *
 * - Uses ONLY Google Play Core In-App Updates (Flexible & Immediate) and official Google Play Store
 *   listing intents (for legacy Play App Signing / AAB recovery prompts).
 * - NEVER downloads APKs, sideloads binaries, or performs dynamic code loading (DCL).
 */
class PlayAppUpdateCoordinator(
    private val context: Context
) {
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context.applicationContext)

    @Volatile
    private var latestPlayInfo: AppUpdateInfo? = null

    @Volatile
    private var latestRemoteConfig: AppReleaseConfig = AppReleaseConfig()

    @Volatile
    private var listenerRegistered = false

    private val _uiState = MutableStateFlow(PlayUpdateUiState(currentVersionCode = BuildConfig.VERSION_CODE))
    val uiState: StateFlow<PlayUpdateUiState> = _uiState.asStateFlow()

    private val installStateListener = InstallStateUpdatedListener { state ->
        val status = state.installStatus()
        val downloaded = state.bytesDownloaded().coerceAtLeast(0L)
        val total = state.totalBytesToDownload().coerceAtLeast(0L)
        val progress = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

        when (status) {
            InstallStatus.DOWNLOADING -> {
                _uiState.update {
                    it.copy(
                        isDownloadingFlexible = true,
                        downloadProgress = progress
                    )
                }
            }
            InstallStatus.DOWNLOADED -> {
                FirestoreSyncManager.logSync(
                    tag = "PLAY_UPDATE",
                    direction = "PLAY_UPDATE",
                    status = "OK",
                    message = "Flexible Play update downloaded and ready to install."
                )
                _uiState.update {
                    it.copy(
                        isDownloadingFlexible = false,
                        downloadProgress = 1f,
                        directive = AppUpdateDirective.FlexibleUpdateReadyToInstall
                    )
                }
            }
            InstallStatus.FAILED, InstallStatus.CANCELED -> {
                FirestoreSyncManager.logSync(
                    tag = "PLAY_UPDATE",
                    direction = "PLAY_UPDATE",
                    status = "ERROR",
                    message = "Play flexible update status=$status"
                )
                _uiState.update {
                    it.copy(isDownloadingFlexible = false, downloadProgress = 0f)
                }
                recomputeDirective()
            }
            InstallStatus.INSTALLED -> {
                _uiState.update {
                    it.copy(
                        isDownloadingFlexible = false,
                        downloadProgress = 1f,
                        directive = AppUpdateDirective.UpToDate
                    )
                }
            }
            else -> Unit
        }
    }

    fun startListening() {
        if (!listenerRegistered) {
            runCatching {
                appUpdateManager.registerListener(installStateListener)
                listenerRegistered = true
            }
        }
    }

    fun stopListening() {
        if (listenerRegistered) {
            runCatching {
                appUpdateManager.unregisterListener(installStateListener)
            }
            listenerRegistered = false
        }
    }

    fun onRemoteReleaseConfigUpdated(remoteConfig: AppReleaseConfig) {
        latestRemoteConfig = remoteConfig
        recomputeDirective()
        refreshFromPlayStore()
    }

    /**
     * Checks Google Play for available updates, stalled immediate updates, or already-downloaded
     * flexible updates waiting for app restart. Safe no-op on non-Play/emulator builds.
     */
    fun refreshFromPlayStore() {
        runCatching {
            appUpdateManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    latestPlayInfo = info
                    recomputeDirective()
                }
                .addOnFailureListener { err ->
                    // Expected on local emulators or sideloaded debug builds without Play Store metadata.
                    FirestoreSyncManager.logSync(
                        tag = "PLAY_UPDATE_CHECK",
                        direction = "PLAY_UPDATE",
                        status = "OK",
                        message = "Play store check deferred (${err.javaClass.simpleName}); remote config policy active."
                    )
                    recomputeDirective()
                }
        }
    }

    fun launchUpdateFlow(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        forceImmediate: Boolean
    ): Boolean {
        val info = latestPlayInfo
        val targetType = if (forceImmediate) AppUpdateType.IMMEDIATE else AppUpdateType.FLEXIBLE
        if (info != null &&
            (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) &&
            info.isUpdateTypeAllowed(targetType)
        ) {
            return runCatching {
                appUpdateManager.startUpdateFlowForResult(
                    info,
                    launcher,
                    AppUpdateOptions.newBuilder(targetType).build()
                )
            }.onFailure { err ->
                FirestoreSyncManager.logSync(
                    tag = "PLAY_FLOW_ERR",
                    direction = "PLAY_UPDATE",
                    status = "ERROR",
                    message = "Unable to launch Play update sheet (${err.javaClass.simpleName})"
                )
            }.getOrDefault(false)
        }
        // Play App Signing / legacy AAB recovery fallback: open official Google Play listing directly.
        openOfficialPlayStoreListing(
            context = context,
            packageName = latestRemoteConfig.playStorePackageName.ifBlank { context.packageName }
        )
        return true
    }

    fun completeFlexibleUpdate() {
        runCatching {
            appUpdateManager.completeUpdate()
        }.onFailure { err ->
            FirestoreSyncManager.logSync(
                tag = "PLAY_COMPLETE_ERR",
                direction = "PLAY_UPDATE",
                status = "ERROR",
                message = "completeUpdate failed (${err.javaClass.simpleName})"
            )
        }
    }

    fun dismissFlexiblePromptForSession() {
        _uiState.update { it.copy(flexibleDismissedForSession = true) }
    }

    private fun recomputeDirective() {
        val info = latestPlayInfo
        val playAvailability = info?.updateAvailability() ?: UpdateAvailability.UNKNOWN
        val playInstallStatus = info?.installStatus() ?: InstallStatus.UNKNOWN
        val directive = evaluateUpdateDirective(
            currentVersionCode = BuildConfig.VERSION_CODE,
            remoteConfig = latestRemoteConfig,
            playAvailableVersionCode = info?.availableVersionCode() ?: 0,
            playUpdateAvailable = playAvailability == UpdateAvailability.UPDATE_AVAILABLE,
            playImmediateAllowed = info?.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) == true,
            playFlexibleAllowed = info?.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) == true,
            playUpdateInProgress = playAvailability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS,
            playUpdateDownloaded = playInstallStatus == InstallStatus.DOWNLOADED
        )
        _uiState.update {
            it.copy(
                currentVersionCode = BuildConfig.VERSION_CODE,
                remoteConfig = latestRemoteConfig,
                playAvailableVersionCode = info?.availableVersionCode() ?: 0,
                directive = directive
            )
        }
    }

    companion object {
        /**
         * Opens ONLY the official Google Play Store listing for this package.
         * Never opens third-party download URLs or APK links.
         */
        fun openOfficialPlayStoreListing(context: Context, packageName: String) {
            val cleanPkg = packageName.trim().ifBlank { context.packageName }
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                "market://details?id=$cleanPkg".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                val webPlayIntent = Intent(
                    Intent.ACTION_VIEW,
                    "https://play.google.com/store/apps/details?id=$cleanPkg".toUri()
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(webPlayIntent) }
            }
        }

        /**
         * Pure, deterministic update policy evaluator combining Play Store update metadata
         * with Admin-controlled Firestore `app_settings/app_release`.
         */
        fun evaluateUpdateDirective(
            currentVersionCode: Int,
            remoteConfig: AppReleaseConfig,
            playAvailableVersionCode: Int,
            playUpdateAvailable: Boolean,
            playImmediateAllowed: Boolean,
            playFlexibleAllowed: Boolean,
            playUpdateInProgress: Boolean,
            playUpdateDownloaded: Boolean
        ): AppUpdateDirective {
            if (remoteConfig.maintenanceMode) {
                return AppUpdateDirective.MaintenanceBlocking(
                    title = remoteConfig.maintenanceTitle.ifBlank { "Scheduled Maintenance" },
                    message = remoteConfig.maintenanceMessage.ifBlank {
                        "EmoKart is undergoing scheduled maintenance. Please check back shortly."
                    }
                )
            }

            if (playUpdateDownloaded) {
                return AppUpdateDirective.FlexibleUpdateReadyToInstall
            }

            if (playUpdateInProgress) {
                return AppUpdateDirective.ResumeImmediateUpdateInProgress
            }

            val safePackage = remoteConfig.playStorePackageName.trim().ifBlank { "com.aistudio.emokart.xkqtzm" }
            val highestKnownVersion = maxOf(remoteConfig.latestVersionCode, playAvailableVersionCode)
            val mode = remoteConfig.recommendedUpdateMode.trim().uppercase(Locale.US)

            // 1. Hard minimum supported version -> Mandatory Immediate Update (blocks app until updated via Play)
            val belowMinimum = currentVersionCode < remoteConfig.minSupportedVersionCode
            val remoteImmediateNewer = mode == "IMMEDIATE" && highestKnownVersion > currentVersionCode
            if (belowMinimum || remoteImmediateNewer) {
                return AppUpdateDirective.MandatoryImmediateUpdate(
                    title = remoteConfig.updateTitle.ifBlank { "Update Required" },
                    message = remoteConfig.updateMessage.ifBlank {
                        "Please update EmoKart from Google Play to continue using the latest features and security fixes."
                    },
                    minSupportedVersionCode = remoteConfig.minSupportedVersionCode,
                    latestVersionCode = maxOf(highestKnownVersion, remoteConfig.minSupportedVersionCode),
                    releaseNotes = remoteConfig.releaseNotes,
                    canLaunchPlayImmediate = playUpdateAvailable && playImmediateAllowed,
                    playStorePackageName = safePackage
                )
            }

            // 2. Newer version available (via Play Store OR Play App Signing recovery config) -> Flexible prompt
            val hasNewerPlayBuild = playUpdateAvailable && playFlexibleAllowed
            val hasRemoteRecoveryNewer = remoteConfig.playRecoveryPromptEnabled &&
                remoteConfig.latestVersionCode > currentVersionCode
            if (mode != "NONE" && (hasNewerPlayBuild || hasRemoteRecoveryNewer)) {
                return AppUpdateDirective.FlexibleUpdateAvailable(
                    title = remoteConfig.updateTitle.ifBlank { "Update Available on Google Play" },
                    message = remoteConfig.updateMessage.ifBlank {
                        "A newer version of EmoKart is ready on Google Play."
                    },
                    latestVersionCode = maxOf(highestKnownVersion, currentVersionCode + 1),
                    releaseNotes = remoteConfig.releaseNotes,
                    canLaunchPlayFlexible = hasNewerPlayBuild,
                    playStorePackageName = safePackage
                )
            }

            return AppUpdateDirective.UpToDate
        }
    }
}

data class PlayUpdateUiState(
    val currentVersionCode: Int = 1,
    val playAvailableVersionCode: Int = 0,
    val remoteConfig: AppReleaseConfig = AppReleaseConfig(),
    val directive: AppUpdateDirective = AppUpdateDirective.UpToDate,
    val isDownloadingFlexible: Boolean = false,
    val downloadProgress: Float = 0f,
    val flexibleDismissedForSession: Boolean = false
)

sealed interface AppUpdateDirective {
    data object UpToDate : AppUpdateDirective

    data class MaintenanceBlocking(
        val title: String,
        val message: String
    ) : AppUpdateDirective

    data object ResumeImmediateUpdateInProgress : AppUpdateDirective

    data object FlexibleUpdateReadyToInstall : AppUpdateDirective

    data class MandatoryImmediateUpdate(
        val title: String,
        val message: String,
        val minSupportedVersionCode: Int,
        val latestVersionCode: Int,
        val releaseNotes: String,
        val canLaunchPlayImmediate: Boolean,
        val playStorePackageName: String
    ) : AppUpdateDirective

    data class FlexibleUpdateAvailable(
        val title: String,
        val message: String,
        val latestVersionCode: Int,
        val releaseNotes: String,
        val canLaunchPlayFlexible: Boolean,
        val playStorePackageName: String
    ) : AppUpdateDirective
}
