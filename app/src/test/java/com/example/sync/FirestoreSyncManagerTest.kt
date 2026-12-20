package com.example.sync

import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FirestoreSyncManagerTest {

    @Test
    fun `generateIdempotencyKey is deterministic and case-insensitive`() {
        val k1 = FirestoreSyncManager.generateIdempotencyKey("global", "APP_RELEASE", "app_release", "rev_5")
        val k2 = FirestoreSyncManager.generateIdempotencyKey("GLOBAL", "app_release", "APP_RELEASE", "REV_5")
        val k3 = FirestoreSyncManager.generateIdempotencyKey("GLOBAL", "app_release", "APP_RELEASE", "REV_6")

        assertEquals(k1, k2)
        assertNotEquals(k1, k3)
        assertTrue(k1.startsWith("idem_apprelease_"))
    }

    @Test
    fun `isRetryableFirestoreError retries transient errors and rejects RBAC or validation failures`() {
        val unavailable = FirebaseFirestoreException("offline", FirebaseFirestoreException.Code.UNAVAILABLE)
        val aborted = FirebaseFirestoreException("conflict", FirebaseFirestoreException.Code.ABORTED)
        val deadline = FirebaseFirestoreException("timeout", FirebaseFirestoreException.Code.DEADLINE_EXCEEDED)
        val permissionDenied = FirebaseFirestoreException("denied", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        val invalidArg = FirebaseFirestoreException("bad input", FirebaseFirestoreException.Code.INVALID_ARGUMENT)

        assertTrue(FirestoreSyncManager.isRetryableFirestoreError(unavailable))
        assertTrue(FirestoreSyncManager.isRetryableFirestoreError(aborted))
        assertTrue(FirestoreSyncManager.isRetryableFirestoreError(deadline))
        assertTrue(FirestoreSyncManager.isRetryableFirestoreError(IOException("network reset")))
        assertFalse(FirestoreSyncManager.isRetryableFirestoreError(permissionDenied))
        assertFalse(FirestoreSyncManager.isRetryableFirestoreError(invalidArg))
    }

    @Test
    fun `computeBackoffDelayMillis scales exponentially and caps at maxDelayMillis`() {
        assertEquals(450L, FirestoreSyncManager.computeBackoffDelayMillis(attempt = 1, initialDelayMillis = 450L, maxDelayMillis = 2000L))
        assertEquals(900L, FirestoreSyncManager.computeBackoffDelayMillis(attempt = 2, initialDelayMillis = 450L, maxDelayMillis = 2000L))
        assertEquals(1800L, FirestoreSyncManager.computeBackoffDelayMillis(attempt = 3, initialDelayMillis = 450L, maxDelayMillis = 2000L))
        assertEquals(2000L, FirestoreSyncManager.computeBackoffDelayMillis(attempt = 4, initialDelayMillis = 450L, maxDelayMillis = 2000L))
    }

    @Test
    fun `executeWithRetryBackoff retries transient failures and succeeds`() = runBlocking {
        var attempts = 0
        val value = FirestoreSyncManager.executeWithRetryBackoff(
            operationTag = "TEST_RETRY",
            direction = "USERS_TO_ADMIN",
            idempotencyKey = "idem_test_1",
            maxAttempts = 3,
            initialDelayMillis = 100L,
            maxDelayMillis = 200L
        ) { attempt ->
            attempts = attempt
            if (attempt < 3) {
                throw FirebaseFirestoreException("transient", FirebaseFirestoreException.Code.UNAVAILABLE)
            }
            "SYNCED"
        }

        assertEquals("SYNCED", value)
        assertEquals(3, attempts)
    }

    @Test
    fun `executeWithRetryBackoff fails fast on PERMISSION_DENIED without retrying`() = runBlocking {
        var attempts = 0
        var thrown: Throwable? = null
        try {
            FirestoreSyncManager.executeWithRetryBackoff(
                operationTag = "TEST_RBAC_FAIL",
                direction = "USERS_TO_ADMIN",
                maxAttempts = 4,
                initialDelayMillis = 100L
            ) { attempt ->
                attempts = attempt
                throw FirebaseFirestoreException("forbidden", FirebaseFirestoreException.Code.PERMISSION_DENIED)
            }
        } catch (err: Throwable) {
            thrown = err
        }

        assertTrue(thrown is FirebaseFirestoreException)
        assertEquals(1, attempts)
    }
}
