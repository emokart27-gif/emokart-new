package com.example

import com.example.model.CatalogBrowseEngine
import com.example.model.CatalogCategory
import com.example.model.Product
import com.example.model.ProductSortOption
import com.example.model.Vendor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogBrowseEngineTest {

    private val dynamicCategories = listOf(
        CatalogCategory(id = "c1", code = "FOOD", name = "Food & Meals", sortOrder = 1, active = true),
        CatalogCategory(id = "c2", code = "BAKERY", name = "Bakery & Cakes", sortOrder = 2, active = true),
        CatalogCategory(id = "c3", code = "GROCERY", name = "Daily Grocery", sortOrder = 3, active = true)
    )

    private val vendors = listOf(
        Vendor(id = "v_veg", shopName = "Green Bowl Pure Veg", category = "FOOD", categories = listOf("FOOD", "BAKERY"), dietaryType = "PURE_VEG", approved = true, active = true),
        Vendor(id = "v_nonveg", shopName = "Royal Biryani House", category = "FOOD", categories = listOf("FOOD"), dietaryType = "NON_VEG", approved = true, active = true),
        Vendor(id = "v_groc", shopName = "FreshMart Kirana", category = "GROCERY", categories = listOf("GROCERY"), dietaryType = "PURE_VEG", approved = true, active = true)
    )

    private val products = listOf(
        Product(id = "p1", vendorId = "v_veg", vendorName = "Green Bowl Pure Veg", name = "Paneer Tikka", category = "FOOD", subCategory = "Starters", foodType = "VEG", price = 220.0, rating = 4.6, available = true, approved = true),
        Product(id = "p2", vendorId = "v_veg", vendorName = "Green Bowl Pure Veg", name = "Dal Makhani", category = "FOOD", subCategory = "Main Course", foodType = "VEG", price = 180.0, rating = 4.8, available = true, approved = true),
        Product(id = "p3", vendorId = "v_veg", vendorName = "Green Bowl Pure Veg", name = "Chocolate Truffle Cake", category = "BAKERY", subCategory = "Cakes", foodType = "VEG", price = 450.0, mrpPrice = 550.0, rating = 4.9, available = true, approved = true),
        Product(id = "p4", vendorId = "v_nonveg", vendorName = "Royal Biryani House", name = "Chicken Dum Biryani", category = "FOOD", subCategory = "Biryani", foodType = "NON_VEG", price = 290.0, rating = 4.7, available = true, approved = true),
        Product(id = "p5", vendorId = "v_groc", vendorName = "FreshMart Kirana", name = "Basmati Rice 5kg", category = "GROCERY", subCategory = null, foodType = "VEG", price = 520.0, rating = 4.5, available = true, approved = true)
    )

    @Test
    fun shopPageGroupsProductsCategoryWiseAndSectionWise() {
        val shopProducts = CatalogBrowseEngine.filterProductsByScopeAndDiet(
            allProducts = products,
            serviceableVendors = vendors,
            shopVendorId = "v_veg",
            vegOnly = false,
            nonVegOnly = false
        )
        assertEquals(3, shopProducts.size)

        val tabs = CatalogBrowseEngine.buildCategoryTabs(shopProducts, dynamicCategories)
        assertEquals(listOf("FOOD", "BAKERY"), tabs.map { it.code })
        assertEquals(listOf(2, 1), tabs.map { it.count })

        val sections = CatalogBrowseEngine.groupProductsByCategoryAndSection(
            products = shopProducts,
            dynamicCategories = dynamicCategories,
            selectedCategoryCode = null,
            selectedSectionTitle = null,
            searchQuery = ""
        )
        assertEquals(3, sections.size)
        assertEquals(listOf("Starters", "Main Course", "Cakes"), sections.map { it.sectionTitle })
        assertEquals(listOf("Food & Meals", "Food & Meals", "Bakery & Cakes"), sections.map { it.categoryTitle })
    }

    @Test
    fun categoryPageFiltersSectionWiseSearchAndSortCleanly() {
        val allLocal = CatalogBrowseEngine.filterProductsByScopeAndDiet(
            allProducts = products,
            serviceableVendors = vendors,
            shopVendorId = null,
            vegOnly = false,
            nonVegOnly = false
        )

        val foodSectionChips = CatalogBrowseEngine.buildSectionChips(allLocal, dynamicCategories, "FOOD")
        assertEquals(listOf("Starters", "Main Course", "Biryani"), foodSectionChips.map { it.sectionTitle })

        val biryaniOnly = CatalogBrowseEngine.groupProductsByCategoryAndSection(
            products = allLocal,
            dynamicCategories = dynamicCategories,
            selectedCategoryCode = "FOOD",
            selectedSectionTitle = "Biryani",
            searchQuery = "",
            sortOption = ProductSortOption.PRICE_LOW_TO_HIGH
        )
        assertEquals(1, biryaniOnly.size)
        assertEquals(listOf("p4"), biryaniOnly.first().products.map { it.id })

        // Blank subCategory falls back to clean section title ("Daily Essentials" for GROCERY)
        val grocerySections = CatalogBrowseEngine.groupProductsByCategoryAndSection(
            products = allLocal,
            dynamicCategories = dynamicCategories,
            selectedCategoryCode = "GROCERY",
            selectedSectionTitle = null,
            searchQuery = "rice"
        )
        assertEquals(1, grocerySections.size)
        assertEquals("Daily Essentials", grocerySections.first().sectionTitle)
        assertEquals("p5", grocerySections.first().products.first().id)
    }

    @Test
    fun dietaryModeFilteringWorksInsideCatalogPage() {
        val vegOnly = CatalogBrowseEngine.filterProductsByScopeAndDiet(
            allProducts = products,
            serviceableVendors = vendors,
            shopVendorId = null,
            vegOnly = true,
            nonVegOnly = false
        )
        assertTrue(vegOnly.none { it.isNonVegItem() })
        assertEquals(4, vegOnly.size)

        val nonVegOnly = CatalogBrowseEngine.filterProductsByScopeAndDiet(
            allProducts = products,
            serviceableVendors = vendors,
            shopVendorId = null,
            vegOnly = false,
            nonVegOnly = true
        )
        assertEquals(listOf("p4"), nonVegOnly.map { it.id })
    }
}
