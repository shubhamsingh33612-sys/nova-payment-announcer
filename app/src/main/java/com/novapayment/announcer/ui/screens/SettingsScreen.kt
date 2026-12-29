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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novapayment.announcer.ui.theme.NovaBorder
import com.novapayment.announcer.ui.theme.NovaInk
import com.novapayment.announcer.ui.theme.NovaMuted
import com.novapayment.announcer.ui.theme.NovaSurface

@Composable
fun SettingsScreen(
    announcerEnabled: Boolean,
    duplicateWindowSeconds: Int,
    onToggleAnnouncer: (Boolean) -> Unit,
    onDuplicateWindowChange: (Int) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onWipeAllData: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Text("Permissions, privacy & reliability", fontSize = 12.sp, color = NovaMuted)
        Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = NovaInk)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = NovaSurface),
            border = BorderStroke(1.dp, NovaBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automatic Announcements", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
                        Text("Speak incoming UPI alerts automatically.", fontSize = 12.sp, color = NovaMuted)
                    }
                    Switch(checked = announcerEnabled, onCheckedChange = onToggleAnnouncer)
                }

                Column {
                    Text("Duplicate Suppression: ${duplicateWindowSeconds}s", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
                    Slider(
                        value = duplicateWindowSeconds.toFloat(),
                        onValueChange = { onDuplicateWindowChange(it.toInt()) },
                        valueRange = 15f..300f
                    )
                }
            }
        }

        Text("Android System Settings", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NovaInk)
        OutlinedButton(onClick = onOpenNotificationAccess, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text("Grant Notification Access")
        }
        OutlinedButton(onClick = onOpenBatterySettings, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text("Battery Optimization (Set Unrestricted)")
        }
        OutlinedButton(onClick = onOpenTtsSettings, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text("Android TTS Voice Settings")
        }
        OutlinedButton(onClick = onOpenAppDetails, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text("App Details & Force-Stop Info")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = NovaSurface),
            border = BorderStroke(1.dp, NovaBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Privacy & Reliability Notes", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NovaInk)
                Text("• Notifications are processed strictly on-device and never uploaded.", fontSize = 12.sp, color = NovaMuted)
                Text("• Never collects UPI PIN, OTP, bank passwords, SMS, contacts, or location.", fontSize = 12.sp, color = NovaMuted)
                Text("• A manual Force Stop pauses NotificationListenerService until you reopen the app once.", fontSize = 12.sp, color = NovaMuted)
                Text("• Parsed notifications are alerts only, not verified bank settlements.", fontSize = 12.sp, color = NovaMuted)
            }
        }

        OutlinedButton(
            onClick = onWipeAllData,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) { Text("Delete All Local Data") }

        Spacer(Modifier.height(20.dp))
    }
}
