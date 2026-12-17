package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.data.EmoKartRepository
import com.example.data.UserSessionStore
import com.example.notifications.EmoKartNotificationService
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.CustomerPortalScreen
import com.example.ui.screens.LandingPortalScreen
import com.example.ui.screens.PartnerPortalScreen
import com.example.ui.screens.VendorPortalScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.EmoKartTheme
import com.example.ui.theme.resolveUseDarkTheme
import com.example.util.AppStrings
import com.example.util.LocalAppStrings
import com.example.viewmodel.EmoKartViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        EmoKartNotificationService.ensureChannel(this)
        val initialSessionStore = UserSessionStore(applicationContext)
        val initialThemeMode = initialSessionStore.loadThemeMode()
        setContent {
            var activeThemeMode by remember { mutableStateOf(initialThemeMode) }
            val useDarkTheme = resolveUseDarkTheme(activeThemeMode)

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            EmoKartTheme(themeMode = activeThemeMode, darkTheme = useDarkTheme) {
                AppContent(onThemeModeSynced = { activeThemeMode = it })
            }
        }
    }
}

@Composable
private fun AppContent(
    onThemeModeSynced: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current

    // Google Auth state is observed strictly for Admin sessions; regular users operate without Google Auth.
    val authUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val adminGoogleUid = authUser?.uid ?: ""
    val keyId = adminGoogleUid.ifBlank { "user_portal" }

    key(keyId) {
        val factory = remember(keyId) {
            viewModelFactory {
                initializer {
                    val app = this[APPLICATION_KEY]!!
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    EmoKartViewModel(
                        repository = EmoKartRepository(db),
                        firebaseAuthUid = adminGoogleUid,
                        sessionStore = UserSessionStore(app)
                    )
                }
            }
        }
        val vm: EmoKartViewModel = viewModel(key = keyId, factory = factory)
        val activeSessionUid by vm.activeSessionUid.collectAsStateWithLifecycle()
        val vmThemeMode by vm.themeMode.collectAsStateWithLifecycle()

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

        if (showNotifRationale && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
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
                        "EmoKart uses notifications to alert you about live order acceptance, food preparation, delivery arrival OTPs, and important account updates. You can still browse and order normally if you decline."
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

        val notifications by vm.myNotifications.collectAsStateWithLifecycle()
        val shownNotificationIds = remember(keyId, activeSessionUid) { mutableSetOf<String>() }
        LaunchedEffect(notifications, activeSessionUid) {
            if (activeSessionUid.isNotBlank()) {
                notifications.filter { !it.read && it.id !in shownNotificationIds }.forEach { notif ->
                    shownNotificationIds.add(notif.id)
                    EmoKartNotificationService.showOrderStatusNotification(
                        context = context,
                        notificationId = notif.id.hashCode(),
                        title = notif.title,
                        body = notif.body
                    )
                }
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

        CompositionLocalProvider(LocalAppStrings provides AppStrings.forCode(preferredLanguage)) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    isAdminSession -> AdminPortalScreen(vm = vm)
                    activeAccount?.role == "CUSTOMER" -> CustomerPortalScreen(vm = vm, account = activeAccount)
                    activeAccount?.role == "VENDOR" -> VendorPortalScreen(vm = vm, account = activeAccount!!)
                    activeAccount?.role == "PARTNER" -> PartnerPortalScreen(vm = vm, account = activeAccount!!)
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
                    else -> CustomerPortalScreen(vm = vm, account = null)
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
