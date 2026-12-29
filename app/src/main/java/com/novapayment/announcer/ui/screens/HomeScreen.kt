package com.novapayment.announcer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novapayment.announcer.data.PaymentAlertRecord
import com.novapayment.announcer.data.PaymentDirection
import com.novapayment.announcer.data.SetupSnapshot
import com.novapayment.announcer.domain.HindiAmountFormatter
import com.novapayment.announcer.ui.theme.NovaBorder
import com.novapayment.announcer.ui.theme.NovaElectricBlue
import com.novapayment.announcer.ui.theme.NovaInk
import com.novapayment.announcer.ui.theme.NovaMuted
import com.novapayment.announcer.ui.theme.NovaSoftBlue
import com.novapayment.announcer.ui.theme.NovaSurface
import com.novapayment.announcer.ui.theme.NovaWarning
import com.novapayment.announcer.ui.theme.NovaWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    businessOrUserName: String,
    announcerEnabled: Boolean,
    setup: SetupSnapshot,
    records: List<PaymentAlertRecord>,
    lastFeedback: String?,
    onToggleService: () -> Unit,
    onTestAnnouncement: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsSettings: () -> Unit
) {
    val startOfDay = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val todayIncoming = records.filter {
        it.timestampMs >= startOfDay && it.direction == PaymentDirection.INCOMING
    }
    val todayReportedTotal = todayIncoming
        .filter { it.amountReliable && it.amount != null }
        .sumOf { it.amount ?: 0.0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$businessOrUserName · Notification alerts only, not verified bank balance",
                    fontSize = 12.sp,
                    color = NovaMuted
                )
                Text(
                    text = "Payment Overview",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaInk
                )
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Today's Alerts",
                    value = todayIncoming.size.toString(),
                    accent = false
                )
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Reported Today",
                    value = HindiAmountFormatter.formatInrDisplay(todayReportedTotal),
                    accent = true
                )
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTestAnnouncement,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NovaElectricBlue)
                ) {
                    Text("Test Voice", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onToggleService,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NovaBorder)
                ) {
                    Text(
                        if (announcerEnabled) "Pause Service" else "Resume Service",
                        color = NovaInk,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (!lastFeedback.isNullOrBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = NovaSoftBlue),
                    border = BorderStroke(1.dp, NovaBorder)
                ) {
                    Text(
                        text = lastFeedback,
                        modifier = Modifier.padding(12.dp),
                        fontSize = 13.sp,
                        color = NovaInk
                    )
                }
            }
        }

        // One-Time Setup Status Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NovaWhite),
                border = BorderStroke(1.dp, NovaBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "One-Time Setup Status",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = NovaInk
                    )
                    StatusRow("Notification Access", if (setup.notificationAccessEnabled) "Enabled" else "Disabled", setup.notificationAccessEnabled)
                    StatusRow("TTS Engine", if (setup.ttsEngineReady) "Ready" else "Not Ready", setup.ttsEngineReady)
                    StatusRow("Selected Voice", "${setup.selectedVoiceGender.label} (${setup.selectedVoiceDetail})", setup.selectedVoiceMatched)
                    StatusRow("Background Listener", if (setup.backgroundListenerConnected) "Connected" else "Disconnected", setup.backgroundListenerConnected)
                    HorizontalDivider(color = NovaBorder)
                    StatusRow("Setup", if (setup.setupComplete) "Complete" else "Incomplete", setup.setupComplete)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenNotificationAccess,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Access", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = onOpenBatterySettings,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Battery", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = onOpenTtsSettings,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("TTS", fontSize = 12.sp) }
                    }
                }
            }
        }

        item {
            Text(
                text = "Recent Payment Alerts",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = NovaInk
            )
        }

        if (records.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NovaSurface),
                    border = BorderStroke(1.dp, NovaBorder)
                ) {
                    Text(
                        text = "No payment alerts recorded yet. Grant Notification Access once and incoming alerts will appear here automatically even when the app is closed.",
                        modifier = Modifier.padding(16.dp),
                        fontSize = 13.sp,
                        color = NovaMuted
                    )
                }
            }
        } else {
            items(records.take(10), key = { it.id }) { rec ->
                AlertRow(rec)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier,
    label: String,
    value: String,
    accent: Boolean
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NovaSurface),
        border = BorderStroke(1.dp, NovaBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, fontSize = 12.sp, color = NovaMuted)
            Spacer(Modifier.height(6.dp))
            Text(
                value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (accent) NovaElectricBlue else NovaInk
            )
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = NovaMuted)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (ok) NovaElectricBlue else NovaWarning
        )
    }
}

@Composable
fun AlertRow(record: PaymentAlertRecord) {
    val timeFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = NovaWhite),
        border = BorderStroke(1.dp, NovaBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(record.sender, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
                Text(
                    "${record.app.displayName} · ${record.direction.name.lowercase()} · ${timeFormat.format(Date(record.timestampMs))}",
                    fontSize = 11.sp,
                    color = NovaMuted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    HindiAmountFormatter.formatInrDisplay(if (record.amountReliable) record.amount else null),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (record.direction == PaymentDirection.INCOMING) NovaElectricBlue else NovaMuted
                )
                Text(
                    if (record.announced) "Announced" else "Silent",
                    fontSize = 11.sp,
                    color = NovaMuted
                )
            }
        }
    }
}
