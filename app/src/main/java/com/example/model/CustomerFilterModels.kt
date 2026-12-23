package com.example.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

enum class CustomerFilterType(val label: String, val valueHint: String) {
    RATING_MIN("Min Rating (★)", "e.g., 4.0 or 4.5"),
    MAX_PRICE("Max Price (₹)", "e.g., 200 or 350"),
    MIN_PRICE("Min Price (₹)", "e.g., 250"),
    MIN_DISCOUNT("Min Discount (%)", "e.g., 10 or 20"),
    DIETARY("Dietary Type", "PURE_VEG / VEG / NON_VEG"),
    MAX_PREP_TIME("Max Prep Time (mins)", "e.g., 20 or 30"),
    CUISINE_TAG("Cuisine / Keyword Tag", "e.g., Biryani, Chinese, Cake"),
    CATEGORY("Category Code", "e.g., FOOD, GROCERY, BAKERY"),
    SORT("Sort Order", "PRICE_LOW_TO_HIGH / RATING_HIGH_TO_LOW");

    companion object {
        fun fromRaw(raw: String?): CustomerFilterType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUISINE_TAG
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerFilterOption(
    val id: String = "",
    val label: String = "",
    val filterType: String = CustomerFilterType.CUISINE_TAG.name,
    val stringValue: String = "",
    val numericValue: Double = 0.0,
    val enabled: Boolean = true,
    val pinned: Boolean = true,
    val sortOrder: Int = 0
) {
    fun typeEnum(): CustomerFilterType = CustomerFilterType.fromRaw(filterType)

    fun ruleSummary(): String = when (typeEnum()) {
        CustomerFilterType.RATING_MIN -> "Rating ≥ ${"%.1f".format(numericValue)}★"
        CustomerFilterType.MAX_PRICE -> "Price ≤ ₹${numericValue.toInt()}"
        CustomerFilterType.MIN_PRICE -> "Price ≥ ₹${numericValue.toInt()}"
        CustomerFilterType.MIN_DISCOUNT -> if (numericValue <= 1.0) "Any Discount / Offer" else "Discount ≥ ${numericValue.toInt()}%"
        CustomerFilterType.DIETARY -> when (stringValue.uppercase()) {
            "PURE_VEG" -> "Pure Veg Stores"
            "NON_VEG" -> "Non-Veg Items"
            else -> "Veg Items"
        }
        CustomerFilterType.MAX_PREP_TIME -> "Prep ≤ ${numericValue.toInt()} mins"
        CustomerFilterType.CUISINE_TAG -> "Tag: ${stringValue.ifBlank { label }}"
        CustomerFilterType.CATEGORY -> "Category: ${stringValue.ifBlank { "FOOD" }}"
        CustomerFilterType.SORT -> "Sort: ${ProductSortOption.fromRaw(stringValue).label}"
    }

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.trim(),
        "label" to label.trim(),
        "filterType" to typeEnum().name,
        "stringValue" to stringValue.trim(),
        "numericValue" to (kotlin.math.round(numericValue.coerceAtLeast(0.0) * 100.0) / 100.0),
        "enabled" to enabled,
        "pinned" to pinned,
        "sortOrder" to sortOrder.coerceIn(0, 1000)
    )

    companion object {
        fun fromMap(map: Map<*, *>): CustomerFilterOption? {
            val id = (map["id"] as? String)?.trim().orEmpty()
            val label = (map["label"] as? String)?.trim().orEmpty()
            if (id.isBlank() || label.isBlank()) return null
            val rawType = (map["filterType"] as? String)?.trim().orEmpty()
            val stringVal = (map["stringValue"] as? String)?.trim().orEmpty()
            val numVal = (map["numericValue"] as? Number)?.toDouble() ?: 0.0
            val enabled = (map["enabled"] as? Boolean) ?: true
            val pinned = (map["pinned"] as? Boolean) ?: true
            val order = (map["sortOrder"] as? Number)?.toInt() ?: 0
            return CustomerFilterOption(
                id = id,
                label = label,
                filterType = CustomerFilterType.fromRaw(rawType).name,
                stringValue = stringVal,
                numericValue = numVal,
                enabled = enabled,
                pinned = pinned,
                sortOrder = order
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerFilterConfig(
    val filtersBarEnabled: Boolean = true,
    val showSortSection: Boolean = true,
    val showDietarySection: Boolean = true,
    val showPriceRangeSection: Boolean = true,
    val showRatingSection: Boolean = true,
    val showOffersOnlyToggle: Boolean = true,
    val showFastDeliveryToggle: Boolean = true,
    val maxPriceSliderCap: Double = 1000.0,
    val customOptions: List<CustomerFilterOption> = defaultOptions()
) {
    fun orderedEnabledOptions(): List<CustomerFilterOption> =
        customOptions
            .filter { it.enabled && it.id.isNotBlank() && it.label.isNotBlank() }
            .sortedBy { it.sortOrder }

    fun pinnedQuickOptions(): List<CustomerFilterOption> =
        orderedEnabledOptions().filter { it.pinned }

    companion object {
        fun defaultOptions(): List<CustomerFilterOption> = listOf(
            CustomerFilterOption(
                id = "rating_4_plus",
                label = "Rating 4.0+",
                filterType = CustomerFilterType.RATING_MIN.name,
                numericValue = 4.0,
                enabled = true,
                pinned = true,
                sortOrder = 0
            ),
            CustomerFilterOption(
                id = "great_offers",
                label = "Great Offers",
                filterType = CustomerFilterType.MIN_DISCOUNT.name,
                numericValue = 10.0,
                enabled = true,
                pinned = true,
                sortOrder = 1
            ),
            CustomerFilterOption(
                id = "under_200",
                label = "Under ₹200",
                filterType = CustomerFilterType.MAX_PRICE.name,
                numericValue = 200.0,
                enabled = true,
                pinned = true,
                sortOrder = 2
            ),
            CustomerFilterOption(
                id = "fast_prep_25",
                label = "Fast Prep ≤25m",
                filterType = CustomerFilterType.MAX_PREP_TIME.name,
                numericValue = 25.0,
                enabled = true,
                pinned = true,
                sortOrder = 3
            ),
            CustomerFilterOption(
                id = "pure_veg_only",
                label = "Pure Veg",
                filterType = CustomerFilterType.DIETARY.name,
                stringValue = "PURE_VEG",
                enabled = true,
                pinned = true,
                sortOrder = 4
            ),
            CustomerFilterOption(
                id = "sort_price_low",
                label = "Price: Low-High",
                filterType = CustomerFilterType.SORT.name,
                stringValue = ProductSortOption.PRICE_LOW_TO_HIGH.name,
                enabled = true,
                pinned = true,
                sortOrder = 5
            ),
            CustomerFilterOption(
                id = "sort_top_rated",
                label = "Top Rated",
                filterType = CustomerFilterType.SORT.name,
                stringValue = ProductSortOption.RATING_HIGH_TO_LOW.name,
                enabled = true,
                pinned = false,
                sortOrder = 6
            )
        )
    }
}

data class CustomerActiveFilters(
    val activeOptionIds: Set<String> = emptySet(),
    val minRating: Double? = null,
    val maxPrice: Double? = null,
    val offersOnly: Boolean = false,
    val fastPrepOnly: Boolean = false,
    val pureVegStoresOnly: Boolean = false
) {
    fun activeCount(config: CustomerFilterConfig, sortOption: ProductSortOption): Int {
        val enabledIds = config.orderedEnabledOptions()
            .filter { it.typeEnum() != CustomerFilterType.SORT }
            .map { it.id }
            .toSet()
        var count = activeOptionIds.count { it in enabledIds }
        if (config.showRatingSection && minRating != null && minRating > 0.0) count++
        if (config.showPriceRangeSection && maxPrice != null && maxPrice > 0.0) count++
        if (config.showOffersOnlyToggle && offersOnly) count++
        if (config.showFastDeliveryToggle && fastPrepOnly) count++
        if (config.showDietarySection && pureVegStoresOnly) count++
        if (config.showSortSection && sortOption != ProductSortOption.RECOMMENDED) count++
        return count
    }

    fun isAnyActive(config: CustomerFilterConfig, sortOption: ProductSortOption): Boolean =
        activeCount(config, sortOption) > 0
}

object CustomerFilterEngine {

    fun filterVendors(
        vendors: List<Vendor>,
        config: CustomerFilterConfig,
        activeFilters: CustomerActiveFilters
    ): List<Vendor> {
        if (!config.filtersBarEnabled) return vendors
        val activeOptions = config.orderedEnabledOptions()
            .filter { it.id in activeFilters.activeOptionIds }

        val minRatingFromOptions = activeOptions
            .filter { it.typeEnum() == CustomerFilterType.RATING_MIN }
            .maxOfOrNull { it.numericValue }
        val effectiveMinRating = listOfNotNull(
            if (config.showRatingSection) activeFilters.minRating else null,
            minRatingFromOptions
        ).maxOrNull()

        val maxPrepFromOptions = activeOptions
            .filter { it.typeEnum() == CustomerFilterType.MAX_PREP_TIME && it.numericValue > 0.0 }
            .minOfOrNull { it.numericValue.toInt() }
        val effectiveMaxPrep = listOfNotNull(
            if (config.showFastDeliveryToggle && activeFilters.fastPrepOnly) 25 else null,
            maxPrepFromOptions
        ).minOrNull()

        val requirePureVeg = (config.showDietarySection && activeFilters.pureVegStoresOnly) ||
            activeOptions.any {
                it.typeEnum() == CustomerFilterType.DIETARY &&
                    it.stringValue.equals("PURE_VEG", ignoreCase = true)
            }

        val requiredCategoryCodes = activeOptions
            .filter { it.typeEnum() == CustomerFilterType.CATEGORY && it.stringValue.isNotBlank() }
            .map { it.stringValue.trim().uppercase() }

        return vendors.filter { vendor ->
            val okRating = effectiveMinRating == null || vendor.rating >= effectiveMinRating
            val okPrep = effectiveMaxPrep == null || vendor.defaultPrepTimeMinutes <= effectiveMaxPrep
            val okPureVeg = !requirePureVeg || vendor.isVegetarianStore()
            val okCategory = requiredCategoryCodes.isEmpty() ||
                vendor.effectiveCategories().any { vc -> requiredCategoryCodes.any { categoriesMatch(vc, it) } }
            okRating && okPrep && okPureVeg && okCategory
        }
    }

    private fun canonicalCategoryKey(raw: String): String {
        val norm = raw.trim().uppercase().replace('-', '_').replace(' ', '_')
        return when (norm) {
            "VEGETABLE", "VEGETABLES", "VEGGIE", "VEGGIES", "SABZI", "PRODUCE" -> "VEGETABLES"
            "GROCERY", "GROCERIES", "KIRANA", "ESSENTIALS", "DAILY_NEEDS" -> "GROCERY"
            "BAKERY", "CAKE", "CAKES", "PASTRY", "PASTRIES", "SWEETS", "MITHAI", "DESSERT", "DESSERTS" -> "BAKERY"
            "FOOD", "FOODS", "RESTAURANT", "RESTAURANTS", "MEAL", "MEALS", "FASTFOOD", "FAST_FOOD" -> "FOOD"
            "DRINK", "DRINKS", "BEVERAGE", "BEVERAGES" -> "DRINKS"
            "SNACK", "SNACKS" -> "SNACKS"
            "FRUIT", "FRUITS" -> "FRUITS"
            else -> norm
        }
    }

    internal fun categoriesMatch(itemCategory: String, selectedCode: String): Boolean {
        val a = itemCategory.trim().uppercase()
        val b = selectedCode.trim().uppercase()
        if (a.isBlank() || b.isBlank()) return false
        if (a == b) return true
        if (canonicalCategoryKey(a) == canonicalCategoryKey(b)) return true
        if (a.removeSuffix("S") == b.removeSuffix("S") && a.length >= 3 && b.length >= 3) return true
        return false
    }

    private fun productMatchesCategory(product: Product, selectedCode: String): Boolean {
        if (categoriesMatch(product.category, selectedCode)) return true
        val sub = product.subCategory?.trim().orEmpty()
        if (sub.isNotBlank() && (categoriesMatch(sub, selectedCode) || sub.contains(selectedCode.trim(), ignoreCase = true))) {
            return true
        }
        return false
    }

    fun filterAndSortProducts(
        allProducts: List<Product>,
        localVendors: List<Vendor>,
        config: CustomerFilterConfig,
        activeFilters: CustomerActiveFilters,
        searchQuery: String,
        selectedCategoryCode: String?,
        selectedSubCategoryName: String?,
        highRatingsOnly: Boolean,
        sortOption: ProductSortOption,
        isLoggedIn: Boolean,
        strictVegMode: Boolean,
        vegItemsEnabled: Boolean,
        nonVegItemsEnabled: Boolean
    ): List<Product> {
        val vendorById = localVendors.associateBy { it.id.trim() }
        val vendorByName = localVendors.associateBy { it.shopName.trim().lowercase() }
        fun resolveVendor(prod: Product): Vendor? {
            val idKey = prod.vendorId.trim()
            if (idKey.isNotEmpty()) {
                vendorById[idKey]?.let { return it }
            }
            val nameKey = prod.vendorName.trim().lowercase()
            return if (idKey.isEmpty() && nameKey.isNotEmpty()) vendorByName[nameKey] else null
        }

        var list = allProducts.filter { it.available && resolveVendor(it) != null }

        if (!selectedCategoryCode.isNullOrBlank()) {
            list = list.filter { productMatchesCategory(it, selectedCategoryCode) }
        }
        if (!selectedSubCategoryName.isNullOrBlank()) {
            list = list.filter { it.subCategory?.equals(selectedSubCategoryName, ignoreCase = true) == true }
        }

        // Veg-only, Non-Veg-only, and All dietary modes (strictly aligned with store dietary type)
        val vegOnly = (isLoggedIn && strictVegMode) || (vegItemsEnabled && !nonVegItemsEnabled)
        val nonVegOnly = !vegOnly && !vegItemsEnabled && nonVegItemsEnabled
        val allDietary = !vegOnly && vegItemsEnabled && nonVegItemsEnabled
        val nonVegVendorIds = allProducts
            .asSequence()
            .filter { it.available && it.isNonVegItem() }
            .map { it.vendorId.trim() }
            .toSet()
        list = list.filter { prod ->
            val vendor = resolveVendor(prod)
            val isNonVeg = prod.isNonVegItem()
            when {
                allDietary -> true
                vegOnly -> (vendor?.isVegetarianStore() == true) && !isNonVeg
                nonVegOnly -> {
                    val isExplicitNonVegStore = vendor?.isNonVegetarianStore() == true
                    val vendorHasTaggedNonVeg = (vendor?.id?.trim() ?: "") in nonVegVendorIds
                    val servesNonVeg = vendor?.servesNonVeg(hasNonVegProducts = vendorHasTaggedNonVeg) == true
                    servesNonVeg && if (prod.category.equals("FOOD", ignoreCase = true) || prod.category.equals("BAKERY", ignoreCase = true)) {
                        isNonVeg || (isExplicitNonVegStore && !vendorHasTaggedNonVeg)
                    } else {
                        isExplicitNonVegStore || isNonVeg
                    }
                }
                else -> false
            }
        }

        if (highRatingsOnly) {
            list = list.filter { p ->
                val vRating = resolveVendor(p)?.rating ?: 0.0
                p.rating >= 4.0 || vRating >= 4.0
            }
        }

        // Admin-customizable filter options & filter sheet rules
        if (config.filtersBarEnabled) {
            val activeOptions = config.orderedEnabledOptions()
                .filter { it.id in activeFilters.activeOptionIds }

            val minRatingThreshold = listOfNotNull(
                if (config.showRatingSection) activeFilters.minRating else null,
                activeOptions.filter { it.typeEnum() == CustomerFilterType.RATING_MIN }.maxOfOrNull { it.numericValue }
            ).maxOrNull()

            if (minRatingThreshold != null && minRatingThreshold > 0.0) {
                list = list.filter { p ->
                    val vRating = resolveVendor(p)?.rating ?: 0.0
                    p.rating >= minRatingThreshold || vRating >= minRatingThreshold
                }
            }

            val maxPriceThreshold = listOfNotNull(
                if (config.showPriceRangeSection) activeFilters.maxPrice?.takeIf { it > 0.0 } else null,
                activeOptions.filter { it.typeEnum() == CustomerFilterType.MAX_PRICE && it.numericValue > 0.0 }.minOfOrNull { it.numericValue }
            ).minOrNull()
            if (maxPriceThreshold != null) {
                list = list.filter { it.price <= maxPriceThreshold }
            }

            val minPriceThreshold = activeOptions
                .filter { it.typeEnum() == CustomerFilterType.MIN_PRICE && it.numericValue > 0.0 }
                .maxOfOrNull { it.numericValue }
            if (minPriceThreshold != null) {
                list = list.filter { it.price >= minPriceThreshold }
            }

            val minDiscountThreshold = listOfNotNull(
                if (config.showOffersOnlyToggle && activeFilters.offersOnly) 1.0 else null,
                activeOptions.filter { it.typeEnum() == CustomerFilterType.MIN_DISCOUNT }.maxOfOrNull { it.numericValue.coerceAtLeast(1.0) }
            ).maxOrNull()
            if (minDiscountThreshold != null) {
                list = list.filter { p ->
                    val computedDiscount = p.discountPercent?.toDouble() ?: run {
                        val mrp = p.mrpPrice ?: 0.0
                        if (mrp > p.price && mrp > 0.0) ((mrp - p.price) / mrp) * 100.0 else 0.0
                    }
                    computedDiscount >= minDiscountThreshold
                }
            }

            val maxPrepMinutes = listOfNotNull(
                if (config.showFastDeliveryToggle && activeFilters.fastPrepOnly) 25 else null,
                activeOptions.filter { it.typeEnum() == CustomerFilterType.MAX_PREP_TIME && it.numericValue > 0.0 }.minOfOrNull { it.numericValue.toInt() }
            ).minOrNull()
            if (maxPrepMinutes != null) {
                list = list.filter { p ->
                    val prep = resolveVendor(p)?.defaultPrepTimeMinutes ?: 20
                    prep <= maxPrepMinutes
                }
            }

            // Dietary custom filter rules
            val dietaryRules = activeOptions
                .filter { it.typeEnum() == CustomerFilterType.DIETARY }
                .map { it.stringValue.trim().uppercase() }
            val requirePureVeg = (config.showDietarySection && activeFilters.pureVegStoresOnly) ||
                "PURE_VEG" in dietaryRules
            if (requirePureVeg) {
                list = list.filter { p ->
                    val v = resolveVendor(p)
                    val isVegItem = !p.isNonVegItem()
                    (v?.isVegetarianStore() == true) && isVegItem
                }
            }
            if ("VEG" in dietaryRules) {
                list = list.filter { !it.isNonVegItem() }
            }
            if ("NON_VEG" in dietaryRules) {
                list = list.filter { it.isNonVegItem() }
            }

            // Category custom filter rules (OR among selected category chips)
            val categoryRules = activeOptions
                .filter { it.typeEnum() == CustomerFilterType.CATEGORY && it.stringValue.isNotBlank() }
                .map { it.stringValue.trim().uppercase() }
            if (categoryRules.isNotEmpty()) {
                list = list.filter { p -> categoryRules.any { productMatchesCategory(p, it) } }
            }

            // Cuisine / keyword tag rules (OR among selected tags)
            val cuisineTags = activeOptions
                .filter { it.typeEnum() == CustomerFilterType.CUISINE_TAG }
                .map { it.stringValue.ifBlank { it.label }.trim().lowercase() }
                .filter { it.isNotBlank() }
            if (cuisineTags.isNotEmpty()) {
                list = list.filter { p ->
                    val v = resolveVendor(p)
                    val searchable = buildString {
                        append(p.name).append(' ')
                        append(p.category).append(' ')
                        append(p.subCategory.orEmpty()).append(' ')
                        append(p.description.orEmpty()).append(' ')
                        append(p.vendorName).append(' ')
                        append(v?.cuisineTags?.joinToString(" ").orEmpty())
                    }.lowercase()
                    cuisineTags.any { tag -> searchable.contains(tag) }
                }
            }
        }

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter { p ->
                val v = resolveVendor(p)
                p.name.lowercase().contains(q) ||
                    p.vendorName.lowercase().contains(q) ||
                    p.category.lowercase().contains(q) ||
                    (p.subCategory?.lowercase()?.contains(q) == true) ||
                    (p.description?.lowercase()?.contains(q) == true) ||
                    (v?.cuisineTags?.any { it.lowercase().contains(q) } == true)
            }
        }

        val effectiveSort = if (config.showSortSection) sortOption else ProductSortOption.RECOMMENDED
        return when (effectiveSort) {
            ProductSortOption.RECOMMENDED -> list
            ProductSortOption.RATING_HIGH_TO_LOW -> list.sortedByDescending { p ->
                maxOf(p.rating, resolveVendor(p)?.rating ?: 0.0)
            }
            ProductSortOption.PRICE_LOW_TO_HIGH -> list.sortedBy { it.price }
            ProductSortOption.PRICE_HIGH_TO_LOW -> list.sortedByDescending { it.price }
            ProductSortOption.DISCOUNT_HIGH_TO_LOW -> list.sortedByDescending { p ->
                p.discountPercent?.toDouble() ?: run {
                    val mrp = p.mrpPrice ?: 0.0
                    if (mrp > p.price && mrp > 0.0) ((mrp - p.price) / mrp) * 100.0 else 0.0
                }
            }
            ProductSortOption.FASTEST_PREP -> list.sortedBy { p ->
                resolveVendor(p)?.defaultPrepTimeMinutes ?: 20
            }
        }
    }
}
