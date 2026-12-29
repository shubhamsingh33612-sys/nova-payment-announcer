package com.novapayment.announcer.service

import android.app.Notification
import android.content.ComponentName
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.novapayment.announcer.data.AnnouncementLanguage
import com.novapayment.announcer.data.NovaPreferences
import com.novapayment.announcer.data.PaymentAlertRecord
import com.novapayment.announcer.data.PaymentDirection
import com.novapayment.announcer.domain.DuplicateDetector
import com.novapayment.announcer.domain.PaymentParser
import com.novapayment.announcer.domain.SpeechFormatter
import com.novapayment.announcer.tts.NovaTtsEngine
import java.util.UUID

/**
 * Real Android NotificationListenerService.
 * Once Notification Access is enabled in Android Settings, Android binds and manages
 * this service automatically even when the app UI is closed and the screen is locked.
 * Processes all notification content strictly on-device.
 */
class PaymentNotificationListener : NotificationListenerService() {

    private lateinit var prefs: NovaPreferences
    private lateinit var ttsEngine: NovaTtsEngine

    override fun onCreate() {
        super.onCreate()
        prefs = NovaPreferences(applicationContext)
        ttsEngine = NovaTtsEngine(applicationContext, prefs)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        prefs.listenerConnected = true
        ttsEngine.initializeEngine()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        prefs.listenerConnected = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                requestRebind(ComponentName(this, PaymentNotificationListener::class.java))
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (!prefs.isAnnouncerEnabled) return
        if (sbn.packageName == packageName) return

        val extracted = extractText(sbn.notification) ?: return
        if (!PaymentParser.isSupportedPackage(sbn.packageName) &&
            !extracted.contains("upi", ignoreCase = true)
        ) {
            return
        }

        val parsed = PaymentParser.parse(extracted, sbn.packageName)
        if (parsed.direction == PaymentDirection.IGNORED) return

        val now = System.currentTimeMillis()
        val history = prefs.getHistory()
        if (DuplicateDetector.isDuplicate(
                parsed.signature,
                now,
                history,
                prefs.duplicateWindowSeconds
            )
        ) {
            return
        }

        val hindiRendered = SpeechFormatter.renderHindi(parsed.app, parsed.sender, parsed.amount)
        val englishRendered = SpeechFormatter.renderEnglish(parsed.app, parsed.sender, parsed.amount)

        val primaryDisplay = if (prefs.language == AnnouncementLanguage.ENGLISH) {
            englishRendered.displayText
        } else {
            hindiRendered.displayText
        }

        var announced = false
        if (parsed.shouldAnnounce) {
            when (prefs.language) {
                AnnouncementLanguage.HINDI -> {
                    ttsEngine.speakStrict(
                        speechText = hindiRendered.speechText,
                        languagePrefix = "hi",
                        preferredVoiceName = prefs.selectedHindiVoiceName,
                        preferredGender = prefs.voiceGender
                    )
                    announced = true
                }
                AnnouncementLanguage.ENGLISH -> {
                    ttsEngine.speakStrict(
                        speechText = englishRendered.speechText,
                        languagePrefix = "en",
                        preferredVoiceName = prefs.selectedEnglishVoiceName,
                        preferredGender = prefs.voiceGender
                    )
                    announced = true
                }
                AnnouncementLanguage.BILINGUAL -> {
                    ttsEngine.speakStrict(
                        speechText = englishRendered.speechText,
                        languagePrefix = "en",
                        preferredVoiceName = prefs.selectedEnglishVoiceName,
                        preferredGender = prefs.voiceGender
                    )
                    ttsEngine.speakStrict(
                        speechText = hindiRendered.speechText,
                        languagePrefix = "hi",
                        preferredVoiceName = prefs.selectedHindiVoiceName,
                        preferredGender = prefs.voiceGender
                    )
                    announced = true
                }
            }
        }

        val record = PaymentAlertRecord(
            id = UUID.randomUUID().toString(),
            timestampMs = now,
            amount = parsed.amount,
            amountReliable = parsed.amountReliable,
            sender = parsed.sender,
            app = parsed.app,
            direction = parsed.direction,
            displayText = primaryDisplay,
            rawText = extracted,
            announced = announced,
            signature = parsed.signature
        )
        prefs.appendHistory(record)
    }

    override fun onDestroy() {
        prefs.listenerConnected = false
        ttsEngine.shutdown()
        super.onDestroy()
    }

    private fun extractText(notification: Notification?): String? {
        val extras = notification?.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val body = bigText.ifEmpty { text }
        val combined = listOf(title, body).filter { it.isNotEmpty() }.joinToString(" ").trim()
        return combined.ifEmpty { null }
    }
}
