package com.novapayment.announcer.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.novapayment.announcer.data.AnnouncementLanguage
import com.novapayment.announcer.data.NovaPreferences
import com.novapayment.announcer.data.PaymentApp
import com.novapayment.announcer.data.SetupSnapshot
import com.novapayment.announcer.data.SetupStatusHelper
import com.novapayment.announcer.data.VoiceGender
import com.novapayment.announcer.domain.SpeechFormatter
import com.novapayment.announcer.domain.VoiceSelector
import com.novapayment.announcer.tts.NovaTtsEngine
import com.novapayment.announcer.ui.screens.HistoryScreen
import com.novapayment.announcer.ui.screens.HomeScreen
import com.novapayment.announcer.ui.screens.ProfileScreen
import com.novapayment.announcer.ui.screens.SettingsScreen
import com.novapayment.announcer.ui.screens.VoiceStudioScreen
import com.novapayment.announcer.ui.theme.NovaAuraTheme
import com.novapayment.announcer.ui.theme.NovaWhite

class MainActivity : ComponentActivity() {

    private lateinit var prefs: NovaPreferences
    private lateinit var ttsEngine: NovaTtsEngine

    private var refreshTick by mutableIntStateOf(0)
    private var lastFeedback by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = NovaPreferences(this)
        ttsEngine = NovaTtsEngine(this, prefs)

        setContent {
            NovaAuraTheme {
                // Re-read state whenever refreshTick updates (onResume / preference change)
                val currentTick = refreshTick
                if (currentTick >= 0) {
                    NovaAppShell()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SetupStatusHelper.requestListenerRebindIfPermitted(this)
        refreshTick++
    }

    override fun onDestroy() {
        ttsEngine.shutdown()
        super.onDestroy()
    }

    @Composable
    private fun NovaAppShell() {
        var selectedTab by mutableIntStateOf(0)
        val voices = ttsEngine.listVoiceDescriptors()
        val hiMatch = VoiceSelector.selectStrict(
            available = voices,
            languagePrefix = "hi",
            preferredVoiceName = prefs.selectedHindiVoiceName,
            preferredGender = prefs.voiceGender
        )
        val setup = SetupSnapshot(
            notificationAccessEnabled = SetupStatusHelper.isNotificationAccessEnabled(this),
            ttsEngineReady = ttsEngine.isReady && voices.isNotEmpty(),
            selectedVoiceGender = prefs.voiceGender,
            selectedVoiceMatched = hiMatch.voice != null,
            selectedVoiceDetail = hiMatch.voice?.name ?: "Unavailable",
            backgroundListenerConnected = prefs.listenerConnected &&
                SetupStatusHelper.isNotificationAccessEnabled(this),
            batteryUnrestricted = SetupStatusHelper.isIgnoringBatteryOptimizations(this)
        )
        val history = prefs.getHistory()

        Scaffold(
            containerColor = NovaWhite,
            bottomBar = {
                NavigationBar(containerColor = NovaWhite) {
                    val items = listOf(
                        Triple("Home", Icons.Default.Home, 0),
                        Triple("History", Icons.Default.History, 1),
                        Triple("Voice", Icons.Default.Mic, 2),
                        Triple("Settings", Icons.Default.Settings, 3),
                        Triple("Profile", Icons.Default.Person, 4)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                                refreshTick++
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            val mod = Modifier.padding(padding)
            androidx.compose.foundation.layout.Box(modifier = mod) {
                when (selectedTab) {
                    0 -> HomeScreen(
                        businessOrUserName = prefs.businessName.ifEmpty { prefs.displayName },
                        announcerEnabled = prefs.isAnnouncerEnabled,
                        setup = setup,
                        records = history,
                        lastFeedback = lastFeedback,
                        onToggleService = {
                            prefs.isAnnouncerEnabled = !prefs.isAnnouncerEnabled
                            refreshTick++
                        },
                        onTestAnnouncement = { runTestVoice() },
                        onOpenNotificationAccess = { SetupStatusHelper.openNotificationAccessSettings(this@MainActivity) },
                        onOpenBatterySettings = { SetupStatusHelper.openBatteryOptimizationSettings(this@MainActivity) },
                        onOpenTtsSettings = { SetupStatusHelper.openTtsSettings(this@MainActivity) }
                    )
                    1 -> HistoryScreen(
                        records = history,
                        onClearHistory = {
                            prefs.clearHistory()
                            refreshTick++
                        },
                        onExportCsv = { shareCsv(history) }
                    )
                    2 -> VoiceStudioScreen(
                        language = prefs.language,
                        gender = prefs.voiceGender,
                        rate = prefs.speechRate,
                        pitch = prefs.speechPitch,
                        availableVoices = voices,
                        selectedHindiVoiceName = prefs.selectedHindiVoiceName,
                        lastResult = lastFeedback,
                        onLanguageChange = {
                            prefs.language = it
                            refreshTick++
                        },
                        onGenderChange = { next ->
                            prefs.voiceGender = next
                            if (next != VoiceGender.AUTO && prefs.selectedHindiVoiceName.isNotBlank()) {
                                val current = voices.firstOrNull { it.name == prefs.selectedHindiVoiceName }
                                val g = current?.let { VoiceSelector.detectGender(it) }
                                if (g != null && g != VoiceGender.AUTO && g != next) {
                                    prefs.selectedHindiVoiceName = ""
                                }
                            }
                            lastFeedback = null
                            refreshTick++
                        },
                        onRateChange = {
                            prefs.speechRate = it
                            refreshTick++
                        },
                        onPitchChange = {
                            prefs.speechPitch = it
                            refreshTick++
                        },
                        onSelectHindiVoice = {
                            prefs.selectedHindiVoiceName = it
                            refreshTick++
                        },
                        onTestVoice = { runTestVoice() },
                        onOpenTtsSettings = { SetupStatusHelper.openTtsSettings(this@MainActivity) }
                    )
                    3 -> SettingsScreen(
                        announcerEnabled = prefs.isAnnouncerEnabled,
                        duplicateWindowSeconds = prefs.duplicateWindowSeconds,
                        onToggleAnnouncer = {
                            prefs.isAnnouncerEnabled = it
                            refreshTick++
                        },
                        onDuplicateWindowChange = {
                            prefs.duplicateWindowSeconds = it
                            refreshTick++
                        },
                        onOpenNotificationAccess = { SetupStatusHelper.openNotificationAccessSettings(this@MainActivity) },
                        onOpenBatterySettings = { SetupStatusHelper.openBatteryOptimizationSettings(this@MainActivity) },
                        onOpenTtsSettings = { SetupStatusHelper.openTtsSettings(this@MainActivity) },
                        onOpenAppDetails = { SetupStatusHelper.openAppDetailsSettings(this@MainActivity) },
                        onWipeAllData = {
                            prefs.wipeAll()
                            lastFeedback = "All local data deleted."
                            refreshTick++
                        }
                    )
                    4 -> ProfileScreen(
                        initialDisplayName = prefs.displayName,
                        initialBusinessName = prefs.businessName,
                        recordCount = history.size,
                        onSave = { name, biz ->
                            prefs.displayName = name
                            prefs.businessName = biz
                            lastFeedback = "Profile saved locally."
                            refreshTick++
                        }
                    )
                }
            }
        }
    }

    private fun runTestVoice() {
        val hi = SpeechFormatter.renderHindi(PaymentApp.PHONEPE, "Rahul Sharma", 1250.0)
        val en = SpeechFormatter.renderEnglish(PaymentApp.PHONEPE, "Rahul Sharma", 1250.0)
        val langPrefix = if (prefs.language == AnnouncementLanguage.ENGLISH) "en" else "hi"
        val speech = if (langPrefix == "en") en.speechText else hi.speechText
        val preferredVoice = if (langPrefix == "en") prefs.selectedEnglishVoiceName else prefs.selectedHindiVoiceName

        ttsEngine.speakStrict(
            speechText = speech,
            languagePrefix = langPrefix,
            preferredVoiceName = preferredVoice,
            preferredGender = prefs.voiceGender,
            queueFlush = true
        ) { outcome ->
            lastFeedback = outcome.message
            refreshTick++
        }
    }

    private fun shareCsv(records: List<com.novapayment.announcer.data.PaymentAlertRecord>) {
        val header = "timestamp,app,direction,amount,sender,announced,display_text"
        val rows = records.joinToString("\n") { r ->
            val safe = { s: String ->
                val neutralized = if (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@")) "'$s" else s
                "\"${neutralized.replace("\"", "\"\"")}\""
            }
            "${r.timestampMs},${r.app.displayName},${r.direction.name},${r.amount ?: ""},${safe(r.sender)},${r.announced},${safe(r.displayText)}"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_TEXT, "$header\n$rows")
        }
        startActivity(Intent.createChooser(intent, "Export Payment History CSV"))
    }
}
