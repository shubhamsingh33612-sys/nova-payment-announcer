package com.novapayment.announcer.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local-only SharedPreferences storage. Never sends notification content to a server
 * and never stores banking credentials, OTPs, UPI PINs, or plaintext passwords.
 */
class NovaPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isAnnouncerEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var language: AnnouncementLanguage
        get() = runCatching {
            AnnouncementLanguage.valueOf(prefs.getString(KEY_LANG, AnnouncementLanguage.HINDI.name)!!)
        }.getOrDefault(AnnouncementLanguage.HINDI)
        set(value) = prefs.edit().putString(KEY_LANG, value.name).apply()

    var voiceGender: VoiceGender
        get() = runCatching {
            VoiceGender.valueOf(prefs.getString(KEY_GENDER, VoiceGender.AUTO.name)!!)
        }.getOrDefault(VoiceGender.AUTO)
        set(value) = prefs.edit().putString(KEY_GENDER, value.name).apply()

    var selectedHindiVoiceName: String
        get() = prefs.getString(KEY_HI_VOICE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_HI_VOICE, value).apply()

    var selectedEnglishVoiceName: String
        get() = prefs.getString(KEY_EN_VOICE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_EN_VOICE, value).apply()

    var speechRate: Float
        get() = prefs.getFloat(KEY_RATE, 0.98f).coerceIn(0.6f, 1.6f)
        set(value) = prefs.edit().putFloat(KEY_RATE, value.coerceIn(0.6f, 1.6f)).apply()

    var speechPitch: Float
        get() = prefs.getFloat(KEY_PITCH, 1.0f).coerceIn(0.6f, 1.5f)
        set(value) = prefs.edit().putFloat(KEY_PITCH, value.coerceIn(0.6f, 1.5f)).apply()

    var duplicateWindowSeconds: Int
        get() = prefs.getInt(KEY_DUP_WINDOW, 60).coerceIn(15, 300)
        set(value) = prefs.edit().putInt(KEY_DUP_WINDOW, value.coerceIn(15, 300)).apply()

    var displayName: String
        get() = prefs.getString(KEY_DISPLAY_NAME, "Guest User") ?: "Guest User"
        set(value) = prefs.edit().putString(KEY_DISPLAY_NAME, value.trim().ifEmpty { "Guest User" }).apply()

    var businessName: String
        get() = prefs.getString(KEY_BUSINESS_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_BUSINESS_NAME, value.trim()).apply()

    var listenerConnected: Boolean
        get() = prefs.getBoolean(KEY_LISTENER_CONNECTED, false)
        set(value) = prefs.edit().putBoolean(KEY_LISTENER_CONNECTED, value).apply()

    fun getHistory(): List<PaymentAlertRecord> {
        val raw = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
        val result = mutableListOf<PaymentAlertRecord>()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val app = runCatching { PaymentApp.valueOf(obj.getString("app")) }
                    .getOrDefault(PaymentApp.OTHER)
                val dir = runCatching { PaymentDirection.valueOf(obj.getString("direction")) }
                    .getOrDefault(PaymentDirection.IGNORED)
                result.add(
                    PaymentAlertRecord(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        timestampMs = obj.optLong("timestampMs", 0L),
                        amount = if (obj.isNull("amount")) null else obj.optDouble("amount"),
                        amountReliable = obj.optBoolean("amountReliable", false),
                        sender = obj.optString("sender", "Unknown sender"),
                        app = app,
                        direction = dir,
                        displayText = obj.optString("displayText", ""),
                        rawText = obj.optString("rawText", ""),
                        announced = obj.optBoolean("announced", false),
                        signature = obj.optString("signature", "")
                    )
                )
            }
        }
        return result.sortedByDescending { it.timestampMs }
    }

    fun appendHistory(record: PaymentAlertRecord, maxItems: Int = 250) {
        val updated = (listOf(record) + getHistory()).take(maxItems)
        val array = JSONArray()
        updated.forEach { r ->
            val obj = JSONObject()
                .put("id", r.id)
                .put("timestampMs", r.timestampMs)
                .put("amount", r.amount ?: JSONObject.NULL)
                .put("amountReliable", r.amountReliable)
                .put("sender", r.sender)
                .put("app", r.app.name)
                .put("direction", r.direction.name)
                .put("displayText", r.displayText)
                .put("rawText", r.rawText)
                .put("announced", r.announced)
                .put("signature", r.signature)
            array.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().putString(KEY_HISTORY, "[]").apply()
    }

    fun wipeAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "nova_payment_announcer_prefs"
        private const val KEY_ENABLED = "announcer_enabled"
        private const val KEY_LANG = "announcement_language"
        private const val KEY_GENDER = "voice_gender"
        private const val KEY_HI_VOICE = "selected_hi_voice"
        private const val KEY_EN_VOICE = "selected_en_voice"
        private const val KEY_RATE = "speech_rate"
        private const val KEY_PITCH = "speech_pitch"
        private const val KEY_DUP_WINDOW = "dup_window_seconds"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_BUSINESS_NAME = "business_name"
        private const val KEY_LISTENER_CONNECTED = "listener_connected"
        private const val KEY_HISTORY = "notification_history_json"
    }
}
