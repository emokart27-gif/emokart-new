package com.example.model

/**
 * Navigation destination for the dedicated full-page Customer Category / Shop browse experience.
 */
sealed class CustomerCatalogDestination {
    data class CategoryPage(
        val categoryCode: String?,
        val categoryTitle: String
    ) : CustomerCatalogDestination()

    data class ShopPage(
        val vendorId: String
    ) : CustomerCatalogDestination()
}

data class CatalogCategoryTab(
    val code: String,
    val label: String,
    val count: Int
)

data class CatalogSectionChip(
    val sectionTitle: String,
    val count: Int
)

data class CatalogProductSection(
    val sectionKey: String,
    val categoryCode: String,
    val categoryTitle: String,
    val sectionTitle: String,
    val products: List<Product>
)

/**
 * Pure, testable grouping & filtering engine that organizes products
 * category-wise and section-wise for both Category pages and Shop pages.
 */
object CatalogBrowseEngine {

    fun resolveCategoryLabel(
        categoryCode: String,
        dynamicCategories: List<CatalogCategory>
    ): String {
        val clean = categoryCode.trim()
        if (clean.isBlank()) return "General"
        dynamicCategories.firstOrNull {
            CustomerFilterEngine.categoriesMatch(it.code, clean)
        }?.let { return it.name }

        StoreCategory.entries.firstOrNull {
            CustomerFilterEngine.categoriesMatch(it.name, clean)
        }?.let { return it.label }

        return clean
            .lowercase()
            .replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { ch -> ch.uppercaseChar() }
            }
    }

    fun resolveSectionTitle(product: Product, categoryLabel: String): String {
        val rawSub = product.subCategory?.trim().orEmpty()
        if (rawSub.isNotBlank()) return rawSub
        return when (product.category.trim().uppercase()) {
            "FOOD" -> "Signature Menu"
            "BAKERY" -> "Fresh Bakes & Sweets"
            "GROCERY" -> "Daily Essentials"
            "VEGETABLES" -> "Farm Fresh Produce"
            else -> "Featured $categoryLabel"
        }
    }

    /**
     * Filters products belonging to serviceable local vendors (and optionally a specific shop)
     * according to the active dietary mode (All / Veg / Non-Veg).
     */
    fun filterProductsByScopeAndDiet(
        allProducts: List<Product>,
        serviceableVendors: List<Vendor>,
        shopVendorId: String?,
        vegOnly: Boolean,
        nonVegOnly: Boolean
    ): List<Product> {
        val vendorById = serviceableVendors.associateBy { it.id.trim() }
        val base = allProducts.filter { prod ->
            if (!prod.available) return@filter false
            val vId = prod.vendorId.trim()
            if (shopVendorId != null) {
                vId == shopVendorId.trim()
            } else {
                vId in vendorById
            }
        }
        val nonVegVendorIds = allProducts
            .asSequence()
            .filter { it.available && it.isNonVegItem() }
            .map { it.vendorId.trim() }
            .toSet()

        return base.filter { prod ->
            val vendor = vendorById[prod.vendorId.trim()]
            val isNonVeg = prod.isNonVegItem()
            when {
                vegOnly -> {
                    val storeOk = vendor == null || vendor.isVegetarianStore()
                    storeOk && !isNonVeg
                }
                nonVegOnly -> {
                    val isExplicitNonVegStore = vendor?.isNonVegetarianStore() == true
                    val vendorHasTaggedNonVeg = prod.vendorId.trim() in nonVegVendorIds
                    val servesNonVeg = vendor == null || vendor.servesNonVeg(hasNonVegProducts = vendorHasTaggedNonVeg)
                    servesNonVeg && if (prod.category.equals("FOOD", ignoreCase = true) || prod.category.equals("BAKERY", ignoreCase = true)) {
                        isNonVeg || (isExplicitNonVegStore && !vendorHasTaggedNonVeg)
                    } else {
                        isExplicitNonVegStore || isNonVeg
                    }
                }
                else -> true
            }
        }
    }

    /**
     * Builds ordered category tabs with item counts for the current product pool.
     */
    fun buildCategoryTabs(
        products: List<Product>,
        dynamicCategories: List<CatalogCategory>
    ): List<CatalogCategoryTab> {
        if (products.isEmpty()) return emptyList()
        val sortOrderByCode = dynamicCategories.associate { it.code.trim().uppercase() to it.sortOrder }
        val grouped = LinkedHashMap<String, MutableList<Product>>()
        products.forEach { prod ->
            val canonicalCode = dynamicCategories.firstOrNull {
                CustomerFilterEngine.categoriesMatch(it.code, prod.category)
            }?.code?.trim()?.uppercase()
                ?: prod.category.trim().uppercase().ifBlank { "GENERAL" }
            grouped.getOrPut(canonicalCode) { mutableListOf() }.add(prod)
        }
        return grouped.entries
            .map { (code, items) ->
                CatalogCategoryTab(
                    code = code,
                    label = resolveCategoryLabel(code, dynamicCategories),
                    count = items.size
                )
            }
            .sortedWith(
                compareBy<CatalogCategoryTab> { sortOrderByCode[it.code] ?: Int.MAX_VALUE }
                    .thenBy { it.label.lowercase() }
            )
    }

    /**
     * Builds section (sub-category) chips for quick navigation within the active category.
     */
    fun buildSectionChips(
        products: List<Product>,
        dynamicCategories: List<CatalogCategory>,
        selectedCategoryCode: String?
    ): List<CatalogSectionChip> {
        val catFiltered = if (selectedCategoryCode.isNullOrBlank()) {
            products
        } else {
            products.filter { prod ->
                CustomerFilterEngine.categoriesMatch(prod.category, selectedCategoryCode) ||
                    prod.subCategory?.let { CustomerFilterEngine.categoriesMatch(it, selectedCategoryCode) } == true
            }
        }
        if (catFiltered.isEmpty()) return emptyList()
        val counts = LinkedHashMap<String, Int>()
        catFiltered.forEach { prod ->
            val catLabel = resolveCategoryLabel(prod.category, dynamicCategories)
            val sec = resolveSectionTitle(prod, catLabel)
            counts[sec] = (counts[sec] ?: 0) + 1
        }
        return counts.entries.map { (title, cnt) -> CatalogSectionChip(title, cnt) }
    }

    /**
     * Groups matching products first category-wise and then section-wise (by subCategory),
     * applying search and sort rules cleanly.
     */
    fun groupProductsByCategoryAndSection(
        products: List<Product>,
        dynamicCategories: List<CatalogCategory>,
        selectedCategoryCode: String?,
        selectedSectionTitle: String?,
        searchQuery: String,
        sortOption: ProductSortOption = ProductSortOption.RECOMMENDED
    ): List<CatalogProductSection> {
        val q = searchQuery.trim().lowercase()
        val filtered = products.filter { prod ->
            val matchesCat = selectedCategoryCode.isNullOrBlank() ||
                CustomerFilterEngine.categoriesMatch(prod.category, selectedCategoryCode) ||
                prod.subCategory?.let { CustomerFilterEngine.categoriesMatch(it, selectedCategoryCode) } == true
            if (!matchesCat) return@filter false

            val catLabel = resolveCategoryLabel(prod.category, dynamicCategories)
            val secTitle = resolveSectionTitle(prod, catLabel)
            val matchesSec = selectedSectionTitle.isNullOrBlank() ||
                secTitle.equals(selectedSectionTitle.trim(), ignoreCase = true)
            if (!matchesSec) return@filter false

            if (q.isBlank()) return@filter true
            prod.name.lowercase().contains(q) ||
                prod.vendorName.lowercase().contains(q) ||
                prod.category.lowercase().contains(q) ||
                (prod.subCategory?.lowercase()?.contains(q) == true) ||
                (prod.description?.lowercase()?.contains(q) == true) ||
                (prod.offerTag?.lowercase()?.contains(q) == true)
        }
        if (filtered.isEmpty()) return emptyList()

        val sortOrderByCode = dynamicCategories.associate { it.code.trim().uppercase() to it.sortOrder }

        val byCategory = LinkedHashMap<String, MutableList<Product>>()
        filtered.forEach { prod ->
            val canonicalCode = dynamicCategories.firstOrNull {
                CustomerFilterEngine.categoriesMatch(it.code, prod.category)
            }?.code?.trim()?.uppercase()
                ?: prod.category.trim().uppercase().ifBlank { "GENERAL" }
            byCategory.getOrPut(canonicalCode) { mutableListOf() }.add(prod)
        }

        val orderedCategoryCodes = byCategory.keys.sortedWith(
            compareBy<String> { sortOrderByCode[it] ?: Int.MAX_VALUE }
                .thenBy { resolveCategoryLabel(it, dynamicCategories).lowercase() }
        )

        val result = mutableListOf<CatalogProductSection>()
        orderedCategoryCodes.forEach { catCode ->
            val catLabel = resolveCategoryLabel(catCode, dynamicCategories)
            val catProducts = byCategory[catCode].orEmpty()
            val bySection = LinkedHashMap<String, MutableList<Product>>()
            catProducts.forEach { prod ->
                val secTitle = resolveSectionTitle(prod, catLabel)
                bySection.getOrPut(secTitle) { mutableListOf() }.add(prod)
            }
            bySection.forEach { (secTitle, secProducts) ->
                val sortedItems = when (sortOption) {
                    ProductSortOption.PRICE_LOW_TO_HIGH -> secProducts.sortedBy { it.price }
                    ProductSortOption.PRICE_HIGH_TO_LOW -> secProducts.sortedByDescending { it.price }
                    ProductSortOption.RATING_HIGH_TO_LOW -> secProducts.sortedByDescending { it.rating }
                    ProductSortOption.DISCOUNT_HIGH_TO_LOW -> secProducts.sortedByDescending { it.effectiveDiscountPercent() }
                    ProductSortOption.FASTEST_PREP,
                    ProductSortOption.RECOMMENDED -> secProducts.sortedWith(
                        compareByDescending<Product> { it.effectiveDiscountPercent() > 0 }
                            .thenByDescending { it.rating }
                            .thenBy { it.price }
                    )
                }
                result.add(
                    CatalogProductSection(
                        sectionKey = "${catCode}__${secTitle.lowercase()}",
                        categoryCode = catCode,
                        categoryTitle = catLabel,
                        sectionTitle = secTitle,
                        products = sortedItems
                    )
                )
            }
        }
        return result
    }
}
