package com.nova.paymentannouncer.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.nova.paymentannouncer.NovaApplication
import com.nova.paymentannouncer.data.ParseDecision
import com.nova.paymentannouncer.data.PaymentAlert
import com.nova.paymentannouncer.data.UpiNotificationParser
import com.nova.paymentannouncer.tts.HindiAmountFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Listens strictly to user-authorized notifications from supported UPI apps.
 * Filters out group summaries, ongoing notifications, outgoing debits, OTP/PIN alerts,
 * promos, ambiguous amounts, and duplicates before speaking in Hindi.
 */
class UpiNotificationListenerService : NotificationListenerService() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return

        val notification = sbn.notification ?: return
        // Skip grouped summary headers & persistent ongoing notifications
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val app = application as? NovaApplication ?: return
        val settings = app.prefs.currentSettings()
        if (!settings.announcementsEnabled) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val body = if (bigText.length > text.length) bigText else text

        val decision = UpiNotificationParser.parse(
            packageName = sbn.packageName,
            title = title,
            text = body,
            enabledPackages = settings.enabledAppPackages
        )

        if (decision !is ParseDecision.IncomingPayment) return

        val canAnnounce = app.duplicateGuard.shouldAnnounce(
            fingerprint = decision.fingerprint,
            notificationKey = sbn.key ?: "${sbn.packageName}:${sbn.id}",
            windowSeconds = settings.duplicateWindowSeconds
        )
        if (!canAnnounce) return

        val spokenText = HindiAmountFormatter.buildAnnouncementText(
            amount = decision.amount,
            appName = decision.app.displayName,
            senderName = decision.senderName,
            includeAppName = settings.includeAppName,
            includeSenderName = settings.includeSenderName
        )

        val alert = PaymentAlert(
            appPackage = decision.app.packageName,
            appName = decision.app.displayName,
            amount = decision.amount,
            senderName = decision.senderName,
            spokenText = spokenText,
            rawSummary = listOf(decision.rawTitle, decision.rawText)
                .filter { it.isNotBlank() }
                .joinToString(" — ")
                .take(160),
            fingerprint = decision.fingerprint,
            timestampMillis = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
            announced = true
        )

        app.historyStore.record(alert)

        // Hold a short partial wake lock strictly while speaking so locked screens do not clip audio
        acquireShortWakeLock()
        app.ttsManager.speak(
            text = spokenText,
            flushQueue = false,
            onDone = { releaseWakeLock() }
        )
    }

    override fun onDestroy() {
        releaseWakeLock()
        _isConnected.value = false
        super.onDestroy()
    }

    private fun acquireShortWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "NovaPaymentAnnouncer::TtsWakeLock"
                ).apply {
                    setReferenceCounted(false)
                }
            }
            wakeLock?.acquire(15_000L)
        } catch (_: Exception) {
            // Gracefully continue if OEM denies wake lock
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (_: Exception) {
            // Ignore double-release races
        }
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        /**
         * Checks whether the user granted Notification Listener access in Android Settings.
         */
        fun isPermissionGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, UpiNotificationListenerService::class.java)
            return flat.split(":").any { componentString ->
                ComponentName.unflattenFromString(componentString) == target
            }
        }
    }
}
