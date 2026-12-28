package com.nova.paymentannouncer

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.nova.paymentannouncer.data.AnnouncerPrefs
import com.nova.paymentannouncer.data.DuplicateGuard
import com.nova.paymentannouncer.data.PaymentHistoryStore
import com.nova.paymentannouncer.tts.HindiTtsManager

/**
 * Application-scoped dependency container so the UI, NotificationListenerService,
 * ForegroundService, and BootCompletedReceiver share one initialized TTS manager,
 * preferences store, duplicate guard, and local SQLite history database.
 */
class NovaApplication : Application() {

    lateinit var prefs: AnnouncerPrefs
        private set

    lateinit var historyStore: PaymentHistoryStore
        private set

    lateinit var duplicateGuard: DuplicateGuard
        private set

    lateinit var ttsManager: HindiTtsManager
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()

        prefs = AnnouncerPrefs(this)
        historyStore = PaymentHistoryStore(this)
        duplicateGuard = DuplicateGuard()
        ttsManager = HindiTtsManager(this).apply {
            val config = prefs.currentSettings()
            updatePreferences(
                volume = config.volume,
                speechRate = config.speechRate,
                preferFemale = config.preferFemaleVoice,
                preferredVoiceId = config.selectedVoiceId
            )
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val serviceChannel = NotificationChannel(
                CHANNEL_ANNOUNCER_SERVICE,
                getString(R.string.channel_service_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_service_description)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_PAYMENT_ALERTS,
                getString(R.string.channel_alerts_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.channel_alerts_description)
                setShowBadge(true)
            }

            manager.createNotificationChannel(serviceChannel)
            manager.createNotificationChannel(alertsChannel)
        }
    }

    companion object {
        const val CHANNEL_ANNOUNCER_SERVICE = "nova_announcer_service"
        const val CHANNEL_PAYMENT_ALERTS = "nova_payment_alerts"
    }
}
