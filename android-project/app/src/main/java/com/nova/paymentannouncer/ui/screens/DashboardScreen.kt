package com.nova.paymentannouncer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.paymentannouncer.data.AnnouncerSettings
import com.nova.paymentannouncer.data.PaymentAlert
import com.nova.paymentannouncer.service.SetupHealthSnapshot
import com.nova.paymentannouncer.tts.HindiAmountFormatter
import com.nova.paymentannouncer.tts.TtsUiState
import com.nova.paymentannouncer.ui.theme.NovaColors
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    settings: AnnouncerSettings,
    ttsState: TtsUiState,
    setupSnapshot: SetupHealthSnapshot,
    alerts: List<PaymentAlert>,
    onToggleEnabled: (Boolean) -> Unit,
    onTestSound: () -> Unit,
    onStopSpeech: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayStats = remember(alerts) {
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val todays = alerts.filter { it.timestampMillis >= startOfDay }
        val total = todays.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.amount) }
        Pair(todays.size, total)
    }

    val needsSetup = !setupSnapshot.notificationAccessGranted || !setupSnapshot.batteryUnrestricted

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(NovaColors.White),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "NOVA Payment Announcer",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NovaColors.Ink
                )
                Text(
                    text = "Hindi UPI voice alerts · Free & on-device",
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaColors.InkMuted
                )
            }
        }

        // Primary Aura Fusion Status Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = NovaColors.ElectricBlue
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    NovaColors.ElectricBlue,
                                    NovaColors.LightBlue
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (settings.announcementsEnabled) {
                                        "Announcements Active"
                                    } else {
                                        "Announcements Paused"
                                    },
                                    color = NovaColors.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (!setupSnapshot.notificationAccessGranted) {
                                        "Grant notification access to begin listening"
                                    } else if (settings.announcementsEnabled) {
                                        "Hindi TTS ready for supported incoming UPI alerts"
                                    } else {
                                        "Voice playback is turned off"
                                    },
                                    color = NovaColors.White.copy(alpha = 0.9f),
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = settings.announcementsEnabled,
                                onCheckedChange = onToggleEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NovaColors.ElectricBlue,
                                    checkedTrackColor = NovaColors.White,
                                    uncheckedThumbColor = NovaColors.White,
                                    uncheckedTrackColor = NovaColors.White.copy(alpha = 0.35f)
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = if (ttsState.isSpeaking) onStopSpeech else onTestSound,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NovaColors.White,
                                    contentColor = NovaColors.ElectricBlue
                                ),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = if (ttsState.isSpeaking) {
                                        Icons.Outlined.StopCircle
                                    } else {
                                        Icons.Outlined.VolumeUp
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (ttsState.isSpeaking) "Stop Audio" else "Test Sound",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Text(
                            text = "Voice: ${ttsState.selectedVoiceName}",
                            color = NovaColors.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // TTS Error banner if Hindi voice pack missing
        if (ttsState.lastError != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = NovaColors.WarnAmberBg,
                    border = BorderStroke(1.dp, NovaColors.WarnAmber.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = ttsState.lastError,
                        color = NovaColors.WarnAmber,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Today's local alert summary (2 balanced columns)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    label = "Today's alerts",
                    value = todayStats.first.toString(),
                    caption = "Notification alerts only",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Total alerted",
                    value = HindiAmountFormatter.formatDisplayAmount(todayStats.second),
                    caption = "Verify in UPI app",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Setup prompt when Notification Access or Battery Optimization needs action
        if (needsSetup) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = NovaColors.SurfaceTint,
                    border = BorderStroke(1.dp, NovaColors.BlueBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(NovaColors.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = NovaColors.ElectricBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Complete background setup",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (!setupSnapshot.notificationAccessGranted) {
                                    "Notification access is required to read UPI alerts."
                                } else {
                                    "Disable battery restriction for locked-screen reliability."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenSetup,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NovaColors.ElectricBlue),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Setup", color = NovaColors.ElectricBlue, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Safety Disclaimer Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = NovaColors.CanvasSubtle,
                border = BorderStroke(1.dp, NovaColors.Border)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = NovaColors.ElectricBlue,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = "Notifications are alerts, not bank verification. Always confirm credited balance in your official UPI or bank app. NOVA never asks for UPI PIN, OTP, or passwords.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NovaColors.InkSecondary
                    )
                }
            }
        }

        // Recent Alerts section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Payment Alerts",
                    style = MaterialTheme.typography.titleMedium
                )
                if (alerts.isNotEmpty()) {
                    TextButton(onClick = onOpenHistory) {
                        Text("View all", color = NovaColors.ElectricBlue)
                    }
                }
            }
        }

        if (alerts.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = NovaColors.CanvasSubtle,
                    border = BorderStroke(1.dp, NovaColors.Border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = NovaColors.LightBlue,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "No alerts announced yet",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tap Test Sound to preview Hindi speech. Incoming alerts from supported UPI apps will appear here locally.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaColors.InkMuted
                        )
                    }
                }
            }
        } else {
            items(alerts.take(5), key = { it.id }) { alert ->
                AlertHistoryRow(alert = alert)
                HorizontalDivider(color = NovaColors.Border)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = NovaColors.CanvasSubtle,
        border = BorderStroke(1.dp, NovaColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = NovaColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = caption, fontSize = 11.sp, color = NovaColors.InkMuted)
        }
    }
}

@Composable
fun AlertHistoryRow(alert: PaymentAlert) {
    val formattedTime = remember(alert.timestampMillis) {
        SimpleDateFormat("dd MMM · hh:mm a", Locale("en", "IN")).format(Date(alert.timestampMillis))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NovaColors.SurfaceTint),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = alert.appName.take(2).uppercase(Locale.ROOT),
                    color = NovaColors.ElectricBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = buildString {
                        append(alert.appName)
                        if (!alert.senderName.isNullOrBlank()) {
                            append(" · ")
                            append(alert.senderName)
                        }
                    },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$formattedTime · Alert only",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "+${HindiAmountFormatter.formatDisplayAmount(alert.amount)}",
            color = NovaColors.ElectricBlue,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}
