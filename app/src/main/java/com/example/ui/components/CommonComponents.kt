package com.example.ui.components

import android.Manifest
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import coil.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.location.AddressSuggestion
import com.example.location.DetectedLocation
import com.example.location.LocationTracker
import com.example.model.AppNotification
import com.example.model.OrderStatus
import com.example.model.Rating
import com.example.model.SupportTicket
import com.example.model.Vendor
import com.example.model.VendorDietaryType
import com.example.notifications.EmoKartNotificationService
import com.example.ui.theme.LocalEmoKartExtendedColors
import com.example.ui.theme.ZomatoEmerald
import com.example.ui.theme.ZomatoOnEmerald
import com.example.util.FormatUtils
import com.example.util.ImageUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProductOrVendorImage(
    imageData: String?,
    category: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val decoded = remember(imageData) { ImageUtils.decodeBase64ToImageBitmap(imageData) }
    if (decoded != null) {
        Image(
            bitmap = decoded,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        val resId = when (category.uppercase()) {
            "BAKERY" -> R.drawable.img_cat_bakery
            "GROCERY" -> R.drawable.img_cat_grocery
            "VEGETABLES" -> R.drawable.img_cat_vegetables
            else -> R.drawable.img_cat_food
        }
        Image(
            painter = painterResource(resId),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun DietaryTypeBadge(
    foodType: String,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalEmoKartExtendedColors.current
    val isNonVeg = foodType.equals("NON_VEG", ignoreCase = true)
    val badgeColor = if (isNonVeg) ext.nonVegRed else ext.vegGreen
    val label = if (isNonVeg) "Non-Veg" else "Veg"

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .border(1.5.dp, badgeColor, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (isNonVeg) {
                Canvas(modifier = Modifier.size(8.dp)) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path = path, color = badgeColor)
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
        }
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = badgeColor
            )
        }
    }
}

val CATALOG_ICON_OPTIONS: List<Pair<String, ImageVector>> = listOf(
    "Restaurant" to Icons.Rounded.Restaurant,
    "Bakery" to Icons.Rounded.BakeryDining,
    "Grocery" to Icons.Rounded.ShoppingBasket,
    "Vegetables" to Icons.Rounded.Eco,
    "Cafe" to Icons.Rounded.LocalCafe,
    "Cake" to Icons.Rounded.Cake,
    "Icecream" to Icons.Rounded.Icecream,
    "Pizza" to Icons.Rounded.LocalPizza,
    "Fastfood" to Icons.Rounded.Fastfood,
    "Drinks" to Icons.Rounded.LocalDrink,
    "Store" to Icons.Rounded.Storefront,
    "Spa" to Icons.Rounded.Spa,
    "Category" to Icons.Rounded.Category
)

fun catalogIconByName(name: String?): ImageVector =
    CATALOG_ICON_OPTIONS.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second
        ?: Icons.Rounded.Category

@Composable
fun VendorDietaryBadge(
    dietaryType: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalEmoKartExtendedColors.current
    val resolved = VendorDietaryType.fromRaw(dietaryType)
    val tint = when (resolved) {
        VendorDietaryType.PURE_VEG, VendorDietaryType.VEG -> ext.vegGreen
        VendorDietaryType.NON_VEG -> ext.nonVegRed
        VendorDietaryType.BOTH -> MaterialTheme.colorScheme.tertiary
    }
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (resolved != VendorDietaryType.BOTH) {
                DietaryTypeBadge(foodType = if (resolved == VendorDietaryType.NON_VEG) "NON_VEG" else "VEG")
            }
            Text(
                text = resolved.label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CategoryVisualAvatar(
    imageData: String?,
    iconName: String?,
    categoryCode: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    imageUrl: String? = null
) {
    val decoded = remember(imageData) { ImageUtils.decodeBase64ToImageBitmap(imageData) }
    val cleanUrl = imageUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    if (decoded != null) {
        Image(
            bitmap = decoded,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else if (cleanUrl != null) {
        AsyncImage(
            model = cleanUrl,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        val normalizedCode = categoryCode.trim().uppercase()
        val builtInRes = when {
            normalizedCode == "FOOD" || normalizedCode.contains("FOOD") -> R.drawable.img_logo_food
            normalizedCode == "GROCERY" || normalizedCode.contains("GROCER") || normalizedCode.contains("KIRANA") -> R.drawable.img_logo_grocery
            normalizedCode == "BAKERY" || normalizedCode.contains("BAKER") -> R.drawable.img_cat_bakery
            normalizedCode == "VEGETABLES" || normalizedCode.contains("VEG") || normalizedCode.contains("SABZI") -> R.drawable.img_cat_vegetables
            else -> null
        }
        val isGenericIcon = iconName.isNullOrBlank() ||
            iconName.equals("Category", ignoreCase = true) ||
            iconName.equals("Storefront", ignoreCase = true) ||
            iconName.equals("Restaurant", ignoreCase = true) ||
            iconName.equals("ShoppingBasket", ignoreCase = true) ||
            iconName.equals("BakeryDining", ignoreCase = true) ||
            iconName.equals("Eco", ignoreCase = true)
        if (builtInRes != null && isGenericIcon) {
            Image(
                painter = painterResource(builtInRes),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = modifier
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = catalogIconByName(iconName),
                        contentDescription = contentDescription,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleAddressAutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    googleMapsApiKey: String,
    onSuggestionSelected: (DetectedLocation) -> Unit,
    label: String = "Search Address (Google Suggestions)",
    modifier: Modifier = Modifier,
    testTag: String = "google_address_input"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tracker = remember(context) { LocationTracker(context) }

    var suggestions by remember { mutableStateOf<List<AddressSuggestion>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var resolving by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    var lastSelectedText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(value, googleMapsApiKey, isFocused) {
        val trimmed = value.trim()
        if (lastSelectedText != null && trimmed == lastSelectedText) {
            suggestions = emptyList()
            searching = false
            return@LaunchedEffect
        }
        if (!isFocused || trimmed.length < 3) {
            if (trimmed.length < 3) suggestions = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(350)
        val fetched = tracker.searchAddressSuggestions(trimmed, googleMapsApiKey)
        if (value.trim() == trimmed && lastSelectedText != trimmed) {
            suggestions = fetched
        }
        searching = false
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                lastSelectedText = null
                onValueChange(it)
            },
            label = { Text(label) },
            supportingText = if (resolving) {
                { Text("Fetching exact PIN code & full address…", style = MaterialTheme.typography.labelSmall) }
            } else null,
            leadingIcon = {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                when {
                    searching || resolving -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    value.isNotEmpty() -> IconButton(
                        onClick = {
                            lastSelectedText = null
                            onValueChange("")
                            suggestions = emptyList()
                        }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear address")
                    }
                }
            },
            singleLine = false,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
                .testTag(testTag)
        )

        if (suggestions.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().testTag("google_address_suggestions_list")
            ) {
                Column {
                    suggestions.forEachIndexed { idx, suggestion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    lastSelectedText = suggestion.fullAddress.trim()
                                    suggestions = emptyList()
                                    // Immediately show the complete suggestion address so nothing is truncated
                                    onValueChange(suggestion.fullAddress)
                                    resolving = true
                                    scope.launch {
                                        try {
                                            val resolved = tracker.resolveSuggestion(suggestion, googleMapsApiKey)
                                            val bestFullAddress = resolved.fullAddress.ifBlank { suggestion.fullAddress }
                                            lastSelectedText = bestFullAddress.trim()
                                            onValueChange(bestFullAddress)
                                            onSuggestionSelected(resolved.copy(fullAddress = bestFullAddress))
                                        } finally {
                                            resolving = false
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    suggestion.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    suggestion.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (suggestion.pinCode.length == 6) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        suggestion.pinCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (idx < suggestions.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact, modern delivery location bar for screens like Login/Register so the location
 * selector stays accessible without crowding the primary form.
 */
@Composable
fun DeliveryLocationBanner(
    currentPin: String,
    currentLocality: String,
    currentFullAddress: String,
    serviceableCount: Int,
    liveGpsEnabled: Boolean,
    onOpenLocationPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasLocation = currentPin.length == 6
    Card(
        onClick = onOpenLocationPicker,
        modifier = modifier
            .fillMaxWidth()
            .testTag("delivery_location_banner"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasLocation) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (liveGpsEnabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (liveGpsEnabled) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                        contentDescription = "Delivery location",
                        tint = if (liveGpsEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (hasLocation) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currentLocality.ifBlank { "PIN $currentPin" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = currentPin,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = currentFullAddress.ifBlank { "$serviceableCount active shop(s) nearby" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Set delivery location",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap to detect GPS, search area, or enter PIN",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FilledTonalButton(
                onClick = onOpenLocationPicker,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("open_location_picker_button")
            ) {
                Text(
                    text = if (hasLocation) "Change" else "Set",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Dedicated full-screen Material 3 Location Picker page for selecting a delivery location
 * via GPS, Google/Nominatim address search, or 6-digit Indian PIN code.
 */
@Composable
fun DeliveryLocationPageDialog(
    currentPin: String,
    currentLocality: String,
    currentFullAddress: String,
    hasValidated: Boolean,
    serviceableVendors: List<Vendor>,
    allApprovedVendors: List<Vendor>,
    googleMapsApiKey: String,
    liveGpsEnabled: Boolean,
    onToggleLiveGps: ((Boolean) -> Unit)?,
    onValidatePin: (String, String) -> Unit,
    onDetectedLocation: (DetectedLocation) -> Unit,
    onManualLocationUpdate: ((pin: String, locality: String, fullAddress: String, lat: Double?, lng: Double?) -> Unit)?,
    onClearLocation: (() -> Unit)? = null,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            @Suppress("DEPRECATION")
            dialogWindow?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp).testTag("location_page_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Select Delivery Location",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Search address, detect GPS, or enter 6-digit PIN",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (currentPin.isNotBlank() && onClearLocation != null) {
                                TextButton(
                                    onClick = onClearLocation,
                                    modifier = Modifier.testTag("location_page_clear_button")
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ServiceableAreaCard(
                        currentPin = currentPin,
                        currentLocality = currentLocality,
                        currentFullAddress = currentFullAddress,
                        hasValidated = hasValidated,
                        serviceableVendors = serviceableVendors,
                        allApprovedVendors = allApprovedVendors,
                        googleMapsApiKey = googleMapsApiKey,
                        liveGpsEnabled = liveGpsEnabled,
                        onToggleLiveGps = onToggleLiveGps,
                        onValidatePin = onValidatePin,
                        onDetectedLocation = onDetectedLocation,
                        onManualLocationUpdate = onManualLocationUpdate,
                        onConfirmLocation = onDismiss,
                        onError = onError,
                        embedFlat = true
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ServiceableAreaCard(
    currentPin: String,
    currentLocality: String,
    hasValidated: Boolean,
    serviceableVendors: List<Vendor>,
    allApprovedVendors: List<Vendor>,
    onValidatePin: (String, String) -> Unit,
    onDetectedLocation: (DetectedLocation) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
    currentFullAddress: String = "",
    googleMapsApiKey: String = "",
    liveGpsEnabled: Boolean = false,
    onToggleLiveGps: ((Boolean) -> Unit)? = null,
    onManualLocationUpdate: ((pin: String, locality: String, fullAddress: String, lat: Double?, lng: Double?) -> Unit)? = null,
    onConfirmLocation: (() -> Unit)? = null,
    embedFlat: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tracker = remember(context) { LocationTracker(context) }
    val pinBringIntoView = remember { BringIntoViewRequester() }

    var pinInput by remember { mutableStateOf(currentPin) }
    var addressInput by remember { mutableStateOf(currentFullAddress.ifBlank { currentLocality }) }
    var lastAutoPinFetched by remember { mutableStateOf(currentPin) }
    var userEditedPin by remember { mutableStateOf(false) }
    var detecting by remember { mutableStateOf(false) }
    var lookingUpPin by remember { mutableStateOf(false) }

    LaunchedEffect(currentPin) {
        if (currentPin != pinInput) {
            lastAutoPinFetched = currentPin
            pinInput = currentPin
            userEditedPin = false
        }
    }

    LaunchedEffect(currentFullAddress, currentLocality) {
        val nextAddress = currentFullAddress.ifBlank { currentLocality }
        if (nextAddress != addressInput) {
            addressInput = nextAddress
        }
    }

    fun fetchGps() {
        detecting = true
        scope.launch {
            tracker.detectCurrentLocation()
                .onSuccess { loc ->
                    detecting = false
                    if (loc.pinCode.length == 6) {
                        lastAutoPinFetched = loc.pinCode
                        pinInput = loc.pinCode
                        userEditedPin = false
                    } else {
                        onError("GPS location found — please verify your 6-digit PIN code.")
                    }
                    addressInput = loc.fullAddress
                    onDetectedLocation(loc)
                }
                .onFailure { err ->
                    detecting = false
                    onError(err.localizedMessage ?: "Enable GPS or enter your 6-digit PIN manually")
                }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGps()
        } else {
            onError("Location permission denied. Search your address or enter your 6-digit PIN manually.")
        }
    }
    var showGpsRationale by remember { mutableStateOf(false) }

    // Auto-fetch area ONLY when the user actively types a new 6-digit PIN (never on initial render)
    LaunchedEffect(pinInput, userEditedPin) {
        if (userEditedPin && pinInput.length == 6 && pinInput.all(Char::isDigit) && pinInput != lastAutoPinFetched) {
            lookingUpPin = true
            tracker.lookupLocationFromPin(pinInput)
                .onSuccess { loc ->
                    lastAutoPinFetched = loc.pinCode
                    userEditedPin = false
                    addressInput = loc.fullAddress
                    onDetectedLocation(loc)
                }
            lookingUpPin = false
        }
    }

    val hasValidLocation = currentPin.length == 6
    val hasUnsavedManualEdit = onManualLocationUpdate != null &&
        pinInput.length == 6 &&
        addressInput.trim().isNotBlank() &&
        (addressInput.trim() != currentFullAddress.trim() || pinInput != currentPin)

    val content: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 1. Search address bar
            GoogleAddressAutocompleteField(
                value = addressInput,
                onValueChange = { addressInput = it },
                googleMapsApiKey = googleMapsApiKey,
                label = "Search area, street, landmark, or city",
                onSuggestionSelected = { resolved ->
                    addressInput = resolved.fullAddress
                    if (resolved.pinCode.length == 6) {
                        lastAutoPinFetched = resolved.pinCode
                        pinInput = resolved.pinCode
                        userEditedPin = false
                    } else {
                        onError("Full address selected — please verify your 6-digit PIN code.")
                    }
                    onDetectedLocation(resolved)
                },
                testTag = "service_area_address_autocomplete"
            )

            // 2. Compact "Use current location" GPS banner
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !detecting) {
                            if (tracker.hasLocationPermission()) fetchGps()
                            else showGpsRationale = true
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("gps_detect_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (detecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.GpsFixed,
                                    contentDescription = "Use current GPS location",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (detecting) "Detecting your location..." else "Use current location",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Auto-detect exact area & PIN using device GPS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 3. 6-digit Indian PIN code input (kept high on screen & auto-scrolled above keyboard on focus)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.bringIntoViewRequester(pinBringIntoView)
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
                        Text(
                            text = "Enter 6-digit Indian PIN code",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${pinInput.length}/6",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (pinInput.length == 6) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { raw ->
                                val digits = raw.filter(Char::isDigit).take(6)
                                pinInput = digits
                                userEditedPin = true
                            },
                            label = { Text("6-digit PIN") },
                            placeholder = { Text("e.g. 751024") },
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = MaterialTheme.colorScheme.primary
                            ),
                            trailingIcon = {
                                when {
                                    lookingUpPin -> CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    pinInput.isNotEmpty() -> IconButton(
                                        onClick = {
                                            pinInput = ""
                                            userEditedPin = true
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear PIN", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { state ->
                                    if (state.isFocused) {
                                        scope.launch {
                                            delay(200)
                                            pinBringIntoView.bringIntoView()
                                        }
                                    }
                                }
                                .testTag("pincode_validator_input")
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    if (pinInput.length == 6) {
                                        lookingUpPin = true
                                        tracker.lookupLocationFromPin(pinInput)
                                            .onSuccess { loc ->
                                                lastAutoPinFetched = loc.pinCode
                                                userEditedPin = false
                                                addressInput = loc.fullAddress
                                                onDetectedLocation(loc)
                                            }
                                            .onFailure {
                                                onValidatePin(pinInput, addressInput.ifBlank { "PIN $pinInput" })
                                            }
                                        lookingUpPin = false
                                    } else {
                                        onValidatePin(pinInput, addressInput.ifBlank { "PIN $pinInput" })
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(54.dp).testTag("validate_pincode_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Apply")
                        }
                    }

                    if (hasUnsavedManualEdit) {
                        FilledTonalButton(
                            onClick = {
                                onManualLocationUpdate(
                                    pinInput,
                                    addressInput.substringBefore(",").trim().ifBlank { "PIN $pinInput" },
                                    addressInput.trim(),
                                    null,
                                    null
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_manual_location_button")
                        ) {
                            Text("Save Address & PIN $pinInput")
                        }
                    }
                }
            }

            // 4. Selected location card + in-flow Confirm Location CTA (never pushed off bottom)
            if (hasValidLocation) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = "Selected delivery area",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = currentLocality.ifBlank { "Selected Area" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "PIN $currentPin",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = currentFullAddress.ifBlank { "PIN $currentPin" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (hasValidated || allApprovedVendors.isNotEmpty()) {
                            if (serviceableVendors.isNotEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Serviceable",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "${serviceableVendors.size} active shop(s) delivering in PIN $currentPin!",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("coming_soon_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.Storefront,
                                            contentDescription = "Coming soon",
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Service is not available in your area ($currentPin) yet — we are coming soon!",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (onConfirmLocation != null) {
                            Button(
                                onClick = onConfirmLocation,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("confirm_delivery_location_button")
                            ) {
                                Text(
                                    text = "Confirm Location (PIN $currentPin)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("location_unset_prompt")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "No delivery location selected yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap 'Use current location', search your address above, or enter your 6-digit PIN.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 5. Optional Live GPS Auto-Update switch neatly below
            if (onToggleLiveGps != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = if (liveGpsEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Live GPS Auto-Update",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (liveGpsEnabled) "Updating automatically as you move" else "Keep location synced automatically",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = liveGpsEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && !tracker.hasLocationPermission()) {
                                    showGpsRationale = true
                                } else {
                                    onToggleLiveGps(wantEnable)
                                }
                            },
                            modifier = Modifier.testTag("live_gps_switch")
                        )
                    }
                }
            }
        }
    }

    if (embedFlat) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(modifier = Modifier.padding(14.dp)) {
                content()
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
            title = { Text("Use Location to Find Nearby Stores?") },
            text = {
                Text(
                    "Aaharee uses your foreground location only when you choose GPS detection to find restaurants, groceries, and delivery fees for your area. Location access is optional — you can always search your address or enter a 6-digit PIN manually."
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
}

enum class StatusTone {
    SUCCESS,
    WARNING,
    ERROR
}

/**
 * Accessible status pill that ALWAYS pairs semantic color with an icon and clear text label
 * (WCAG AA compliant — never relies on color alone).
 */
@Composable
fun StatusBadge(
    label: String,
    icon: ImageVector,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val ext = LocalEmoKartExtendedColors.current
    val (bg, fg, border) = when (tone) {
        StatusTone.SUCCESS -> Triple(ext.statusSuccessBg, ext.onStatusSuccessBg, ext.statusSuccess)
        StatusTone.WARNING -> Triple(ext.statusWarningBg, ext.onStatusWarningBg, ext.statusWarning)
        StatusTone.ERROR -> Triple(ext.statusErrorBg, ext.onStatusErrorBg, ext.statusError)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, border.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StockAvailabilityBadge(
    available: Boolean,
    stockQty: Int? = null,
    modifier: Modifier = Modifier
) {
    val (label, icon, tone) = when {
        !available || stockQty == 0 -> Triple("Out of Stock", Icons.Rounded.Cancel, StatusTone.ERROR)
        stockQty != null && stockQty in 1..5 -> Triple("Low Stock ($stockQty left)", Icons.Rounded.WarningAmber, StatusTone.WARNING)
        else -> Triple("In Stock", Icons.Rounded.CheckCircle, StatusTone.SUCCESS)
    }
    StatusBadge(label = label, icon = icon, tone = tone, modifier = modifier)
}

@Composable
fun OrderStatusBadge(
    statusRaw: String,
    modifier: Modifier = Modifier
) {
    val status = OrderStatus.fromRaw(statusRaw)
    val (icon, tone) = when (status) {
        OrderStatus.DELIVERED -> Icons.Rounded.CheckCircle to StatusTone.SUCCESS
        OrderStatus.OUT_FOR_DELIVERY, OrderStatus.PICKED_UP, OrderStatus.DRIVER_ASSIGNED, OrderStatus.REACHED_SHOP ->
            Icons.Rounded.DeliveryDining to StatusTone.SUCCESS
        OrderStatus.READY_FOR_PICKUP -> Icons.Rounded.Storefront to StatusTone.SUCCESS
        OrderStatus.PREPARING, OrderStatus.ACCEPTED -> Icons.Rounded.Restaurant to StatusTone.WARNING
        OrderStatus.PLACED, OrderStatus.PAYMENT_PENDING -> Icons.Rounded.Schedule to StatusTone.WARNING
        OrderStatus.CANCELLED, OrderStatus.REFUNDED -> Icons.Rounded.Cancel to StatusTone.ERROR
    }
    StatusBadge(label = status.label, icon = icon, tone = tone, modifier = modifier)
}

@Composable
fun StarRatingBadge(rating: Double, count: Int, modifier: Modifier = Modifier) {
    val ext = LocalEmoKartExtendedColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (count > 0) ext.ratingBadgeBg else MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Star,
                contentDescription = "Rating",
                tint = if (count > 0) ext.onRatingBadge else MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = if (count > 0) "%.1f".format(rating) else "New",
                style = MaterialTheme.typography.labelSmall,
                color = if (count > 0) ext.onRatingBadge else MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun InteractiveStarRatingBar(
    stars: Int,
    onStarsChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..5).forEach { value ->
            IconButton(
                onClick = { onStarsChanged(value) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (value <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "$value stars",
                    tint = if (value <= stars) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
fun RatingEditorDialog(
    vendorName: String,
    existingRating: Rating?,
    onDismiss: () -> Unit,
    onSubmit: (stars: Int, comment: String) -> Unit
) {
    var stars by remember(existingRating) { mutableIntStateOf(existingRating?.stars ?: 5) }
    var comment by remember(existingRating) { mutableStateOf(existingRating?.comment ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existingRating == null) "Rate $vendorName" else "Edit Rating for $vendorName")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tap stars to rate:", style = MaterialTheme.typography.bodyMedium)
                InteractiveStarRatingBar(stars = stars, onStarsChanged = { stars = it })
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Review comment (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(stars, comment) },
                modifier = Modifier.testTag("submit_rating_button")
            ) {
                Text(if (existingRating == null) "Submit Rating" else "Update Rating")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LegalDocumentDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .height(280.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Text(
                        text = body.ifBlank { "Policy details are available from Aaharee Support." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp).testTag("legal_dialog_confirm_button")
            ) {
                Text("I Understand", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun HelpSupportDialog(
    tickets: List<SupportTicket>,
    onSubmitTicket: (subject: String, message: String) -> Unit,
    onDismiss: () -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Help & Support")
            }
        },
        text = {
            Column(
                modifier = Modifier.height(380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Quick FAQs", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text("• How do I check serviceable areas? Enter your 6-digit PIN or tap GPS in the header.", style = MaterialTheme.typography.bodySmall)
                Text("• How do refunds work? Cancel before Preparing for 100% refund, or raise a ticket within 2 hours of delivery.", style = MaterialTheme.typography.bodySmall)
                Text("• When do partners go live? Admin verifies and approves every Vendor & Delivery Partner.", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text("Submit Support Ticket", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject (e.g., Missing item)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Describe your issue") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSubmitTicket(subject, message)
                        subject = ""
                        message = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("submit_support_ticket_button")
                ) {
                    Text("Send Support Request")
                }

                if (tickets.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Your Support Tickets", style = MaterialTheme.typography.titleSmall)
                    tickets.take(4).forEach { t ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(t.subject, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(t.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(t.message, style = MaterialTheme.typography.bodySmall)
                                if (!t.adminReply.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Admin: ${t.adminReply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun NotificationsDialog(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit,
    onDismissItem: ((String) -> Unit)? = null,
    onMarkAllRead: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val hasUnread = remember(notifications) { notifications.any { !it.read } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Order Notifications")
            }
        },
        text = {
            Box(modifier = Modifier.height(340.dp)) {
                if (notifications.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No notifications yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        notifications.forEach { n ->
                            val isSuspiciousAlert = n.type == "SUSPICIOUS_CANCEL_ALERT"
                            val bgColor = when {
                                isSuspiciousAlert && !n.read -> MaterialTheme.colorScheme.errorContainer
                                isSuspiciousAlert -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                n.read -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                            val contentColor = when {
                                isSuspiciousAlert -> MaterialTheme.colorScheme.onErrorContainer
                                n.read -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            }
                            Surface(
                                color = bgColor,
                                shape = RoundedCornerShape(12.dp),
                                border = if (isSuspiciousAlert) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!n.read) onMarkRead(n.id)
                                        EmoKartNotificationService.cancelNotificationFor(
                                            context = context,
                                            notificationId = n.id,
                                            orderId = n.orderId,
                                            collapseKey = n.collapseKey
                                        )
                                    }
                                    .testTag("notification_item_${n.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 8.dp, bottom = 10.dp, end = if (onDismissItem != null) 4.dp else 12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isSuspiciousAlert) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.WarningAmber,
                                                    contentDescription = "Suspicious cancellation alert",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Surface(
                                                    color = MaterialTheme.colorScheme.error,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        "SUSPICIOUS CANCEL ALERT",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onError,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                n.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = contentColor,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                FormatUtils.dateTime(n.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = contentColor
                                            )
                                        }
                                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = contentColor)
                                    }
                                    if (onDismissItem != null) {
                                        IconButton(
                                            onClick = {
                                                onDismissItem(n.id)
                                                EmoKartNotificationService.cancelNotificationFor(
                                                    context = context,
                                                    notificationId = n.id,
                                                    orderId = n.orderId,
                                                    collapseKey = n.collapseKey
                                                )
                                            },
                                            modifier = Modifier.testTag("dismiss_notification_${n.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Dismiss notification",
                                                tint = contentColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = if (onMarkAllRead != null && hasUnread) {
            {
                TextButton(
                    onClick = {
                        onMarkAllRead()
                        notifications.forEach { n ->
                            EmoKartNotificationService.cancelNotificationFor(
                                context = context,
                                notificationId = n.id,
                                orderId = n.orderId,
                                collapseKey = n.collapseKey
                            )
                        }
                    },
                    modifier = Modifier.testTag("notifications_mark_all_read_button")
                ) {
                    Text("Mark all read")
                }
            }
        } else null,
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("notifications_done_button")
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
fun SuspiciousCancelAlertBanner(
    alerts: List<AppNotification>,
    onAcknowledge: (String) -> Unit,
    onOpenAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latest = alerts.firstOrNull() ?: return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("suspicious_cancel_alert_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = "Suspicious cancellation alert",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        latest.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    if (alerts.size > 1) {
                        Text(
                            "+${alerts.size - 1} more urgent alert(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            Text(
                latest.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAcknowledge(latest.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("acknowledge_suspicious_alert_button")
                ) {
                    Text("Acknowledge")
                }
                OutlinedButton(
                    onClick = onOpenAll,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("view_all_suspicious_alerts_button")
                ) {
                    Text("All Alerts (${alerts.size})", color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlagDisputeDialog(
    orderId: String?,
    ledgerEntryId: String?,
    defaultDisputeType: String,
    disputeTypes: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSubmit: (disputeType: String, subject: String, message: String) -> Unit
) {
    var selectedType by remember(defaultDisputeType) { mutableStateOf(defaultDisputeType) }
    var note by remember { mutableStateOf("") }
    val selectedLabel = disputeTypes.firstOrNull { it.first == selectedType }?.second ?: selectedType

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text("Flag Financial Dispute")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!orderId.isNullOrBlank() || !ledgerEntryId.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            if (!orderId.isNullOrBlank()) {
                                Text("Linked Order: #$orderId", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            if (!ledgerEntryId.isNullOrBlank()) {
                                Text("Ledger Entry: $ledgerEntryId", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Text("Select Dispute Category:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    disputeTypes.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedType == code,
                            onClick = { selectedType = code },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Explain discrepancy (e.g., distance km, TDS, missing tip)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("dispute_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val subject = "Dispute: $selectedLabel${if (!orderId.isNullOrBlank()) " (#${orderId.takeLast(6)})" else ""}"
                    val msg = note.trim().ifBlank { "Requested audit on $selectedLabel." }
                    onSubmit(selectedType, subject, msg)
                },
                modifier = Modifier.testTag("submit_dispute_button")
            ) {
                Text("Submit Dispute")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
