package com.example

import com.example.data.DemoAdminStore
import com.example.model.AppReleaseConfig
import com.example.model.DeliverySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayReviewLiveSyncTest {

    @Test
    fun playReviewAdminEditsTrackDirtyScopesAndPersistForLiveAppReflection() {
        val store = DemoAdminStore()
        assertTrue(store.editedScopes.value.isEmpty())

        // 1. Update delivery & packaging settings
        store.saveDeliverySettings(
            DeliverySettings(
                platformFee = 12.0,
                defaultPackagingCharge = 18.0,
                orderGstPercent = 5.0
            )
        )
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_DELIVERY_SETTINGS))
        assertEquals(18.0, store.deliverySettings.value.defaultPackagingCharge, 0.001)

        // 2. Save banner & category & coupon
        store.saveBanner(
            existingId = null,
            title = "Diwali Mega Feast",
            subtitle = "Flat 40% OFF",
            badgeText = "LIVE",
            targetCategoryCode = "FOOD",
            imageData = null,
            active = true,
            sortOrder = 1
        )
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_BANNERS))
        assertTrue(store.banners.value.any { it.title == "Diwali Mega Feast" })

        store.saveCategory(
            existingId = null,
            name = "Biryani",
            description = "Hyderabadi & Lucknowi",
            iconName = "Restaurant",
            imageUrl = null,
            imageData = null,
            active = true,
            sortOrder = 1
        )
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_CATEGORIES))
        assertTrue(store.categories.value.any { it.name == "Biryani" })

        // 3. Update vendor packaging fee & product price
        val firstVendor = store.vendors.value.first()
        store.updateVendor(
            vendorId = firstVendor.id,
            transform = { it.copy(packagingFee = 22.0) },
            logType = "PACKAGING_UPDATED",
            logSummary = "Updated packaging to ₹22"
        )
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_VENDORS))
        assertEquals(22.0, store.vendors.value.first { it.id == firstVendor.id }.packagingFee, 0.001)

        val firstProduct = store.products.value.first()
        store.updateProduct(firstProduct.id) { it.copy(price = 249.0) }
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_PRODUCTS))
        assertEquals(249.0, store.products.value.first { it.id == firstProduct.id }.price, 0.001)

        // 4. Update App Release policy
        store.saveAppReleaseConfig(
            AppReleaseConfig(
                minSupportedVersionCode = 2,
                latestVersionCode = 5,
                recommendedUpdateMode = "FLEXIBLE"
            )
        )
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_APP_RELEASE))
        assertEquals(5, store.appReleaseConfig.value.latestVersionCode)

        // 5. Clearing edited scopes cleanly restores pure Cloud Firestore mode
        store.clearEditedScopes()
        assertFalse(store.isScopeEdited(DemoAdminStore.SCOPE_DELIVERY_SETTINGS))
        assertFalse(store.isScopeEdited(DemoAdminStore.SCOPE_BANNERS))
        assertTrue(store.editedScopes.value.isEmpty())
    }

    @Test
    fun adminCanSaveBannerWithoutTitle() {
        val store = DemoAdminStore()
        val initialCount = store.banners.value.size

        store.saveBanner(
            existingId = null,
            title = "   ",
            subtitle = null,
            badgeText = null,
            targetCategoryCode = "GROCERY",
            imageData = "data:image/png;base64,iVBORw0KGgo=",
            active = true,
            sortOrder = 3
        )

        assertEquals(initialCount + 1, store.banners.value.size)
        val saved = store.banners.value.firstOrNull { it.sortOrder == 3 && it.targetCategoryCode == "GROCERY" }
        assertTrue("Expected untitled banner to be saved", saved != null)
        assertEquals("", saved?.title)
        assertEquals("data:image/png;base64,iVBORw0KGgo=", saved?.imageData)
    }
}
