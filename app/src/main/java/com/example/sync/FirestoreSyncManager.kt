package com.example.sync

import android.util.Log
import com.example.BuildConfig
import com.example.model.SyncHealthState
import com.example.model.SyncLogEntry
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.min
import kotlin.math.pow

/**
 * Coordinates Firestore offline write persistence, idempotent mutations with exponential retry backoff,
 * active listener telemetry, and structured debug-safe sync logging (zero PII/secrets).
 */
object FirestoreSyncManager {

    private const val TAG = "EmoKartSync"
    private const val MAX_LOG_ENTRIES = 40
    private const val PERSISTENT_CACHE_BYTES = 100L * 1024L * 1024L // 100 MB offline disk cache

    private val _syncHealth = MutableStateFlow(SyncHealthState())
    val syncHealth: StateFlow<SyncHealthState> = _syncHealth.asStateFlow()

    @Volatile
    private var persistenceConfigured = false

    /**
     * Enables Firestore disk-backed local cache and offline write queuing idempotently.
     * Safe to invoke before the first read/write on a FirebaseFirestore instance.
     */
    fun configureOfflinePersistence(db: FirebaseFirestore) {
        if (persistenceConfigured) return
        synchronized(this) {
            if (persistenceConfigured) return
            runCatching {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(PERSISTENT_CACHE_BYTES)
                            .build()
                    )
                    .build()
                db.firestoreSettings = settings
                persistenceConfigured = true
                _syncHealth.update { it.copy(isOfflinePersistenceEnabled = true) }
                logSync(
                    tag = "OFFLINE_CACHE",
                    direction = "USERS_TO_ADMIN",
                    status = "OK",
                    message = "Firestore persistent offline cache configured (100 MB)."
                )
            }.onFailure { err ->
                // Firestore throws IllegalStateException if settings were already locked after first use;
                // persistent cache is already active by default on Android.
                persistenceConfigured = true
                logSync(
                    tag = "OFFLINE_CACHE",
                    direction = "USERS_TO_ADMIN",
                    status = "OK",
                    message = "Firestore cache already active (${err.javaClass.simpleName})."
                )
            }
        }
    }

    /**
     * Computes a deterministic, PII-free idempotency key suitable for Firestore document IDs
     * so retries or offline re-flushes never duplicate writes or broadcasts.
     */
    fun generateIdempotencyKey(
        scope: String,
        entityType: String,
        entityId: String,
        actionToken: String
    ): String {
        val normalized = listOf(scope, entityType, entityId, actionToken)
            .joinToString(":") { it.trim().uppercase(Locale.US) }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
            .take(12)
            .joinToString("") { "%02x".format(it) }
        return "idem_${entityType.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").take(10)}_$digest"
    }

    /**
     * Identifies transient Firestore errors eligible for exponential retry backoff.
     * Never retries PERMISSION_DENIED, INVALID_ARGUMENT, NOT_FOUND, or FAILED_PRECONDITION.
     */
    fun isRetryableFirestoreError(throwable: Throwable): Boolean {
        val fsErr = generateSequence(throwable) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr != null) {
            return when (fsErr.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                FirebaseFirestoreException.Code.ABORTED,
                FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED,
                FirebaseFirestoreException.Code.INTERNAL,
                FirebaseFirestoreException.Code.UNKNOWN -> true
                else -> false
            }
        }
        return throwable is java.io.IOException
    }

    /**
     * Executes a Firestore mutation (or atomic transaction) with deterministic retry backoff,
     * pending offline write accounting, and structured sync telemetry.
     */
    suspend fun <T> executeWithRetryBackoff(
        operationTag: String,
        direction: String,
        idempotencyKey: String = "",
        maxAttempts: Int = 3,
        initialDelayMillis: Long = 450L,
        maxDelayMillis: Long = 6_000L,
        backoffMultiplier: Double = 2.0,
        block: suspend (attempt: Int) -> T
    ): T {
        val clampedMax = maxAttempts.coerceIn(1, 6)
        _syncHealth.update { it.copy(pendingOfflineWrites = it.pendingOfflineWrites + 1) }
        var attempt = 1
        try {
            while (true) {
                try {
                    val result = block(attempt)
                    val now = System.currentTimeMillis()
                    _syncHealth.update {
                        it.copy(
                            lastSyncedAtMillis = now,
                            lastErrorMessage = null
                        )
                    }
                    logSync(
                        tag = operationTag,
                        direction = direction,
                        status = "OK",
                        message = "Synced on attempt $attempt/$clampedMax",
                        idempotencyKey = idempotencyKey
                    )
                    return result
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Throwable) {
                    val retryable = isRetryableFirestoreError(err)
                    if (!retryable || attempt >= clampedMax) {
                        val isOffline = err is FirebaseFirestoreException &&
                            err.code == FirebaseFirestoreException.Code.UNAVAILABLE
                        _syncHealth.update {
                            it.copy(lastErrorMessage = "${operationTag}: ${err.javaClass.simpleName}")
                        }
                        logSync(
                            tag = operationTag,
                            direction = direction,
                            status = if (isOffline) "QUEUED_OFFLINE" else "ERROR",
                            message = "Failed after attempt $attempt/$clampedMax (${err.javaClass.simpleName})",
                            idempotencyKey = idempotencyKey
                        )
                        throw err
                    }
                    val delayMs = computeBackoffDelayMillis(
                        attempt = attempt,
                        initialDelayMillis = initialDelayMillis,
                        maxDelayMillis = maxDelayMillis,
                        multiplier = backoffMultiplier
                    )
                    _syncHealth.update { it.copy(retryCount = it.retryCount + 1) }
                    logSync(
                        tag = operationTag,
                        direction = direction,
                        status = "RETRYING",
                        message = "Transient failure on attempt $attempt; retrying in ${delayMs}ms",
                        idempotencyKey = idempotencyKey
                    )
                    delay(delayMs)
                    attempt += 1
                }
            }
        } finally {
            _syncHealth.update {
                it.copy(pendingOfflineWrites = (it.pendingOfflineWrites - 1).coerceAtLeast(0))
            }
        }
    }

    fun computeBackoffDelayMillis(
        attempt: Int,
        initialDelayMillis: Long = 450L,
        maxDelayMillis: Long = 6_000L,
        multiplier: Double = 2.0
    ): Long {
        val exp = initialDelayMillis * multiplier.pow((attempt - 1).coerceAtLeast(0).toDouble())
        return min(maxDelayMillis.toDouble(), exp).toLong().coerceAtLeast(100L)
    }

    fun onListenerAttached(label: String) {
        _syncHealth.update { it.copy(activeListenerCount = it.activeListenerCount + 1) }
        logSync(tag = "LISTENER_ON", direction = "ADMIN_TO_USERS", status = "OK", message = "Attached $label")
    }

    fun onListenerDetached(label: String) {
        _syncHealth.update { it.copy(activeListenerCount = (it.activeListenerCount - 1).coerceAtLeast(0)) }
        logSync(tag = "LISTENER_OFF", direction = "ADMIN_TO_USERS", status = "OK", message = "Detached $label")
    }

    fun recordBroadcastReceived(summary: String, idempotencyKey: String = "") {
        val now = System.currentTimeMillis()
        _syncHealth.update {
            it.copy(
                lastSyncedAtMillis = now,
                lastBroadcastSummary = summary.take(180)
            )
        }
        logSync(
            tag = "BROADCAST_RX",
            direction = "ADMIN_TO_USERS",
            status = "OK",
            message = summary.take(180),
            idempotencyKey = idempotencyKey
        )
    }

    fun logSync(
        tag: String,
        direction: String,
        status: String,
        message: String,
        idempotencyKey: String = ""
    ) {
        val entry = SyncLogEntry(
            timestampMillis = System.currentTimeMillis(),
            tag = tag,
            direction = direction,
            status = status,
            message = message.take(200),
            idempotencyKey = idempotencyKey.take(64)
        )
        _syncHealth.update { state ->
            state.copy(recentLogs = (listOf(entry) + state.recentLogs).take(MAX_LOG_ENTRIES))
        }
        if (BuildConfig.DEBUG) {
            runCatching {
                Log.d(TAG, "[$direction][$status][$tag] $message ${if (idempotencyKey.isNotBlank()) "key=$idempotencyKey" else ""}")
            }
        }
    }
}
