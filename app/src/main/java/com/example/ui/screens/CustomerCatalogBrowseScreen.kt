package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CartItem
import com.example.model.CatalogBrowseEngine
import com.example.model.CatalogCategory
import com.example.model.CustomerCatalogDestination
import com.example.model.CustomerFilterEngine
import com.example.model.Product
import com.example.model.ProductSortOption
import com.example.model.Vendor
import com.example.ui.components.CatalogProductDetailSheet
import com.example.ui.components.CatalogProductRowCard
import com.example.ui.components.CatalogSectionHeader
import com.example.ui.components.CatalogShopHeroCard
import com.example.ui.components.CatalogStickyCartBar
import com.example.ui.components.DietaryTypeBadge
import com.example.ui.components.ProductOrVendorImage
import com.example.ui.components.StarRatingBadge
import com.example.ui.components.VendorDietaryBadge
import com.example.ui.theme.LocalEmoKartExtendedColors

/**
 * Dedicated full-page Category / Shop catalog screen showing products organized
 * category-wise and section-wise with full Add-to-Cart, Buy Now, and Checkout support.
 */
@Composable
fun CustomerCatalogBrowseScreen(
    destination: CustomerCatalogDestination,
    currentPin: String,
    currentLocality: String,
    allApprovedProducts: List<Product>,
    allApprovedVendors: List<Vendor>,
    serviceableVendors: List<Vendor>,
    dynamicCategories: List<CatalogCategory>,
    cart: List<CartItem>,
    initialVegOnly: Boolean,
    initialNonVegOnly: Boolean,
    onBack: () -> Unit,
    onOpenShop: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onBuyNow: (Product) -> Unit,
    onProceedToCheckout: () -> Unit
) {
    BackHandler(onBack = onBack)

    val ext = LocalEmoKartExtendedColors.current
    val isShopMode = destination is CustomerCatalogDestination.ShopPage
    val shopVendor = remember(destination, allApprovedVendors, serviceableVendors) {
        if (destination is CustomerCatalogDestination.ShopPage) {
            serviceableVendors.firstOrNull { it.id == destination.vendorId }
                ?: allApprovedVendors.firstOrNull { it.id == destination.vendorId }
        } else null
    }

    // Local page state reset cleanly whenever the destination changes
    var selectedCategoryCode by remember(destination) {
        mutableStateOf(
            when (destination) {
                is CustomerCatalogDestination.CategoryPage -> destination.categoryCode
                is CustomerCatalogDestination.ShopPage -> null
            }
        )
    }
    var selectedSectionTitle by remember(destination) { mutableStateOf<String?>(null) }
    var searchQuery by remember(destination) { mutableStateOf("") }
    var sortOption by remember(destination) { mutableStateOf(ProductSortOption.RECOMMENDED) }
    var dietaryMode by remember(destination, initialVegOnly, initialNonVegOnly) {
        mutableStateOf(
            when {
                isShopMode -> "ALL"
                initialVegOnly -> "VEG"
                initialNonVegOnly -> "NON_VEG"
                else -> "ALL"
            }
        )
    }
    var inspectedProduct by remember { mutableStateOf<Product?>(null) }

    val scopedProducts = remember(
        allApprovedProducts,
        serviceableVendors,
        destination,
        dietaryMode
    ) {
        CatalogBrowseEngine.filterProductsByScopeAndDiet(
            allProducts = allApprovedProducts,
            serviceableVendors = serviceableVendors,
            shopVendorId = (destination as? CustomerCatalogDestination.ShopPage)?.vendorId,
            vegOnly = dietaryMode == "VEG",
            nonVegOnly = dietaryMode == "NON_VEG"
        )
    }

    val categoryTabs = remember(scopedProducts, dynamicCategories) {
        CatalogBrowseEngine.buildCategoryTabs(scopedProducts, dynamicCategories)
    }

    val sectionChips = remember(scopedProducts, dynamicCategories, selectedCategoryCode) {
        CatalogBrowseEngine.buildSectionChips(scopedProducts, dynamicCategories, selectedCategoryCode)
    }

    val groupedSections = remember(
        scopedProducts,
        dynamicCategories,
        selectedCategoryCode,
        selectedSectionTitle,
        searchQuery,
        sortOption
    ) {
        CatalogBrowseEngine.groupProductsByCategoryAndSection(
            products = scopedProducts,
            dynamicCategories = dynamicCategories,
            selectedCategoryCode = selectedCategoryCode,
            selectedSectionTitle = selectedSectionTitle,
            searchQuery = searchQuery,
            sortOption = sortOption
        )
    }

    val totalDisplayedProducts = remember(groupedSections) {
        groupedSections.sumOf { it.products.size }
    }

    // Shops serving the active category (shown on CategoryPage so customers can jump into any shop)
    val shopsInCategory = remember(serviceableVendors, scopedProducts, selectedCategoryCode, isShopMode) {
        val activeCategoryCode = selectedCategoryCode
        if (isShopMode) emptyList()
        else {
            val matchingVendorIds = scopedProducts
                .filter { prod ->
                    activeCategoryCode.isNullOrBlank() ||
                        CustomerFilterEngine.categoriesMatch(prod.category, activeCategoryCode)
                }
                .map { it.vendorId }
                .toSet()
            serviceableVendors.filter { v ->
                v.id in matchingVendorIds || (
                    !activeCategoryCode.isNullOrBlank() &&
                        v.effectiveCategories().any { CustomerFilterEngine.categoriesMatch(it, activeCategoryCode) }
                    )
            }
        }
    }

    val cartQuantities = remember(cart) { cart.associate { it.product.id to it.quantity } }
    val cartCount = remember(cart) { cart.sumOf { it.quantity } }
    val cartSubtotal = remember(cart) { cart.sumOf { it.product.price * it.quantity } }
    val cartVendorName = remember(cart) { cart.firstOrNull()?.product?.vendorName }

    val pageTitle = when (destination) {
        is CustomerCatalogDestination.ShopPage -> shopVendor?.shopName ?: "Shop Menu"
        is CustomerCatalogDestination.CategoryPage -> {
            val activeCategoryCode = selectedCategoryCode
            if (activeCategoryCode.isNullOrBlank()) {
                stringResource(R.string.catalog_all_categories)
            } else {
                CatalogBrowseEngine.resolveCategoryLabel(activeCategoryCode, dynamicCategories)
            }
        }
    }

    val pageSubtitle = buildString {
        append("$totalDisplayedProducts ${if (totalDisplayedProducts == 1) "product" else "products"}")
        if (currentPin.isNotBlank()) {
            append(" • PIN $currentPin")
        } else if (currentLocality.isNotBlank()) {
            append(" • $currentLocality")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (ext.isDark) 0.dp else 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("catalog_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Explore",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = pageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("catalog_page_title")
                        )
                        Text(
                            text = pageSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onProceedToCheckout,
                        modifier = Modifier.testTag("catalog_top_cart_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) { Text("$cartCount") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = "Open Cart & Checkout",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (cartCount > 0) {
                CatalogStickyCartBar(
                    cartCount = cartCount,
                    cartSubtotal = cartSubtotal,
                    cartVendorName = cartVendorName,
                    onProceedToCheckout = onProceedToCheckout
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("catalog_browse_list"),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 12.dp,
                bottom = if (cartCount > 0) 24.dp else 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Shop Hero Card (in Shop mode)
            if (isShopMode && shopVendor != null) {
                item(key = "shop_hero") {
                    CatalogShopHeroCard(
                        vendor = shopVendor,
                        totalProductCount = scopedProducts.size
                    )
                }
            }

            // Shops serving this Category (in Category mode)
            if (!isShopMode && shopsInCategory.isNotEmpty()) {
                item(key = "category_shops_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Shops in $pageTitle (${shopsInCategory.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(shopsInCategory, key = { "cat_shop_${it.id}" }) { shop ->
                                Card(
                                    modifier = Modifier
                                        .width(210.dp)
                                        .clickable { onOpenShop(shop.id) }
                                        .testTag("category_page_shop_card_${shop.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ProductOrVendorImage(
                                            imageData = shop.imageData,
                                            category = shop.category,
                                            contentDescription = shop.shopName,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = shop.shopName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                StarRatingBadge(shop.rating, shop.ratingCount)
                                                VendorDietaryBadge(dietaryType = shop.dietaryType)
                                            }
                                            Text(
                                                text = "Tap to open shop",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // In-page search bar
            item(key = "catalog_search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (isShopMode) stringResource(R.string.catalog_search_shop_hint)
                            else stringResource(R.string.catalog_search_category_hint)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search products",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input")
                )
            }

            // Dietary Mode Row (All | Veg | Non-Veg)
            item(key = "catalog_dietary_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val modes = listOf("ALL" to "All", "VEG" to "Veg", "NON_VEG" to "Non-Veg")
                    modes.forEach { (code, label) ->
                        val selected = dietaryMode == code
                        val bgColor = when {
                            selected && code == "ALL" -> MaterialTheme.colorScheme.primary
                            selected && code == "VEG" -> ext.vegToggleBg
                            selected && code == "NON_VEG" -> ext.nonVegToggleBg
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val borderColor = when {
                            selected && code == "ALL" -> MaterialTheme.colorScheme.primary
                            selected && code == "VEG" -> ext.vegToggleBorder
                            selected && code == "NON_VEG" -> ext.nonVegToggleBorder
                            else -> MaterialTheme.colorScheme.outline
                        }
                        val textColor = when {
                            selected && code == "ALL" -> MaterialTheme.colorScheme.onPrimary
                            selected && code == "VEG" -> ext.onStatusSuccessBg
                            selected && code == "NON_VEG" -> ext.onStatusErrorBg
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { dietaryMode = code }
                                .testTag("catalog_diet_$code"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = bgColor,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 38.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    when (code) {
                                        "ALL" -> Icon(
                                            Icons.Rounded.GridView,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        "VEG" -> DietaryTypeBadge(foodType = "VEG")
                                        else -> DietaryTypeBadge(foodType = "NON_VEG")
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category-Wise Filter Tabs
            if (categoryTabs.isNotEmpty()) {
                item(key = "catalog_category_tabs") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Browse by Category",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategoryCode == null,
                                    onClick = {
                                        selectedCategoryCode = null
                                        selectedSectionTitle = null
                                    },
                                    label = { Text("All (${scopedProducts.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("catalog_cat_tab_ALL")
                                )
                            }
                            items(categoryTabs, key = { "cat_tab_${it.code}" }) { tab ->
                                val activeCategoryCode = selectedCategoryCode
                                val isSel = activeCategoryCode != null &&
                                    CustomerFilterEngine.categoriesMatch(tab.code, activeCategoryCode)
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedCategoryCode = tab.code
                                        selectedSectionTitle = null
                                    },
                                    label = { Text("${tab.label} (${tab.count})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("catalog_cat_tab_${tab.code}")
                                )
                            }
                        }
                    }
                }
            }

            // Product-Section Filter Chips (sub-categories / menu groups)
            if (sectionChips.isNotEmpty()) {
                item(key = "catalog_section_chips") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.catalog_products_heading),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedSectionTitle == null,
                                    onClick = { selectedSectionTitle = null },
                                    label = { Text(stringResource(R.string.catalog_all_sections)) },
                                    modifier = Modifier.testTag("catalog_sec_chip_ALL")
                                )
                            }
                            itemsIndexed(
                                sectionChips,
                                key = { idx, sec -> "sec_${idx}_${sec.sectionTitle}" }
                            ) { _, sec ->
                                val isSel = selectedSectionTitle.equals(sec.sectionTitle, ignoreCase = true)
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedSectionTitle = if (isSel) null else sec.sectionTitle
                                    },
                                    label = { Text("${sec.sectionTitle} (${sec.count})") },
                                    modifier = Modifier.testTag("catalog_sec_chip_${sec.sectionTitle}")
                                )
                            }
                        }
                    }
                }
            }

            // Quick Sort Row
            item(key = "catalog_sort_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ProductSortOption.entries, key = { "sort_${it.name}" }) { opt ->
                        FilterChip(
                            selected = sortOption == opt,
                            onClick = { sortOption = opt },
                            label = { Text(opt.label) },
                            modifier = Modifier.testTag("catalog_sort_${opt.name}")
                        )
                    }
                }
            }

            // Grouped Category-Wise & Section-Wise Product Cards
            if (groupedSections.isEmpty()) {
                item(key = "catalog_empty_state") {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_empty_state_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No matching products found in this view.",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try clearing search, switching to All dietary mode, or viewing all categories and products.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedSectionTitle = null
                                    dietaryMode = "ALL"
                                    if (isShopMode) selectedCategoryCode = null
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("catalog_reset_filters_button")
                            ) {
                                Text("Show All Available Items")
                            }
                        }
                    }
                }
            } else {
                val showCategoryLabelOnHeaders = selectedCategoryCode == null
                groupedSections.forEach { section ->
                    item(key = "hdr_${section.sectionKey}") {
                        CatalogSectionHeader(
                            categoryTitle = section.categoryTitle,
                            sectionTitle = section.sectionTitle,
                            itemCount = section.products.size,
                            showCategoryBadge = showCategoryLabelOnHeaders
                        )
                    }
                    items(section.products, key = { "${section.sectionKey}_${it.id}" }) { product ->
                        CatalogProductRowCard(
                            product = product,
                            quantity = cartQuantities[product.id] ?: 0,
                            showVendorChip = !isShopMode,
                            onOpenVendor = if (!isShopMode) onOpenShop else null,
                            onOpenProductDetail = { inspectedProduct = it },
                            onAddToCart = onAddToCart,
                            onUpdateQty = onUpdateQty,
                            onBuyNow = onBuyNow
                        )
                    }
                }
            }
        }
    }

    inspectedProduct?.let { detailProd ->
        CatalogProductDetailSheet(
            product = detailProd,
            quantity = cartQuantities[detailProd.id] ?: 0,
            onDismiss = { inspectedProduct = null },
            onAddToCart = onAddToCart,
            onUpdateQty = onUpdateQty,
            onBuyNow = onBuyNow,
            onOpenVendor = if (!isShopMode) onOpenShop else null
        )
    }
}
