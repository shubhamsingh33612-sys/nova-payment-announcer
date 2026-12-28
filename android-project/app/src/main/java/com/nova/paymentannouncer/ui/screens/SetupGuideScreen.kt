package com.nova.paymentannouncer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nova.paymentannouncer.service.SetupHealthSnapshot
import com.nova.paymentannouncer.tts.TtsUiState
import com.nova.paymentannouncer.ui.theme.NovaColors

@Composable
fun SetupGuideScreen(
    snapshot: SetupHealthSnapshot,
    ttsState: TtsUiState,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(NovaColors.White),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Setup Guide",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Configure Android permissions so announcements work when the screen is locked.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            SetupStepCard(
                stepLabel = "Step 1 · Required",
                title = "Notification Access",
                description = "Allow NOVA to read notifications from supported UPI apps. Messages stay strictly on this phone.",
                isReady = snapshot.notificationAccessGranted,
                actionLabel = if (snapshot.notificationAccessGranted) "Review Access" else "Grant Access",
                onAction = onOpenNotificationAccess
            )
        }

        item {
            SetupStepCard(
                stepLabel = "Step 2 · Android 13+",
                title = "Foreground Service Notification",
                description = "Allows the quiet background status bar indicator required by Android to keep TTS alive.",
                isReady = snapshot.postNotificationsGranted,
                actionLabel = if (snapshot.postNotificationsGranted) "Allowed" else "Allow",
                onAction = onRequestPostNotifications
            )
        }

        item {
            SetupStepCard(
                stepLabel = "Step 3 · Reliability",
                title = "Unrestricted Battery Mode",
                description = "Prevents Android Doze mode from pausing voice announcements after the screen turns off.",
                isReady = snapshot.batteryUnrestricted,
                actionLabel = if (snapshot.batteryUnrestricted) "Manage" else "Set Unrestricted",
                onAction = onOpenBatterySettings
            )
        }

        item {
            SetupStepCard(
                stepLabel = "Step 4 · Voice Engine",
                title = "Hindi (India) Text-to-Speech Pack",
                description = if (ttsState.hindiAvailable) {
                    "Active voice: ${ttsState.selectedVoiceName}"
                } else {
                    "Install Hindi (India) offline voice data in Speech Services by Google for instant female voice playback."
                },
                isReady = ttsState.hindiAvailable,
                actionLabel = "Open TTS Settings",
                onAction = onOpenTtsSettings
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NovaColors.CanvasSubtle,
                border = BorderStroke(1.dp, NovaColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = NovaColors.ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "OEM Background Tips & Force-Stop Limit",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "• On Xiaomi, Realme, Oppo, Vivo, and OnePlus: open App Info and enable Auto-start / Background activity.\n• On Samsung: exclude NOVA from Sleeping Apps.\n• Important: Android blocks Boot Receivers and listeners after a manual Force Stop until you reopen the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NovaColors.InkSecondary
                    )
                    OutlinedButton(
                        onClick = onOpenAppInfo,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NovaColors.BlueBorder)
                    ) {
                        Text("Open App Info", color = NovaColors.ElectricBlue)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun SetupStepCard(
    stepLabel: String,
    title: String,
    description: String,
    isReady: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (isReady) NovaColors.SafeGreenBg else NovaColors.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady) NovaColors.SafeGreen.copy(alpha = 0.3f) else NovaColors.Border
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stepLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isReady) NovaColors.SafeGreen else NovaColors.ElectricBlue
                )
                Icon(
                    imageVector = if (isReady) {
                        Icons.Outlined.CheckCircle
                    } else {
                        Icons.Outlined.RadioButtonUnchecked
                    },
                    contentDescription = if (isReady) "Completed" else "Pending",
                    tint = if (isReady) NovaColors.SafeGreen else NovaColors.LightBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = description, style = MaterialTheme.typography.bodySmall)
            if (isReady) {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NovaColors.SafeGreen.copy(alpha = 0.4f))
                ) {
                    Text(actionLabel, color = NovaColors.SafeGreen)
                }
            } else {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NovaColors.ElectricBlue,
                        contentColor = NovaColors.White
                    )
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
