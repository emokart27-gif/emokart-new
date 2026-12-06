package com.example

import com.example.model.CustomerActiveFilters
import com.example.model.CustomerFilterConfig
import com.example.model.CustomerFilterEngine
import com.example.model.CustomerFilterOption
import com.example.model.CustomerFilterType
import com.example.model.Product
import com.example.model.ProductSortOption
import com.example.model.Vendor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerFiltersTest {

    private val pureVegFastVendor = Vendor(
        id = "v_veg_fast",
        shopName = "Green Leaf Kitchen",
        category = "FOOD",
        categories = listOf("FOOD"),
        dietaryType = "PURE_VEG",
        rating = 4.6,
        defaultPrepTimeMinutes = 15,
        cuisineTags = listOf("South Indian", "Dosa", "Tiffin"),
        approved = true,
        active = true,
        vendorStatus = "ACTIVE"
    )

    private val nonVegSlowVendor = Vendor(
        id = "v_nonveg",
        shopName = "Royal Biryani House",
        category = "FOOD",
        categories = listOf("FOOD"),
        dietaryType = "BOTH",
        rating = 4.2,
        defaultPrepTimeMinutes = 35,
        cuisineTags = listOf("Hyderabadi", "Biryani", "Kebabs"),
        approved = true,
        active = true,
        vendorStatus = "ACTIVE"
    )

    private val products = listOf(
        Product(
            id = "p_dosa",
            vendorId = "v_veg_fast",
            vendorName = "Green Leaf Kitchen",
            name = "Masala Dosa",
            category = "FOOD",
            foodType = "VEG",
            price = 120.0,
            mrpPrice = 150.0,
            discountPercent = 20,
            rating = 4.7,
            approved = true,
            available = true
        ),
        Product(
            id = "p_biryani",
            vendorId = "v_nonveg",
            vendorName = "Royal Biryani House",
            name = "Chicken Dum Biryani",
            category = "FOOD",
            foodType = "NON_VEG",
            price = 280.0,
            mrpPrice = 280.0,
            discountPercent = 0,
            rating = 4.4,
            approved = true,
            available = true
        ),
        Product(
            id = "p_thali",
            vendorId = "v_veg_fast",
            vendorName = "Green Leaf Kitchen",
            name = "Mini Veg Thali",
            category = "FOOD",
            foodType = "VEG",
            price = 220.0,
            mrpPrice = 250.0,
            discountPercent = 12,
            rating = 3.8,
            approved = true,
            available = true
        )
    )

    @Test
    fun adminCustomFilterChipsFilterByPriceDiscountPrepTimeAndCuisineTag() {
        val customConfig = CustomerFilterConfig(
            customOptions = listOf(
                CustomerFilterOption(
                    id = "under_200",
                    label = "Under ₹200",
                    filterType = CustomerFilterType.MAX_PRICE.name,
                    numericValue = 200.0,
                    enabled = true,
                    pinned = true,
                    sortOrder = 0
                ),
                CustomerFilterOption(
                    id = "biryani_tag",
                    label = "Biryani",
                    filterType = CustomerFilterType.CUISINE_TAG.name,
                    stringValue = "Biryani",
                    enabled = true,
                    pinned = true,
                    sortOrder = 1
                ),
                CustomerFilterOption(
                    id = "disabled_filter",
                    label = "Disabled ₹50",
                    filterType = CustomerFilterType.MAX_PRICE.name,
                    numericValue = 50.0,
                    enabled = false,
                    pinned = true,
                    sortOrder = 2
                )
            )
        )

        val vendors = listOf(pureVegFastVendor, nonVegSlowVendor)

        // Under ₹200 returns only Masala Dosa (₹120)
        val under200 = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = vendors,
            config = customConfig,
            activeFilters = CustomerActiveFilters(activeOptionIds = setOf("under_200")),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = true
        )
        assertEquals(listOf("p_dosa"), under200.map { it.id })

        // Cuisine tag "Biryani" returns only Chicken Dum Biryani
        val biryaniOnly = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = vendors,
            config = customConfig,
            activeFilters = CustomerActiveFilters(activeOptionIds = setOf("biryani_tag")),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = true
        )
        assertEquals(listOf("p_biryani"), biryaniOnly.map { it.id })

        // Disabled Admin filter chip has no effect even if its ID was previously selected
        val disabledIgnored = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = vendors,
            config = customConfig,
            activeFilters = CustomerActiveFilters(activeOptionIds = setOf("disabled_filter")),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = true
        )
        assertEquals(3, disabledIgnored.size)
    }

    @Test
    fun filterSheetTogglesAndSortingRespectAdminVisibilityControls() {
        val config = CustomerFilterConfig()
        val vendors = listOf(pureVegFastVendor, nonVegSlowVendor)

        // Pure Veg + Fast Prep filters both vendors and products
        val filteredVendors = CustomerFilterEngine.filterVendors(
            vendors = vendors,
            config = config,
            activeFilters = CustomerActiveFilters(pureVegStoresOnly = true, fastPrepOnly = true)
        )
        assertEquals(listOf("v_veg_fast"), filteredVendors.map { it.id })

        // Best Discounts sort puts 20% off first, then 12%, then 0%
        val byDiscount = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = vendors,
            config = config,
            activeFilters = CustomerActiveFilters(),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.DISCOUNT_HIGH_TO_LOW,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = true
        )
        assertEquals(listOf("p_dosa", "p_thali", "p_biryani"), byDiscount.map { it.id })

        // Price High-Low sort
        val byPriceDesc = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = vendors,
            config = config,
            activeFilters = CustomerActiveFilters(),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.PRICE_HIGH_TO_LOW,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = true
        )
        assertEquals(listOf("p_biryani", "p_thali", "p_dosa"), byPriceDesc.map { it.id })

        // When Admin turns off filtersBarEnabled, active customer filters are bypassed cleanly
        val barDisabled = config.copy(filtersBarEnabled = false)
        val allReturned = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = vendors,
            config = barDisabled,
            activeFilters = CustomerActiveFilters(offersOnly = true, maxPrice = 100.0),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = true
        )
        assertEquals(3, allReturned.size)
        assertTrue(CustomerActiveFilters(offersOnly = true, maxPrice = 200.0).activeCount(config, ProductSortOption.PRICE_LOW_TO_HIGH) == 3)
    }
}
