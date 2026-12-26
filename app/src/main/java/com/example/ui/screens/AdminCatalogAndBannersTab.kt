package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppBanner
import com.example.model.BannerDisplaySettings
import com.example.model.BannerScrollMode
import com.example.model.CatalogCategory
import com.example.model.CatalogSubCategory
import com.example.model.Product
import com.example.model.StoreCategory
import com.example.model.Vendor
import com.example.ui.components.CATALOG_ICON_OPTIONS
import com.example.ui.components.CategoryVisualAvatar
import com.example.ui.components.DietaryTypeBadge
import com.example.ui.components.ProductOrVendorImage
import com.example.ui.theme.ZomatoEmerald
import com.example.ui.theme.ZomatoRed
import com.example.util.FormatUtils
import com.example.util.ImageUtils
import com.example.viewmodel.EmoKartViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCatalogAndBannersTab(
    vm: EmoKartViewModel,
    vendors: List<Vendor>,
    products: List<Product>,
    categories: List<CatalogCategory>,
    subCategories: List<CatalogSubCategory>,
    banners: List<AppBanner>,
    bannerDisplaySettings: BannerDisplaySettings = BannerDisplaySettings()
) {
    var section by remember { mutableIntStateOf(0) }
    val sectionTitles = listOf(
        "Products (${products.size})",
        "Categories (${categories.size})",
        "Sub-Categories (${subCategories.size})",
        "Banners (${banners.size}/10)"
    )

    val mergedCategoryOptions = remember(categories) {
        val base = StoreCategory.entries.map { it.name to it.label }.toMutableList()
        categories.forEach { cat ->
            if (base.none { it.first.equals(cat.code, ignoreCase = true) }) {
                base.add(cat.code to cat.name)
            }
        }
        base
    }

    // Dialog states
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showCreateProduct by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<CatalogCategory?>(null) }
    var showCreateCategory by remember { mutableStateOf(false) }

    var editingSubCategory by remember { mutableStateOf<CatalogSubCategory?>(null) }
    var showCreateSubCategory by remember { mutableStateOf(false) }

    var editingBanner by remember { mutableStateOf<AppBanner?>(null) }
    var showCreateBanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Catalog, Pricing, Categories & Banners", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sectionTitles.forEachIndexed { idx, label ->
                        item {
                            FilterChip(
                                selected = section == idx,
                                onClick = { section = idx },
                                label = { Text(label) },
                                modifier = Modifier.testTag("admin_catalog_subtab_$idx")
                            )
                        }
                    }
                }
            }
        }

        when (section) {
            // 0: PRODUCTS & PRICING
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("All Catalog Products", style = MaterialTheme.typography.titleSmall)
                        Button(
                            onClick = { showCreateProduct = true },
                            enabled = vendors.isNotEmpty(),
                            modifier = Modifier.testTag("admin_catalog_add_product_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Product")
                        }
                    }
                }
                if (vendors.isEmpty()) {
                    item {
                        Text(
                            "Add or seed a Vendor store first before adding products.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(products, key = { "catprod_${it.id}" }) { prod ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductOrVendorImage(
                                prod.imageData,
                                prod.category,
                                prod.name,
                                Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (prod.category.equals("FOOD", true) || prod.category.equals("BAKERY", true)) {
                                        DietaryTypeBadge(prod.foodType)
                                    }
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    buildString {
                                        append("${prod.vendorName} • ${prod.category}")
                                        if (!prod.subCategory.isNullOrBlank()) append(" / ${prod.subCategory}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${FormatUtils.inr(prod.price)} / ${prod.unit}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    if (prod.mrpPrice != null && prod.mrpPrice > prod.price) {
                                        Text(
                                            FormatUtils.inr(prod.mrpPrice),
                                            style = MaterialTheme.typography.bodySmall,
                                            textDecoration = TextDecoration.LineThrough,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (prod.stockQty != null) {
                                        Text("Qty ${prod.stockQty}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                                Text(
                                    "${if (prod.approved) "Approved" else "Pending"} • ${if (prod.available) "In Stock" else "Out of Stock"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prod.approved && prod.available) ZomatoEmerald else MaterialTheme.colorScheme.tertiary
                                )
                            }
                            IconButton(
                                onClick = { editingProduct = prod },
                                modifier = Modifier.testTag("admin_edit_product_${prod.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit product")
                            }
                            IconButton(onClick = { vm.adminDeleteProduct(prod.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete product", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // 1: CATEGORIES
            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Categories & Icons / Images", style = MaterialTheme.typography.titleSmall)
                            Text("Add custom categories or customize icons/images for built-in ones.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { showCreateCategory = true },
                            modifier = Modifier.testTag("admin_add_category_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Category")
                        }
                    }
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StoreCategory.entries.forEach { sc ->
                            val already = categories.any { it.code.equals(sc.name, ignoreCase = true) }
                            if (!already) {
                                OutlinedButton(onClick = {
                                    vm.adminSaveCategory(
                                        existingId = null,
                                        code = sc.name,
                                        name = sc.label,
                                        iconName = when (sc) {
                                            StoreCategory.FOOD -> "Restaurant"
                                            StoreCategory.BAKERY -> "Bakery"
                                            StoreCategory.GROCERY -> "Grocery"
                                            StoreCategory.VEGETABLES -> "Vegetables"
                                        },
                                        imageData = null,
                                        sortOrder = sc.ordinal + 1,
                                        active = true
                                    )
                                }) {
                                    Text("+ Customize ${sc.label}")
                                }
                            }
                        }
                    }
                }
                if (categories.isEmpty()) {
                    item {
                        Text(
                            "No custom categories created yet. Tap 'Add Category' or customize a built-in category above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(categories, key = { "cat_${it.id}" }) { cat ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryVisualAvatar(
                                imageData = cat.imageData,
                                iconName = cat.iconName,
                                categoryCode = cat.code,
                                contentDescription = cat.name,
                                modifier = Modifier.size(54.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Code: ${cat.code} • Icon: ${cat.iconName} • Order #${cat.sortOrder}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (cat.active) "Active in Market" else "Hidden",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (cat.active) ZomatoEmerald else MaterialTheme.colorScheme.tertiary
                                )
                            }
                            IconButton(onClick = { editingCategory = cat }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit category")
                            }
                            IconButton(onClick = { vm.adminDeleteCategory(cat.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // 2: SUB-CATEGORIES
            2 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sub-Categories", style = MaterialTheme.typography.titleSmall)
                            Text("Attach images & icons to sub-categories under any main category.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { showCreateSubCategory = true },
                            modifier = Modifier.testTag("admin_add_subcategory_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Sub-Cat")
                        }
                    }
                }
                if (subCategories.isEmpty()) {
                    item {
                        Text(
                            "No sub-categories yet. Tap 'Add Sub-Cat' to add Biryani, Cakes, Dairy, Leafy Greens, etc.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(subCategories, key = { "sub_${it.id}" }) { sub ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryVisualAvatar(
                                imageData = sub.imageData,
                                iconName = sub.iconName,
                                categoryCode = sub.categoryCode,
                                contentDescription = sub.name,
                                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Parent: ${sub.categoryName} (${sub.categoryCode}) • Icon: ${sub.iconName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (sub.active) "Active" else "Hidden",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sub.active) ZomatoEmerald else MaterialTheme.colorScheme.tertiary
                                )
                            }
                            IconButton(onClick = { editingSubCategory = sub }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit sub-category")
                            }
                            IconButton(onClick = { vm.adminDeleteSubCategory(sub.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete sub-category", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // 3: APP BANNERS (UP TO 10)
            3 -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("App Promotional Banners (${banners.size} / 10)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    if (banners.size >= 10) "Maximum limit of 10 app banners reached."
                                    else "Add up to 10 banners with custom photos, offers & category links.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = { showCreateBanner = true },
                                enabled = banners.size < 10,
                                modifier = Modifier.testTag("admin_add_banner_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Banner")
                            }
                        }
                    }
                }
                item {
                    AdminBannerMotionSettingsCard(
                        settings = bannerDisplaySettings,
                        onSave = { mode, autoPlay, intervalSec ->
                            vm.adminSaveBannerDisplaySettings(mode, autoPlay, intervalSec)
                        }
                    )
                }
                items(banners, key = { "bnr_${it.id}" }) { banner ->
                    val decoded = remember(banner.imageData) { ImageUtils.decodeBase64ToImageBitmap(banner.imageData) }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val bannerDesc = banner.title.ifBlank {
                                banner.subtitle?.takeIf { it.isNotBlank() }
                                    ?: banner.badgeText?.takeIf { it.isNotBlank() }
                                    ?: "Promotional banner slot ${banner.sortOrder}"
                            }
                            val hasAdminOverlayText = !banner.badgeText.isNullOrBlank() || banner.title.isNotBlank() || !banner.subtitle.isNullOrBlank()
                            Box(
                                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(14.dp))
                            ) {
                                if (decoded != null) {
                                    Image(
                                        bitmap = decoded,
                                        contentDescription = bannerDesc,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(R.drawable.img_hero_delivery),
                                        contentDescription = bannerDesc,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                if (hasAdminOverlayText) {
                                    Box(
                                        modifier = Modifier.fillMaxSize().background(
                                            Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))
                                        )
                                    )
                                    Column(
                                        modifier = Modifier.align(Alignment.CenterStart).padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (!banner.badgeText.isNullOrBlank()) {
                                            Surface(color = ZomatoRed, shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    banner.badgeText,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (banner.title.isNotBlank()) {
                                            Text(banner.title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                        if (!banner.subtitle.isNullOrBlank()) {
                                            Text(banner.subtitle, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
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
                                    "Slot #${banner.sortOrder} • ${if (banner.active) "Active" else "Hidden"}" +
                                        (if (banner.title.isBlank()) " • Image Banner" else "") +
                                        (banner.targetCategoryCode?.let { " • Links to $it" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (banner.active) ZomatoEmerald else MaterialTheme.colorScheme.tertiary
                                )
                                Row {
                                    IconButton(onClick = { editingBanner = banner }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit banner")
                                    }
                                    IconButton(onClick = { vm.adminDeleteBanner(banner.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete banner", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- PRODUCT ADD / EDIT DIALOG ---
    if (showCreateProduct || editingProduct != null) {
        AdminFullProductDialog(
            existing = editingProduct,
            vendors = vendors,
            categoryOptions = mergedCategoryOptions,
            subCategories = subCategories,
            onDismiss = {
                showCreateProduct = false
                editingProduct = null
            },
            onSave = { vendor, name, category, subCat, foodType, desc, price, mrp, disc, stock, unit, img, avail, appr ->
                val ep = editingProduct
                if (ep == null) {
                    vm.adminAddProduct(vendor, name, category, subCat, foodType, desc, price, mrp, disc, stock, unit, img, avail, appr)
                } else {
                    vm.adminUpdateProductFull(ep.id, name, category, subCat, foodType, desc, price, mrp, disc, stock, unit, img, avail, appr)
                }
                showCreateProduct = false
                editingProduct = null
            }
        )
    }

    // --- CATEGORY ADD / EDIT DIALOG ---
    if (showCreateCategory || editingCategory != null) {
        AdminCategoryDialog(
            existing = editingCategory,
            nextOrder = categories.size + 1,
            onDismiss = {
                showCreateCategory = false
                editingCategory = null
            },
            onSave = { code, name, iconName, imageData, sortOrder, active ->
                vm.adminSaveCategory(editingCategory?.id, code, name, iconName, imageData, sortOrder, active)
                showCreateCategory = false
                editingCategory = null
            }
        )
    }

    // --- SUB-CATEGORY ADD / EDIT DIALOG ---
    if (showCreateSubCategory || editingSubCategory != null) {
        AdminSubCategoryDialog(
            existing = editingSubCategory,
            categoryOptions = mergedCategoryOptions,
            nextOrder = subCategories.size + 1,
            onDismiss = {
                showCreateSubCategory = false
                editingSubCategory = null
            },
            onSave = { catCode, catName, name, iconName, imageData, sortOrder, active ->
                vm.adminSaveSubCategory(editingSubCategory?.id, catCode, catName, name, iconName, imageData, sortOrder, active)
                showCreateSubCategory = false
                editingSubCategory = null
            }
        )
    }

    // --- APP BANNER ADD / EDIT DIALOG ---
    if (showCreateBanner || editingBanner != null) {
        AdminBannerDialog(
            existing = editingBanner,
            categoryOptions = mergedCategoryOptions,
            nextSlot = (banners.size + 1).coerceIn(1, 10),
            onDismiss = {
                showCreateBanner = false
                editingBanner = null
            },
            onSave = { title, subtitle, badge, targetCat, imageData, slot, active ->
                vm.adminSaveBanner(editingBanner?.id, title, subtitle, badge, targetCat, imageData, slot, active)
                showCreateBanner = false
                editingBanner = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminBannerMotionSettingsCard(
    settings: BannerDisplaySettings,
    onSave: (BannerScrollMode, Boolean, Int) -> Unit
) {
    var selectedMode by remember { mutableStateOf(settings.resolvedScrollMode()) }
    var autoPlayEnabled by remember { mutableStateOf(settings.autoPlayEnabled) }
    var intervalSeconds by remember { mutableIntStateOf(settings.effectiveIntervalSeconds()) }

    LaunchedEffect(settings) {
        selectedMode = settings.resolvedScrollMode()
        autoPlayEnabled = settings.autoPlayEnabled
        intervalSeconds = settings.effectiveIntervalSeconds()
    }

    val isManualMode = selectedMode == BannerScrollMode.MANUAL_ONLY
    val effectiveAutoPlay = autoPlayEnabled && !isManualMode

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_banner_motion_card")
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
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = "Banner auto-run settings",
                        tint = if (effectiveAutoPlay) ZomatoEmerald else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            "Banner Scrolling & Running Style",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (effectiveAutoPlay) "ON • Running automatically (${selectedMode.label})"
                            else "OFF • Manual swipe only",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (effectiveAutoPlay) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = effectiveAutoPlay,
                    onCheckedChange = { checked ->
                        autoPlayEnabled = checked
                        if (checked && selectedMode == BannerScrollMode.MANUAL_ONLY) {
                            selectedMode = BannerScrollMode.AUTO_SLIDE
                        }
                    },
                    modifier = Modifier.testTag("admin_banner_autoplay_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                "Scrolling / Running Type",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BannerScrollMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = {
                            selectedMode = mode
                            autoPlayEnabled = mode != BannerScrollMode.MANUAL_ONLY
                        },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("admin_banner_mode_${mode.code.lowercase()}")
                    )
                }
            }

            Text(
                selectedMode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isManualMode) {
                Text(
                    if (selectedMode == BannerScrollMode.CONTINUOUS_MARQUEE) {
                        "Ticker Speed (${intervalSeconds}s cycle — lower is faster)"
                    } else {
                        "Auto-Run Interval (${intervalSeconds}s per banner)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(2, 3, 4, 6, 8, 10).forEach { sec ->
                        FilterChip(
                            selected = intervalSeconds == sec,
                            onClick = { intervalSeconds = sec },
                            enabled = autoPlayEnabled,
                            label = { Text("${sec}s") },
                            modifier = Modifier.testTag("admin_banner_interval_${sec}s")
                        )
                    }
                }
            }

            Button(
                onClick = { onSave(selectedMode, autoPlayEnabled && !isManualMode, intervalSeconds) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_banner_settings_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Banner Running Style", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminFullProductDialog(
    existing: Product?,
    vendors: List<Vendor>,
    categoryOptions: List<Pair<String, String>>,
    subCategories: List<CatalogSubCategory>,
    onDismiss: () -> Unit,
    onSave: (
        vendor: Vendor,
        name: String,
        category: String,
        subCategory: String?,
        foodType: String,
        description: String?,
        price: Double,
        mrpPrice: Double?,
        discountPercent: Int?,
        stockQty: Int?,
        unit: String,
        imageData: String?,
        available: Boolean,
        approved: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedVendor by remember(existing, vendors) {
        mutableStateOf(
            vendors.firstOrNull { it.id == existing?.vendorId } ?: vendors.first()
        )
    }
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: selectedVendor.category) }
    var subCategory by remember(existing) { mutableStateOf(existing?.subCategory ?: "") }
    var foodType by remember(existing) { mutableStateOf(existing?.foodType ?: "VEG") }
    var price by remember(existing) { mutableStateOf(existing?.price?.toString() ?: "") }
    var mrpPrice by remember(existing) { mutableStateOf(existing?.mrpPrice?.toString() ?: "") }
    var stockQty by remember(existing) { mutableStateOf(existing?.stockQty?.toString() ?: "") }
    var unit by remember(existing) { mutableStateOf(existing?.unit ?: "1 pack") }
    var desc by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var imageData by remember(existing) { mutableStateOf(existing?.imageData) }
    var available by remember(existing) { mutableStateOf(existing?.available ?: true) }
    var approved by remember(existing) { mutableStateOf(existing?.approved ?: true) }

    val matchingSubs = remember(subCategories, category) {
        subCategories.filter { it.categoryCode.equals(category, ignoreCase = true) }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { imageData = ImageUtils.encodeUriToBase64(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Admin: Add Product & Pricing" else "Edit ${existing.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (existing == null) {
                    Text("Store:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        vendors.take(8).forEach { v ->
                            FilterChip(
                                selected = selectedVendor.id == v.id,
                                onClick = {
                                    selectedVendor = v
                                    category = v.category
                                },
                                label = { Text(v.shopName) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, singleLine = true)
                Text("Category:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categoryOptions.forEach { (code, label) ->
                        FilterChip(
                            selected = category.equals(code, ignoreCase = true),
                            onClick = {
                                category = code
                                subCategory = ""
                            },
                            label = { Text(label) }
                        )
                    }
                }
                if (matchingSubs.isNotEmpty()) {
                    Text("Sub-Category:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingSubs.forEach { sc ->
                            FilterChip(
                                selected = subCategory == sc.name,
                                onClick = { subCategory = if (subCategory == sc.name) "" else sc.name },
                                label = { Text(sc.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = subCategory,
                    onValueChange = { subCategory = it },
                    label = { Text("Sub-Category Name (optional)") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = foodType == "VEG",
                        onClick = { foodType = "VEG" },
                        leadingIcon = { DietaryTypeBadge("VEG") },
                        label = { Text("Veg") }
                    )
                    FilterChip(
                        selected = foodType == "NON_VEG",
                        onClick = { foodType = "NON_VEG" },
                        leadingIcon = { DietaryTypeBadge("NON_VEG") },
                        label = { Text("Non-Veg") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mrpPrice,
                        onValueChange = { mrpPrice = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("MRP (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = stockQty,
                        onValueChange = { stockQty = it.filter(Char::isDigit) },
                        label = { Text("Stock Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageData == null) "Upload Product Image" else "Change Product Image ✓")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("In Stock / Available")
                    Switch(checked = available, onCheckedChange = { available = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Approved & Live")
                    Switch(checked = approved, onCheckedChange = { approved = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = price.toDoubleOrNull() ?: 0.0
                val m = mrpPrice.toDoubleOrNull()?.takeIf { it > p }
                val disc = if (m != null && p > 0) (((m - p) / m) * 100).toInt() else null
                onSave(
                    selectedVendor,
                    name,
                    category,
                    subCategory.takeIf { it.isNotBlank() },
                    foodType,
                    desc.takeIf { it.isNotBlank() },
                    p,
                    m,
                    disc,
                    stockQty.toIntOrNull(),
                    unit,
                    imageData,
                    available,
                    approved
                )
            }) { Text(if (existing == null) "Save Product" else "Update Product") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCategoryDialog(
    existing: CatalogCategory?,
    nextOrder: Int,
    onDismiss: () -> Unit,
    onSave: (code: String, name: String, iconName: String, imageData: String?, sortOrder: Int, active: Boolean) -> Unit
) {
    val context = LocalContext.current
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var code by remember(existing) { mutableStateOf(existing?.code ?: "") }
    var iconName by remember(existing) { mutableStateOf(existing?.iconName ?: "Category") }
    var imageData by remember(existing) { mutableStateOf(existing?.imageData) }
    var sortOrder by remember(existing) { mutableStateOf((existing?.sortOrder ?: nextOrder).toString()) }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { imageData = ImageUtils.encodeUriToBase64(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Category" else "Edit ${existing.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (existing == null) {
                            code = it.trim().uppercase().replace(Regex("[^A-Z0-9]+"), "_")
                        }
                    },
                    label = { Text("Category Name (e.g. Sweets & Mithai)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().replace(Regex("[^A-Z0-9_]"), "") },
                    label = { Text("Category Code (e.g. SWEETS)") },
                    singleLine = true,
                    enabled = existing == null
                )
                Text("Select Category Icon:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CATALOG_ICON_OPTIONS.forEach { (iName, vector) ->
                        FilterChip(
                            selected = iconName == iName,
                            onClick = { iconName = iName },
                            leadingIcon = { Icon(vector, contentDescription = iName, modifier = Modifier.size(16.dp)) },
                            label = { Text(iName) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (imageData == null) "Upload Image" else "Image ✓")
                    }
                    if (imageData != null) {
                        TextButton(onClick = { imageData = null }) { Text("Clear") }
                    }
                }
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter(Char::isDigit) },
                    label = { Text("Display Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val resolvedCode = code.ifBlank { name.trim().uppercase().replace(Regex("[^A-Z0-9]+"), "_") }
                onSave(resolvedCode, name, iconName, imageData, sortOrder.toIntOrNull() ?: nextOrder, active)
            }) { Text("Save Category") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminSubCategoryDialog(
    existing: CatalogSubCategory?,
    categoryOptions: List<Pair<String, String>>,
    nextOrder: Int,
    onDismiss: () -> Unit,
    onSave: (categoryCode: String, categoryName: String, name: String, iconName: String, imageData: String?, sortOrder: Int, active: Boolean) -> Unit
) {
    val context = LocalContext.current
    var selectedCatCode by remember(existing) { mutableStateOf(existing?.categoryCode ?: categoryOptions.firstOrNull()?.first ?: "FOOD") }
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var iconName by remember(existing) { mutableStateOf(existing?.iconName ?: "Category") }
    var imageData by remember(existing) { mutableStateOf(existing?.imageData) }
    var sortOrder by remember(existing) { mutableStateOf((existing?.sortOrder ?: nextOrder).toString()) }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { imageData = ImageUtils.encodeUriToBase64(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Sub-Category" else "Edit ${existing.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Parent Category:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categoryOptions.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedCatCode.equals(code, ignoreCase = true),
                            onClick = { selectedCatCode = code },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Sub-Category Name (e.g. Cakes, Biryani)") },
                    singleLine = true
                )
                Text("Select Icon:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CATALOG_ICON_OPTIONS.forEach { (iName, vector) ->
                        FilterChip(
                            selected = iconName == iName,
                            onClick = { iconName = iName },
                            leadingIcon = { Icon(vector, contentDescription = iName, modifier = Modifier.size(16.dp)) },
                            label = { Text(iName) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (imageData == null) "Upload Image" else "Image ✓")
                    }
                    if (imageData != null) {
                        TextButton(onClick = { imageData = null }) { Text("Clear") }
                    }
                }
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter(Char::isDigit) },
                    label = { Text("Display Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parentLabel = categoryOptions.firstOrNull { it.first.equals(selectedCatCode, ignoreCase = true) }?.second ?: selectedCatCode
                onSave(selectedCatCode, parentLabel, name, iconName, imageData, sortOrder.toIntOrNull() ?: nextOrder, active)
            }) { Text("Save Sub-Category") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminBannerDialog(
    existing: AppBanner?,
    categoryOptions: List<Pair<String, String>>,
    nextSlot: Int,
    onDismiss: () -> Unit,
    onSave: (title: String, subtitle: String?, badgeText: String?, targetCategoryCode: String?, imageData: String?, sortOrder: Int, active: Boolean) -> Unit
) {
    val context = LocalContext.current
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var subtitle by remember(existing) { mutableStateOf(existing?.subtitle ?: "") }
    var badgeText by remember(existing) { mutableStateOf(existing?.badgeText ?: "") }
    var targetCat by remember(existing) { mutableStateOf(existing?.targetCategoryCode ?: "") }
    var imageData by remember(existing) { mutableStateOf(existing?.imageData) }
    var sortOrder by remember(existing) { mutableStateOf((existing?.sortOrder ?: nextSlot).toString()) }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { imageData = ImageUtils.encodeUriToBase64(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add App Banner (Slot $nextSlot/10)" else "Edit Banner") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Banner Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.testTag("admin_banner_title_input")
                )
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle (optional)") }, singleLine = true)
                OutlinedTextField(value = badgeText, onValueChange = { badgeText = it }, label = { Text("Badge Text (e.g. 40% OFF)") }, singleLine = true)
                Text("Link Category (optional):", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = targetCat.isBlank(), onClick = { targetCat = "" }, label = { Text("None") })
                    categoryOptions.forEach { (code, label) ->
                        FilterChip(selected = targetCat == code, onClick = { targetCat = code }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (imageData == null) "Upload Banner Image" else "Image Selected ✓")
                    }
                    if (imageData != null) {
                        TextButton(onClick = { imageData = null }) { Text("Clear") }
                    }
                }
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter(Char::isDigit) },
                    label = { Text("Banner Slot (1 to 10)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val slot = (sortOrder.toIntOrNull() ?: nextSlot).coerceIn(1, 10)
                    onSave(
                        title,
                        subtitle.takeIf { it.isNotBlank() },
                        badgeText.takeIf { it.isNotBlank() },
                        targetCat.takeIf { it.isNotBlank() },
                        imageData,
                        slot,
                        active
                    )
                },
                modifier = Modifier.testTag("admin_save_banner_button")
            ) { Text("Save Banner") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
