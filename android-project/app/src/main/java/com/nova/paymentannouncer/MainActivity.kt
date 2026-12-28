package com.nova.paymentannouncer

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nova.paymentannouncer.service.AnnouncerForegroundService
import com.nova.paymentannouncer.service.DeviceSetupHelper
import com.nova.paymentannouncer.ui.screens.DashboardScreen
import com.nova.paymentannouncer.ui.screens.HistoryScreen
import com.nova.paymentannouncer.ui.screens.SettingsScreen
import com.nova.paymentannouncer.ui.screens.SetupGuideScreen
import com.nova.paymentannouncer.ui.theme.NovaColors
import com.nova.paymentannouncer.ui.theme.NovaTheme

private enum class NovaTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Home", Icons.Outlined.Home),
    HISTORY("History", Icons.Outlined.History),
    SETUP("Setup", Icons.Outlined.Checklist),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as NovaApplication

        setContent {
            NovaTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                val settings by app.prefs.settings.collectAsState()
                val ttsState by app.ttsManager.state.collectAsState()
                val alerts by app.historyStore.alerts.collectAsState()

                var currentTab by remember { mutableStateOf(NovaTab.DASHBOARD) }
                var setupSnapshot by remember { mutableStateOf(DeviceSetupHelper.snapshot(context)) }

                val postNotificationLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    setupSnapshot = DeviceSetupHelper.snapshot(context)
                    syncForegroundService(context, app)
                }

                // Refresh live permission state whenever user returns from Android Settings
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            setupSnapshot = DeviceSetupHelper.snapshot(context)
                            syncForegroundService(context, app)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                // Keep TTS manager preferences and ForegroundService synchronized
                LaunchedEffect(settings) {
                    app.ttsManager.updatePreferences(
                        volume = settings.volume,
                        speechRate = settings.speechRate,
                        preferFemale = settings.preferFemaleVoice,
                        preferredVoiceId = settings.selectedVoiceId
                    )
                    syncForegroundService(context, app)
                }

                Scaffold(
                    containerColor = NovaColors.White,
                    bottomBar = {
                        NavigationBar(
                            containerColor = NovaColors.White,
                            tonalElevation = 0.dp
                        ) {
                            NovaTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NovaColors.ElectricBlue,
                                        selectedTextColor = NovaColors.ElectricBlue,
                                        indicatorColor = NovaColors.SurfaceTint,
                                        unselectedIconColor = NovaColors.InkMuted,
                                        unselectedTextColor = NovaColors.InkMuted
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    when (currentTab) {
                        NovaTab.DASHBOARD -> DashboardScreen(
                            settings = settings,
                            ttsState = ttsState,
                            setupSnapshot = setupSnapshot,
                            alerts = alerts,
                            onToggleEnabled = { enabled ->
                                app.prefs.update { it.copy(announcementsEnabled = enabled) }
                            },
                            onTestSound = { app.ttsManager.speakTestSound() },
                            onStopSpeech = { app.ttsManager.stop() },
                            onOpenSetup = { currentTab = NovaTab.SETUP },
                            onOpenHistory = { currentTab = NovaTab.HISTORY },
                            modifier = Modifier.padding(innerPadding)
                        )

                        NovaTab.HISTORY -> HistoryScreen(
                            alerts = alerts,
                            onClearHistory = { app.historyStore.clearAll() },
                            modifier = Modifier.padding(innerPadding)
                        )

                        NovaTab.SETUP -> SetupGuideScreen(
                            snapshot = setupSnapshot,
                            ttsState = ttsState,
                            onOpenNotificationAccess = {
                                DeviceSetupHelper.openNotificationListenerSettings(context)
                            },
                            onRequestPostNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onOpenBatterySettings = {
                                DeviceSetupHelper.openBatteryOptimizationSettings(context)
                            },
                            onOpenTtsSettings = {
                                DeviceSetupHelper.openTtsSettings(context)
                            },
                            onOpenAppInfo = {
                                DeviceSetupHelper.openAppDetails(context)
                            },
                            modifier = Modifier.padding(innerPadding)
                        )

                        NovaTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            ttsState = ttsState,
                            onUpdateSettings = { transform -> app.prefs.update(transform) },
                            onTestSound = { app.ttsManager.speakTestSound() },
                            onOpenTtsSettings = { DeviceSetupHelper.openTtsSettings(context) },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }

    private fun syncForegroundService(context: android.content.Context, app: NovaApplication) {
        val settings = app.prefs.currentSettings()
        if (settings.announcementsEnabled && settings.foregroundServiceEnabled) {
            AnnouncerForegroundService.start(context)
        } else {
            AnnouncerForegroundService.stop(context)
        }
    }
}
