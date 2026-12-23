package com.example

import com.example.model.CustomerActiveFilters
import com.example.model.CustomerFilterConfig
import com.example.model.CustomerFilterEngine
import com.example.model.Product
import com.example.model.ProductSortOption
import com.example.model.Vendor
import com.example.model.VendorDietaryType
import org.junit.Assert.assertEquals
import org.junit.Test

class DietaryModeFilterTest {

    private val pureVegRestaurant = Vendor(
        id = "v_pure_veg",
        shopName = "Sattvik Bhavan",
        category = "FOOD",
        categories = listOf("FOOD"),
        dietaryType = "PURE_VEG",
        approved = true,
        active = true,
        vendorStatus = "ACTIVE"
    )

    private val vegCafe = Vendor(
        id = "v_veg",
        shopName = "Green Bowl Cafe",
        category = "FOOD",
        categories = listOf("FOOD"),
        dietaryType = "VEG",
        approved = true,
        active = true,
        vendorStatus = "ACTIVE"
    )

    private val nonVegRestaurant = Vendor(
        id = "v_non_veg",
        shopName = "Nawab Grill House",
        category = "FOOD",
        categories = listOf("FOOD"),
        dietaryType = "NON_VEG",
        approved = true,
        active = true,
        vendorStatus = "ACTIVE"
    )

    private val nonVegLabelVariantShop = Vendor(
        id = "v_non_veg_variant",
        shopName = "Fresh Fish & Chicken Point",
        category = "FOOD",
        categories = listOf("FOOD"),
        dietaryType = "Non-Veg",
        approved = true,
        active = true,
        vendorStatus = "ACTIVE"
    )

    private val mixedRestaurantWithNonVeg = Vendor(
        id = "v_both",
        shopName = "City Family Dine",
        category = "FOOD",
        categories = listOf("FOOD"),
        dietaryType = "BOTH",
        approved = true,
        active = true,
        vendorStatus = "ACTIVE"
    )

    private val groceryShop = Vendor(
        id = "v_grocery",
        shopName = "Daily Needs Mart",
        category = "GROCERY",
        categories = listOf("GROCERY"),
        dietaryType = "BOTH",
        approved = true,
        active = true,
        vendorStatus = "ACTIVE"
    )

    private val allVendors = listOf(
        pureVegRestaurant,
        vegCafe,
        nonVegRestaurant,
        nonVegLabelVariantShop,
        mixedRestaurantWithNonVeg,
        groceryShop
    )

    private val allProducts = listOf(
        Product(
            id = "p_paneer",
            vendorId = "v_pure_veg",
            vendorName = "Sattvik Bhavan",
            name = "Paneer Thali",
            category = "FOOD",
            foodType = "VEG",
            price = 180.0,
            approved = true,
            available = true
        ),
        Product(
            id = "p_salad",
            vendorId = "v_veg",
            vendorName = "Green Bowl Cafe",
            name = "Quinoa Bowl",
            category = "FOOD",
            foodType = "VEG",
            price = 160.0,
            approved = true,
            available = true
        ),
        Product(
            id = "p_kebabs",
            vendorId = "v_non_veg",
            vendorName = "Nawab Grill House",
            name = "Chicken Seekh Kebab",
            category = "FOOD",
            foodType = "NON_VEG",
            price = 260.0,
            approved = true,
            available = true
        ),
        Product(
            id = "p_nonveg_shop_veg_roti",
            vendorId = "v_non_veg",
            vendorName = "Nawab Grill House",
            name = "Rumali Roti",
            category = "FOOD",
            foodType = "VEG",
            price = 40.0,
            approved = true,
            available = true
        ),
        Product(
            id = "p_mixed_veg",
            vendorId = "v_both",
            vendorName = "City Family Dine",
            name = "Veg Fried Rice",
            category = "FOOD",
            foodType = "VEG",
            price = 150.0,
            approved = true,
            available = true
        ),
        Product(
            id = "p_mixed_nonveg",
            vendorId = "v_both",
            vendorName = "City Family Dine",
            name = "Chicken Curry",
            category = "FOOD",
            foodType = "Non-Veg",
            price = 240.0,
            approved = true,
            available = true
        ),
        Product(
            id = "p_rice_bag",
            vendorId = "v_grocery",
            vendorName = "Daily Needs Mart",
            name = "Basmati Rice 5kg",
            category = "GROCERY",
            foodType = "VEG",
            price = 499.0,
            approved = true,
            available = true
        )
    )

    @Test
    fun dietaryRawParsingNormalizesHyphensAndSpaces() {
        assertEquals(VendorDietaryType.NON_VEG, VendorDietaryType.fromRaw("Non-Veg"))
        assertEquals(VendorDietaryType.NON_VEG, VendorDietaryType.fromRaw("non veg"))
        assertEquals(VendorDietaryType.NON_VEG, VendorDietaryType.fromRaw("NON_VEG"))
        assertEquals(VendorDietaryType.PURE_VEG, VendorDietaryType.fromRaw("Pure Veg"))
    }

    @Test
    fun vegOnlyModeShowsOnlyVegetarianShopsAndVegItems() {
        val nonVegVendorIds = allProducts.filter { it.available && it.isNonVegItem() }.map { it.vendorId }.toSet()
        val visibleVendors = allVendors.filter {
            it.matchesDietaryMode(vegEnabled = true, nonVegEnabled = false, hasNonVegProducts = it.id in nonVegVendorIds)
        }
        assertEquals(listOf("v_pure_veg", "v_veg"), visibleVendors.map { it.id })

        val visibleProducts = CustomerFilterEngine.filterAndSortProducts(
            allProducts = allProducts,
            localVendors = visibleVendors,
            config = CustomerFilterConfig(),
            activeFilters = CustomerActiveFilters(),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = false
        )
        assertEquals(listOf("p_paneer", "p_salad"), visibleProducts.map { it.id })
    }

    @Test
    fun nonVegOnlyModeShowsNonVegShopsAndBothRestaurantsWithNonVegDishesOnly() {
        val nonVegVendorIds = allProducts.filter { it.available && it.isNonVegItem() }.map { it.vendorId }.toSet()
        val visibleVendors = allVendors.filter {
            it.matchesDietaryMode(vegEnabled = false, nonVegEnabled = true, hasNonVegProducts = it.id in nonVegVendorIds)
        }
        // Dedicated NON_VEG shops (even with variant label or 0 items) AND BOTH restaurants serving NON_VEG dishes show;
        // Pure Veg, Veg, and Grocery/other shops without NON_VEG dishes stay hidden.
        assertEquals(listOf("v_non_veg", "v_non_veg_variant", "v_both"), visibleVendors.map { it.id })

        val visibleProducts = CustomerFilterEngine.filterAndSortProducts(
            allProducts = allProducts,
            localVendors = visibleVendors,
            config = CustomerFilterConfig(),
            activeFilters = CustomerActiveFilters(),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = false,
            nonVegItemsEnabled = true
        )
        // Only Non-Veg dishes appear (not Veg Fried Rice, Rumali Roti, Paneer Thali, or Grocery)
        assertEquals(listOf("p_kebabs", "p_mixed_nonveg"), visibleProducts.map { it.id })
    }

    @Test
    fun allModeShowsAllRestaurantsShopsAndProducts() {
        val nonVegVendorIds = allProducts.filter { it.available && it.isNonVegItem() }.map { it.vendorId }.toSet()
        val visibleVendors = allVendors.filter {
            it.matchesDietaryMode(vegEnabled = true, nonVegEnabled = true, hasNonVegProducts = it.id in nonVegVendorIds)
        }
        assertEquals(
            listOf("v_pure_veg", "v_veg", "v_non_veg", "v_non_veg_variant", "v_both", "v_grocery"),
            visibleVendors.map { it.id }
        )

        val visibleProducts = CustomerFilterEngine.filterAndSortProducts(
            allProducts = allProducts,
            localVendors = visibleVendors,
            config = CustomerFilterConfig(),
            activeFilters = CustomerActiveFilters(),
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
        assertEquals(allProducts.map { it.id }, visibleProducts.map { it.id })
    }

    @Test
    fun dynamicCategoryAliasesMatchProductsInMenuAndEssentials() {
        val bakeryShop = Vendor(
            id = "v_bakery",
            shopName = "Sweet Crust",
            category = "BAKERY",
            categories = listOf("BAKERY"),
            dietaryType = "PURE_VEG",
            approved = true,
            active = true,
            vendorStatus = "ACTIVE"
        )
        val vegShop = Vendor(
            id = "v_sabzi",
            shopName = "Fresh Sabzi",
            category = "VEGETABLES",
            categories = listOf("VEGETABLES"),
            dietaryType = "PURE_VEG",
            approved = true,
            active = true,
            vendorStatus = "ACTIVE"
        )
        val products = listOf(
            Product(
                id = "p_cake",
                vendorId = "v_bakery",
                vendorName = "Sweet Crust",
                name = "Chocolate Truffle Cake",
                category = "BAKERY",
                subCategory = "Cakes",
                foodType = "VEG",
                price = 450.0,
                approved = true,
                available = true
            ),
            Product(
                id = "p_tomato",
                vendorId = "v_sabzi",
                vendorName = "Fresh Sabzi",
                name = "Fresh Tomatoes",
                category = "VEGETABLES",
                foodType = "VEG",
                price = 40.0,
                approved = true,
                available = true
            )
        )

        val cakeResults = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = listOf(bakeryShop, vegShop),
            config = CustomerFilterConfig(),
            activeFilters = CustomerActiveFilters(),
            searchQuery = "",
            selectedCategoryCode = "CAKE",
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = true
        )
        assertEquals(listOf("p_cake"), cakeResults.map { it.id })

        val vegetableResults = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = listOf(bakeryShop, vegShop),
            config = CustomerFilterConfig(),
            activeFilters = CustomerActiveFilters(),
            searchQuery = "",
            selectedCategoryCode = "VEGETABLE",
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = true,
            nonVegItemsEnabled = true
        )
        assertEquals(listOf("p_tomato"), vegetableResults.map { it.id })
    }

    @Test
    fun dedicatedNonVegShopMenuItemsShowEvenWhenFoodTypeNotToggledFromDefault() {
        val products = listOf(
            Product(
                id = "p_untagged_nonveg_shop_item",
                vendorId = "v_non_veg_variant",
                vendorName = "Fresh Fish & Chicken Point",
                name = "Fresh Rohu Fish 1kg",
                category = "FOOD",
                foodType = "VEG",
                price = 280.0,
                approved = true,
                available = true
            )
        )
        val visibleProducts = CustomerFilterEngine.filterAndSortProducts(
            allProducts = products,
            localVendors = listOf(nonVegLabelVariantShop),
            config = CustomerFilterConfig(),
            activeFilters = CustomerActiveFilters(),
            searchQuery = "",
            selectedCategoryCode = null,
            selectedSubCategoryName = null,
            highRatingsOnly = false,
            sortOption = ProductSortOption.RECOMMENDED,
            isLoggedIn = false,
            strictVegMode = false,
            vegItemsEnabled = false,
            nonVegItemsEnabled = true
        )
        assertEquals(listOf("p_untagged_nonveg_shop_item"), visibleProducts.map { it.id })
    }
}
