package com.nova.paymentannouncer.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local SharedPreferences store backing reactive [AnnouncerSettings].
 * Stores only audio/app preferences — never banking credentials, PINs, or OTPs.
 */
class AnnouncerPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AnnouncerSettings> = _settings.asStateFlow()

    fun currentSettings(): AnnouncerSettings = _settings.value

    fun update(transform: (AnnouncerSettings) -> AnnouncerSettings) {
        val updated = transform(_settings.value)
        saveSettings(updated)
        _settings.value = updated
    }

    private fun loadSettings(): AnnouncerSettings {
        val savedPackages = prefs.getStringSet(KEY_ENABLED_APPS, null)
        return AnnouncerSettings(
            announcementsEnabled = prefs.getBoolean(KEY_ENABLED, true),
            foregroundServiceEnabled = prefs.getBoolean(KEY_FOREGROUND_SERVICE, true),
            preferFemaleVoice = prefs.getBoolean(KEY_PREFER_FEMALE, true),
            selectedVoiceId = prefs.getString(KEY_VOICE_ID, null),
            volume = prefs.getFloat(KEY_VOLUME, 0.9f).coerceIn(0.2f, 1.0f),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 0.95f).coerceIn(0.6f, 1.5f),
            includeAppName = prefs.getBoolean(KEY_INCLUDE_APP, true),
            includeSenderName = prefs.getBoolean(KEY_INCLUDE_SENDER, false),
            duplicateWindowSeconds = prefs.getInt(KEY_DUP_WINDOW, 45).coerceIn(10, 180),
            enabledAppPackages = savedPackages ?: SupportedUpiApps.defaultEnabledPackages
        )
    }

    private fun saveSettings(s: AnnouncerSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, s.announcementsEnabled)
            .putBoolean(KEY_FOREGROUND_SERVICE, s.foregroundServiceEnabled)
            .putBoolean(KEY_PREFER_FEMALE, s.preferFemaleVoice)
            .putString(KEY_VOICE_ID, s.selectedVoiceId)
            .putFloat(KEY_VOLUME, s.volume)
            .putFloat(KEY_SPEECH_RATE, s.speechRate)
            .putBoolean(KEY_INCLUDE_APP, s.includeAppName)
            .putBoolean(KEY_INCLUDE_SENDER, s.includeSenderName)
            .putInt(KEY_DUP_WINDOW, s.duplicateWindowSeconds)
            .putStringSet(KEY_ENABLED_APPS, s.enabledAppPackages)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "nova_announcer_prefs"
        private const val KEY_ENABLED = "announcements_enabled"
        private const val KEY_FOREGROUND_SERVICE = "foreground_service_enabled"
        private const val KEY_PREFER_FEMALE = "prefer_female_voice"
        private const val KEY_VOICE_ID = "selected_voice_id"
        private const val KEY_VOLUME = "announcement_volume"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_INCLUDE_APP = "include_app_name"
        private const val KEY_INCLUDE_SENDER = "include_sender_name"
        private const val KEY_DUP_WINDOW = "duplicate_window_seconds"
        private const val KEY_ENABLED_APPS = "enabled_app_packages"
    }
}
