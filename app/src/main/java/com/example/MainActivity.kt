package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.data.EmoKartRepository
import com.example.data.UserSessionStore
import com.example.notifications.EmoKartNotificationService
import com.example.ui.components.AahareeSplashOverlay
import com.example.ui.components.FlexibleUpdateBanner
import com.example.ui.components.MaintenanceBlockingScreen
import com.example.ui.components.MandatoryUpdateBlockingScreen
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.isDeviceNetworkOnline
import com.example.ui.components.rememberNetworkOnlineState
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.CustomerPortalScreen
import com.example.ui.screens.LandingPortalScreen
import com.example.ui.screens.PartnerPortalScreen
import com.example.ui.screens.VendorPortalScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.EmoKartTheme
import com.example.ui.theme.resolveUseDarkTheme
import com.example.update.AppUpdateDirective
import com.example.update.PlayAppUpdateCoordinator
import com.example.util.AppStrings
import com.example.util.LocalAppStrings
import com.example.viewmodel.EmoKartViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private val openedNotificationIdState = mutableStateOf<String?>(null)

    private fun captureOpenedNotificationFromIntent(intent: Intent?) {
        val openedId = intent?.getStringExtra(EmoKartNotificationService.EXTRA_OPEN_NOTIFICATION_ID)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        if (openedId != null) {
            openedNotificationIdState.value = openedId
            intent.removeExtra(EmoKartNotificationService.EXTRA_OPEN_NOTIFICATION_ID)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        enableEdgeToEdge()
        EmoKartNotificationService.ensureChannel(this)
        captureOpenedNotificationFromIntent(intent)
        val initialSessionStore = UserSessionStore(applicationContext)
        val initialThemeMode = initialSessionStore.loadThemeMode()
        setContent {
            var activeThemeMode by remember { mutableStateOf(initialThemeMode) }
            var showSplash by rememberSaveable { mutableStateOf(true) }
            val useDarkTheme = resolveUseDarkTheme(activeThemeMode)
            val useDarkSystemBars = useDarkTheme || showSplash
            val openedNotificationId by openedNotificationIdState

            DisposableEffect(useDarkSystemBars) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkSystemBars) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.argb(0x80, 0x18, 0x18, 0x1B)
                        )
                    },
                    navigationBarStyle = if (useDarkSystemBars) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.argb(0x80, 0x18, 0x18, 0x1B)
                        )
                    }
                )
                onDispose {}
            }

            EmoKartTheme(themeMode = activeThemeMode, darkTheme = useDarkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppContent(
                        onThemeModeSynced = { activeThemeMode = it },
                        openedNotificationId = openedNotificationId,
                        onOpenedNotificationHandled = { openedNotificationIdState.value = null },
                        isSplashVisible = showSplash
                    )

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(durationMillis = 280))
                    ) {
                        AahareeSplashOverlay(
                            onFinish = { showSplash = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureOpenedNotificationFromIntent(intent)
    }
}

@Composable
private fun AppContent(
    onThemeModeSynced: (AppThemeMode) -> Unit,
    openedNotificationId: String?,
    onOpenedNotificationHandled: () -> Unit,
    isSplashVisible: Boolean
) {
    val context = LocalContext.current

    // Google Auth state is observed strictly for Admin sessions; regular users operate without Google Auth.
    val authUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val adminGoogleUid = authUser?.uid ?: ""
    val keyId = adminGoogleUid.ifBlank { "user_portal" }
    // Hoisted above key(keyId) so completing Admin Google Sign-In immediately unlocks Live Cloud Admin
    // even when Firebase auth state transitions from "" -> uid and recreates the keyed ViewModel.
    var pendingGoogleAdminUnlock by remember { mutableStateOf(false) }

    key(keyId) {
        val factory = remember(keyId) {
            viewModelFactory {
                initializer {
                    val appContext = this[APPLICATION_KEY] ?: context.applicationContext
                    val databaseId = appContext.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    EmoKartViewModel(
                        repository = EmoKartRepository(db),
                        firebaseAuthUid = adminGoogleUid,
                        sessionStore = UserSessionStore(appContext)
                    )
                }
            }
        }
        val vm: EmoKartViewModel = viewModel(key = keyId, factory = factory)
        val activeSessionUid by vm.activeSessionUid.collectAsStateWithLifecycle()
        val vmThemeMode by vm.themeMode.collectAsStateWithLifecycle()

        LaunchedEffect(adminGoogleUid, pendingGoogleAdminUnlock) {
            if (pendingGoogleAdminUnlock && adminGoogleUid.isNotBlank()) {
                pendingGoogleAdminUnlock = false
                vm.loginAdminWithGoogle()
            }
        }

        LaunchedEffect(vmThemeMode) {
            onThemeModeSynced(vmThemeMode)
        }

        val notifLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { _ -> }
        var showNotifRationale by remember(activeSessionUid) { mutableStateOf(false) }
        var notifPromptedForSession by remember(activeSessionUid) { mutableStateOf(false) }

        LaunchedEffect(activeSessionUid) {
            if (activeSessionUid.isNotBlank() &&
                !notifPromptedForSession &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notifPromptedForSession = true
                    showNotifRationale = true
                }
            }
        }

        if (showNotifRationale && !isSplashVisible && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            AlertDialog(
                onDismissRequest = { showNotifRationale = false },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = { Text("Enable Order & Delivery Alerts") },
                text = {
                    Text(
                        "Aaharee uses notifications to alert you about live order acceptance, food preparation, delivery arrival OTPs, and important account updates. You can still browse and order normally if you decline."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showNotifRationale = false
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    ) {
                        Text("Allow Notifications")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNotifRationale = false }) {
                        Text("Not Now")
                    }
                }
            )
        }

        // Strictly separate historical Inbox (vm.myNotifications) from live popup/OS triggers (vm.liveNotificationAlerts).
        // Historical DB records are NEVER replayed on app launch or listener attach.
        val notifications by vm.myNotifications.collectAsStateWithLifecycle()
        val customerOrders by vm.customerOrders.collectAsStateWithLifecycle()
        val appReleaseConfig by vm.appReleaseConfig.collectAsStateWithLifecycle()
        val lifecycleOwner = LocalLifecycleOwner.current

        // Play Console policy-compliant In-App Updates coordinator (Flexible + Immediate + Play Store recovery)
        val updateCoordinator = remember(context) { PlayAppUpdateCoordinator(context) }
        val updateUiState by updateCoordinator.uiState.collectAsStateWithLifecycle()
        val playUpdateLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartIntentSenderForResult()
        ) {
            updateCoordinator.refreshFromPlayStore()
        }

        LaunchedEffect(appReleaseConfig) {
            updateCoordinator.onRemoteReleaseConfigUpdated(appReleaseConfig)
        }

        LaunchedEffect(updateUiState.directive) {
            if (updateUiState.directive is AppUpdateDirective.ResumeImmediateUpdateInProgress) {
                updateCoordinator.launchUpdateFlow(playUpdateLauncher, forceImmediate = true)
            }
        }

        // 1. Live-only OS notification emitter (SharedFlow with replay = 0, pre-validated by NotificationPopupGuard)
        LaunchedEffect(vm, activeSessionUid) {
            if (activeSessionUid.isBlank()) return@LaunchedEffect
            vm.liveNotificationAlerts.collect { alert ->
                EmoKartNotificationService.showLiveOrderAlert(
                    context = context,
                    alert = alert
                )
            }
        }

        // 2. Clear OS tray banners whenever a user logs out or switches accounts
        var previousNotifSessionUid by remember { mutableStateOf("") }
        LaunchedEffect(activeSessionUid) {
            if (previousNotifSessionUid.isNotBlank() && previousNotifSessionUid != activeSessionUid) {
                EmoKartNotificationService.clearAllForSessionReset(context)
            }
            previousNotifSessionUid = activeSessionUid
        }

        // 3. Mark notification read + cancel its OS banner when user opens the app by tapping a notification
        LaunchedEffect(openedNotificationId, activeSessionUid) {
            val tappedId = openedNotificationId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
            if (activeSessionUid.isNotBlank()) {
                val matched = notifications.firstOrNull { it.id == tappedId }
                vm.markNotificationRead(tappedId)
                EmoKartNotificationService.cancelNotificationFor(
                    context = context,
                    notificationId = tappedId,
                    orderId = matched?.orderId.orEmpty(),
                    collapseKey = matched?.collapseKey.orEmpty()
                )
                onOpenedNotificationHandled()
            }
        }

        // 4. Reconcile stale OS tray banners against active orders & inbox state on open/resume
        LaunchedEffect(activeSessionUid, customerOrders, notifications) {
            if (activeSessionUid.isNotBlank()) {
                EmoKartNotificationService.reconcileTrayOnAppOpen(
                    context = context,
                    activeOrders = customerOrders,
                    inboxNotifications = notifications
                )
            }
        }

        // 5. Persist lastSessionTimestamp on backgrounding, manage Play update listener, and reconcile tray on resume
        DisposableEffect(lifecycleOwner, vm, activeSessionUid, updateCoordinator) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> updateCoordinator.startListening()
                    Lifecycle.Event.ON_STOP -> {
                        updateCoordinator.stopListening()
                        vm.recordNotificationSessionCheckpoint()
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        updateCoordinator.refreshFromPlayStore()
                        if (activeSessionUid.isNotBlank()) {
                            EmoKartNotificationService.reconcileTrayOnAppOpen(
                                context = context,
                                activeOrders = vm.customerOrders.value,
                                inboxNotifications = vm.myNotifications.value
                            )
                        }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                updateCoordinator.stopListening()
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        val banner by vm.banner.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }
        var bannerIsError by remember { mutableStateOf(false) }

        LaunchedEffect(banner) {
            val b = banner ?: return@LaunchedEffect
            bannerIsError = b.isError
            snackbarHostState.showSnackbar(
                message = b.message,
                duration = SnackbarDuration.Short
            )
            vm.clearBanner()
        }

        val isAdminSession by vm.isAdminSession.collectAsStateWithLifecycle()
        val activeAccount by vm.activeAccount.collectAsStateWithLifecycle()
        val showAuthPortal by vm.showAuthPortal.collectAsStateWithLifecycle()
        val myAccounts by vm.myAccounts.collectAsStateWithLifecycle()
        val currentPin by vm.selectedPinCode.collectAsStateWithLifecycle()
        val currentLocality by vm.selectedLocality.collectAsStateWithLifecycle()
        val hasValidatedPin by vm.hasValidatedPin.collectAsStateWithLifecycle()
        val serviceableVendors by vm.serviceableVendors.collectAsStateWithLifecycle()
        val approvedVendors by vm.approvedVendors.collectAsStateWithLifecycle()
        val legalSettings by vm.legalSettings.collectAsStateWithLifecycle()
        val preferredLanguage by vm.preferredLanguage.collectAsStateWithLifecycle()
        val isNetworkOnline by rememberNetworkOnlineState()

        var adminPreviewMode by remember(isAdminSession) { mutableStateOf("NONE") }

        CompositionLocalProvider(LocalAppStrings provides AppStrings.forCode(preferredLanguage)) {
            Box(modifier = Modifier.fillMaxSize()) {
                val directive = updateUiState.directive
                when {
                    isAdminSession && adminPreviewMode == "MAINTENANCE" -> {
                        BackHandler { adminPreviewMode = "NONE" }
                        MaintenanceBlockingScreen(
                            title = appReleaseConfig.maintenanceTitle.ifBlank { "Scheduled Maintenance" },
                            message = appReleaseConfig.maintenanceMessage.ifBlank {
                                "Aaharee is undergoing scheduled maintenance. Please check back shortly."
                            },
                            onRetryCheck = {
                                updateCoordinator.refreshFromPlayStore()
                                vm.syncLiveReleaseFromCloud()
                            },
                            onAdminSignInClick = { adminPreviewMode = "NONE" }
                        )
                    }
                    isAdminSession && adminPreviewMode == "MANDATORY" -> {
                        BackHandler { adminPreviewMode = "NONE" }
                        Box(modifier = Modifier.fillMaxSize()) {
                            MandatoryUpdateBlockingScreen(
                                directive = AppUpdateDirective.MandatoryImmediateUpdate(
                                    title = appReleaseConfig.updateTitle.ifBlank { "Update Required" },
                                    message = appReleaseConfig.updateMessage.ifBlank {
                                        "Please update Aaharee from Google Play to continue."
                                    },
                                    minSupportedVersionCode = maxOf(appReleaseConfig.minSupportedVersionCode, updateUiState.currentVersionCode + 1),
                                    latestVersionCode = maxOf(appReleaseConfig.latestVersionCode, updateUiState.currentVersionCode + 1),
                                    releaseNotes = appReleaseConfig.releaseNotes,
                                    canLaunchPlayImmediate = false,
                                    playStorePackageName = appReleaseConfig.playStorePackageName
                                ),
                                currentVersionCode = updateUiState.currentVersionCode,
                                onUpdateViaPlay = {
                                    updateCoordinator.launchUpdateFlow(playUpdateLauncher, forceImmediate = true)
                                }
                            )
                            TextButton(
                                onClick = { adminPreviewMode = "NONE" },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .safeDrawingPadding()
                                    .padding(12.dp)
                            ) {
                                Text("Exit Preview")
                            }
                        }
                    }
                    directive is AppUpdateDirective.MaintenanceBlocking && !isAdminSession && !showAuthPortal -> {
                        MaintenanceBlockingScreen(
                            title = directive.title,
                            message = directive.message,
                            onRetryCheck = { updateCoordinator.refreshFromPlayStore() },
                            onAdminSignInClick = { vm.openAuthPortal(true) }
                        )
                    }
                    directive is AppUpdateDirective.MandatoryImmediateUpdate && !isAdminSession -> {
                        MandatoryUpdateBlockingScreen(
                            directive = directive,
                            currentVersionCode = updateUiState.currentVersionCode,
                            onUpdateViaPlay = {
                                updateCoordinator.launchUpdateFlow(playUpdateLauncher, forceImmediate = true)
                            }
                        )
                    }
                            else -> {
                                val currentAccount = activeAccount
                                when {
                                    isAdminSession -> AdminPortalScreen(
                                        vm = vm,
                                        updateUiState = updateUiState,
                                        onCheckLivePlayUpdate = {
                                            updateCoordinator.refreshFromPlayStore()
                                            vm.syncLiveReleaseFromCloud()
                                        },
                                        onLaunchPlayUpdate = { forceImmediate ->
                                            updateCoordinator.launchUpdateFlow(playUpdateLauncher, forceImmediate = forceImmediate)
                                        },
                                        onCompleteFlexibleUpdate = { updateCoordinator.completeFlexibleUpdate() },
                                        onOpenPlayStoreListing = { pkg ->
                                            PlayAppUpdateCoordinator.openOfficialPlayStoreListing(context, pkg)
                                        },
                                        onPreviewUpdateOverlay = { mode ->
                                            adminPreviewMode = mode
                                        },
                                        onGoogleAdminSignInStarted = { pendingGoogleAdminUnlock = true },
                                        onGoogleAdminSignInCancelled = { pendingGoogleAdminUnlock = false }
                                    )
                                    currentAccount?.role == "CUSTOMER" -> CustomerPortalScreen(
                                        vm = vm,
                                        account = currentAccount,
                                        onGoogleAdminSignInStarted = { pendingGoogleAdminUnlock = true },
                                        onGoogleAdminSignInCancelled = { pendingGoogleAdminUnlock = false }
                                    )
                                    currentAccount?.role == "VENDOR" -> VendorPortalScreen(vm = vm, account = currentAccount)
                                    currentAccount?.role == "PARTNER" -> PartnerPortalScreen(vm = vm, account = currentAccount)
                            showAuthPortal -> {
                                BackHandler { vm.openAuthPortal(false) }
                                LandingPortalScreen(
                                    vm = vm,
                                    currentPin = currentPin,
                                    currentLocality = currentLocality,
                                    hasValidatedPin = hasValidatedPin,
                                    serviceableVendors = serviceableVendors,
                                    allApprovedVendors = approvedVendors,
                                    myAccounts = myAccounts,
                                    legalSettings = legalSettings
                                )
                            }
                            else -> CustomerPortalScreen(
                                vm = vm,
                                account = null,
                                onGoogleAdminSignInStarted = { pendingGoogleAdminUnlock = true },
                                onGoogleAdminSignInCancelled = { pendingGoogleAdminUnlock = false }
                            )
                        }

                        val effectiveBannerState = if (isAdminSession && adminPreviewMode == "FLEXIBLE") {
                            updateUiState.copy(
                                flexibleDismissedForSession = false,
                                directive = AppUpdateDirective.FlexibleUpdateAvailable(
                                    title = appReleaseConfig.updateTitle.ifBlank { "Update Available on Google Play" },
                                    message = appReleaseConfig.updateMessage.ifBlank {
                                        "A newer version of Aaharee is ready on Google Play."
                                    },
                                    latestVersionCode = maxOf(appReleaseConfig.latestVersionCode, updateUiState.currentVersionCode + 1),
                                    releaseNotes = appReleaseConfig.releaseNotes,
                                    canLaunchPlayFlexible = false,
                                    playStorePackageName = appReleaseConfig.playStorePackageName
                                )
                            )
                        } else {
                            updateUiState
                        }

                        FlexibleUpdateBanner(
                            uiState = effectiveBannerState,
                            onStartFlexibleUpdate = {
                                updateCoordinator.launchUpdateFlow(playUpdateLauncher, forceImmediate = false)
                            },
                            onCompleteFlexibleUpdate = { updateCoordinator.completeFlexibleUpdate() },
                            onDismissForSession = {
                                if (adminPreviewMode == "FLEXIBLE") {
                                    adminPreviewMode = "NONE"
                                } else {
                                    updateCoordinator.dismissFlexiblePromptForSession()
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .safeDrawingPadding()
                        )

                        OfflineStatusBanner(
                            isOffline = !isNetworkOnline,
                            onRetry = {
                                if (isDeviceNetworkOnline(context)) {
                                    vm.syncLiveReleaseFromCloud()
                                } else {
                                    vm.showMessage("Still offline. Check your internet connection and try again.", true)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .safeDrawingPadding()
                        )
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(bottom = 76.dp, start = 16.dp, end = 16.dp)
                ) { data ->
                    Snackbar(
                        containerColor = if (bannerIsError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.inverseSurface,
                        contentColor = if (bannerIsError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.inverseOnSurface
                    ) {
                        Text(data.visuals.message)
                    }
                }
            }
        }
    }
}
