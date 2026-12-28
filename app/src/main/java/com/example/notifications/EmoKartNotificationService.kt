package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AppNotification
import com.example.model.Order

object EmoKartNotificationService {

    private const val CHANNEL_ID = "emokart_orders_channel"
    private const val CHANNEL_NAME = "Aaharee Order Updates"
    const val URGENT_ORDER_RING_CHANNEL_ID = "emokart_urgent_order_ring_v1"
    private const val GROUP_KEY_ORDERS = "com.example.emokart.ORDERS"

    const val EXTRA_OPEN_NOTIFICATION_ID = "emokart_open_notification_id"
    const val EXTRA_OPEN_ORDER_ID = "emokart_open_order_id"
    const val EXTRA_COLLAPSE_KEY = "emokart_collapse_key"
    const val EXTRA_ORDER_STATUS = "emokart_order_status"
    const val EXTRA_EXPIRES_AT_MILLIS = "emokart_expires_at_millis"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            runCatching {
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        CHANNEL_NAME,
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Real-time notifications for order preparation, delivery tracking, and completion"
                    }
                    manager.createNotificationChannel(channel)
                }
                if (manager.getNotificationChannel(URGENT_ORDER_RING_CHANNEL_ID) == null) {
                    val ringAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val urgentChannel = NotificationChannel(
                        URGENT_ORDER_RING_CHANNEL_ID,
                        context.getString(R.string.urgent_order_channel_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(R.string.urgent_order_channel_desc)
                        setSound(OrderAlertRinger.soundUri(context), ringAttrs)
                        enableVibration(true)
                        vibrationPattern = OrderAlertRinger.URGENT_VIBRATION_PATTERN
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    }
                    manager.createNotificationChannel(urgentChannel)
                }
            }
        }
    }

    /**
     * Posts a deterministic OS notification using [alert.osNotificationTag] and [alert.osNotificationId]
     * so newer status updates for the same order replace stale alerts instead of stacking.
     * Urgent Vendor (NEW_ORDER) and Partner (ORDER_OFFER) alerts use the dedicated loud ring channel.
     */
    fun showLiveOrderAlert(
        context: Context,
        alert: NotificationPopupGuard.LiveNotificationAlert
    ) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val isUrgentRing = NotificationPopupGuard.isUrgentAcceptanceAlert(alert.type, alert.targetRole)
        val channelId = if (isUrgentRing) URGENT_ORDER_RING_CHANNEL_ID else CHANNEL_ID

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOTIFICATION_ID, alert.notificationId)
            putExtra(EXTRA_OPEN_ORDER_ID, alert.orderId)
            putExtra(EXTRA_COLLAPSE_KEY, alert.collapseKey)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            alert.osNotificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val extras = Bundle().apply {
            putString(EXTRA_OPEN_NOTIFICATION_ID, alert.notificationId)
            putString(EXTRA_OPEN_ORDER_ID, alert.orderId)
            putString(EXTRA_COLLAPSE_KEY, alert.collapseKey)
            putString(EXTRA_ORDER_STATUS, alert.orderStatus)
            putLong(EXTRA_EXPIRES_AT_MILLIS, alert.expiresAtMillis)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_aaharee_icon_mono)
            .setColor(0xFF991B1B.toInt())
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isUrgentRing) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setGroup(GROUP_KEY_ORDERS)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setTimeoutAfter(alert.timeoutAfterMillis)
            .addExtras(extras)

        if (isUrgentRing) {
            builder.setSound(OrderAlertRinger.soundUri(context))
            builder.setVibrate(OrderAlertRinger.URGENT_VIBRATION_PATTERN)
        }

        val notification = builder.build()
        if (isUrgentRing) {
            notification.flags = notification.flags or Notification.FLAG_INSISTENT
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(
                alert.osNotificationTag,
                alert.osNotificationId,
                notification
            )
        }
    }

    /**
     * Cancels a specific OS tray notification when the user reads or dismisses it in-app.
     */
    fun cancelNotificationFor(
        context: Context,
        notificationId: String,
        orderId: String = "",
        collapseKey: String = ""
    ) {
        if (orderId.isNotBlank()) {
            OrderAlertRinger.stopIfKeyMatches(orderId)
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val resolvedKey = collapseKey.ifBlank { "notif_$notificationId" }
        val tag = NotificationPopupGuard.osNotificationTagFor(orderId, resolvedKey)
        val osId = NotificationPopupGuard.osNotificationIdFor(orderId, resolvedKey)
        runCatching { manager.cancel(tag, osId) }
        if (notificationId.isNotBlank()) {
            runCatching { manager.cancel(notificationId.hashCode()) }
        }
    }

    /**
     * Reconciles active OS notification tray banners on app open against current active orders
     * and the user's notification inbox, clearing any stale, expired, already-read, or terminal-order banners.
     */
    fun reconcileTrayOnAppOpen(
        context: Context,
        activeOrders: List<Order>,
        inboxNotifications: List<AppNotification>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val activeTray = runCatching { manager.activeNotifications }.getOrNull() ?: return
        if (activeTray.isEmpty()) return

        val orderById = activeOrders.associateBy { it.id }
        val notifById = inboxNotifications.associateBy { it.id }

        activeTray.forEach { sbn ->
            val extras = sbn.notification?.extras ?: return@forEach
            val docId = extras.getString(EXTRA_OPEN_NOTIFICATION_ID).orEmpty()
            val orderId = extras.getString(EXTRA_OPEN_ORDER_ID).orEmpty()
            val trayOrderStatus = extras.getString(EXTRA_ORDER_STATUS).orEmpty().uppercase()
            val expiresAt = extras.getLong(EXTRA_EXPIRES_AT_MILLIS, 0L)

            val doc = if (docId.isNotBlank()) notifById[docId] else null
            val order = if (orderId.isNotBlank()) orderById[orderId] else null

            val isExpired = expiresAt > 0L && nowMillis > expiresAt
            val isReadOrDismissed = doc != null && (doc.read || doc.dismissed)
            val isTerminalOrder = order != null && order.status.uppercase() in NotificationPopupGuard.TERMINAL_ORDER_STATUSES
            val isStaleStatus = order != null &&
                trayOrderStatus.isNotBlank() &&
                !order.status.equals(trayOrderStatus, ignoreCase = true)

            if (isExpired || isReadOrDismissed || isTerminalOrder || isStaleStatus) {
                runCatching { manager.cancel(sbn.tag, sbn.id) }
                NotificationPopupGuard.logDecision(
                    shown = false,
                    notificationId = docId.ifBlank { sbn.id.toString() },
                    collapseKey = extras.getString(EXTRA_COLLAPSE_KEY).orEmpty(),
                    reason = when {
                        isReadOrDismissed -> "tray_reconciled_read"
                        isTerminalOrder -> "tray_reconciled_terminal_order"
                        isStaleStatus -> "tray_reconciled_stale_status"
                        else -> "tray_reconciled_expired"
                    }
                )
            }
        }
    }

    /**
     * Clears all Aaharee OS tray alerts and stops any active order ring on logout or account switch.
     */
    fun clearAllForSessionReset(context: Context) {
        OrderAlertRinger.stopRinging()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { manager.cancelAll() }
    }
}
