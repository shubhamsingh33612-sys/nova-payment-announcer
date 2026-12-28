package com.nova.paymentannouncer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nova.paymentannouncer.data.AnnouncerSettings
import com.nova.paymentannouncer.data.SupportedUpiApps
import com.nova.paymentannouncer.tts.HindiTtsManager
import com.nova.paymentannouncer.tts.TtsUiState
import com.nova.paymentannouncer.ui.theme.NovaColors
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AnnouncerSettings,
    ttsState: TtsUiState,
    onUpdateSettings: ((AnnouncerSettings) -> AnnouncerSettings) -> Unit,
    onTestSound: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(NovaColors.White),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "Settings", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Hindi voice, volume, speech speed, and UPI app allowlist",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Audio & Speech Controls
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NovaColors.CanvasSubtle,
                border = BorderStroke(1.dp, NovaColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Voice Controls", style = MaterialTheme.typography.titleMedium)

                    SettingSwitchRow(
                        title = "Prefer Hindi female voice",
                        subtitle = "Auto-selects an offline female hi-IN voice when available on your TTS engine.",
                        checked = settings.preferFemaleVoice,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(preferFemaleVoice = enabled, selectedVoiceId = null) }
                        }
                    )

                    HorizontalDivider(color = NovaColors.Border)

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Announcement volume", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${(settings.volume * 100).roundToInt()}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = NovaColors.ElectricBlue
                            )
                        }
                        Slider(
                            value = settings.volume,
                            onValueChange = { vol -> onUpdateSettings { it.copy(volume = vol) } },
                            valueRange = HindiTtsManager.MIN_VOLUME..HindiTtsManager.MAX_VOLUME,
                            colors = SliderDefaults.colors(
                                thumbColor = NovaColors.ElectricBlue,
                                activeTrackColor = NovaColors.ElectricBlue,
                                inactiveTrackColor = NovaColors.BlueBorder
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Speech rate", style = MaterialTheme.typography.titleSmall)
                            Text(
                                String.format("%.2fx", settings.speechRate),
                                style = MaterialTheme.typography.titleSmall,
                                color = NovaColors.ElectricBlue
                            )
                        }
                        Slider(
                            value = settings.speechRate,
                            onValueChange = { rate -> onUpdateSettings { it.copy(speechRate = rate) } },
                            valueRange = HindiTtsManager.MIN_SPEECH_RATE..HindiTtsManager.MAX_SPEECH_RATE,
                            colors = SliderDefaults.colors(
                                thumbColor = NovaColors.ElectricBlue,
                                activeTrackColor = NovaColors.ElectricBlue,
                                inactiveTrackColor = NovaColors.BlueBorder
                            )
                        )
                    }

                    Button(
                        onClick = onTestSound,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaColors.ElectricBlue,
                            contentColor = NovaColors.White
                        )
                    ) {
                        Text("Test Sound in Hindi")
                    }
                }
            }
        }

        // Installed Hindi Voices picker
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
                    Text(
                        text = "Installed Hindi Voices",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (ttsState.availableHindiVoices.isEmpty()) {
                        Text(
                            text = "No hi-IN voices detected yet. Open Android TTS settings to download Hindi voice data.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = onOpenTtsSettings,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NovaColors.White,
                                contentColor = NovaColors.ElectricBlue
                            ),
                            border = BorderStroke(1.dp, NovaColors.BlueBorder)
                        ) {
                            Text("Download Hindi Voice")
                        }
                    } else {
                        ttsState.availableHindiVoices.forEach { voice ->
                            val isSelected = settings.selectedVoiceId == voice.id ||
                                (settings.selectedVoiceId == null &&
                                    ttsState.selectedVoiceName == voice.displayLabel)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateSettings { it.copy(selectedVoiceId = voice.id) }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateSettings { it.copy(selectedVoiceId = voice.id) }
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = NovaColors.ElectricBlue
                                    )
                                )
                                Column {
                                    Text(
                                        text = voice.displayLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NovaColors.Ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Announcement content & background mode
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NovaColors.CanvasSubtle,
                border = BorderStroke(1.dp, NovaColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Announcement & Background", style = MaterialTheme.typography.titleMedium)

                    SettingSwitchRow(
                        title = "Foreground service mode",
                        subtitle = "Shows a quiet notification to keep speech ready when UI is closed.",
                        checked = settings.foregroundServiceEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(foregroundServiceEnabled = enabled) }
                        }
                    )
                    HorizontalDivider(color = NovaColors.Border)

                    SettingSwitchRow(
                        title = "Speak app name",
                        subtitle = "Include PhonePe, Google Pay, or Paytm before the amount.",
                        checked = settings.includeAppName,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(includeAppName = enabled) }
                        }
                    )
                    HorizontalDivider(color = NovaColors.Border)

                    SettingSwitchRow(
                        title = "Speak sender name",
                        subtitle = "Off by default for shop privacy around nearby customers.",
                        checked = settings.includeSenderName,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(includeSenderName = enabled) }
                        }
                    )
                    HorizontalDivider(color = NovaColors.Border)

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Duplicate suppression window", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${settings.duplicateWindowSeconds}s",
                                style = MaterialTheme.typography.titleSmall,
                                color = NovaColors.ElectricBlue
                            )
                        }
                        Slider(
                            value = settings.duplicateWindowSeconds.toFloat(),
                            onValueChange = { secs ->
                                onUpdateSettings { it.copy(duplicateWindowSeconds = secs.roundToInt()) }
                            },
                            valueRange = 15f..120f,
                            colors = SliderDefaults.colors(
                                thumbColor = NovaColors.ElectricBlue,
                                activeTrackColor = NovaColors.ElectricBlue,
                                inactiveTrackColor = NovaColors.BlueBorder
                            )
                        )
                    }
                }
            }
        }

        // Supported UPI Apps Allowlist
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
                    Text(text = "Supported UPI Apps", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Only selected apps are inspected for incoming payment phrases.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    SupportedUpiApps.all.forEachIndexed { idx, appInfo ->
                        val enabled = appInfo.packageName in settings.enabledAppPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(appInfo.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(appInfo.packageName, style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { checked ->
                                    onUpdateSettings { current ->
                                        val next = current.enabledAppPackages.toMutableSet()
                                        if (checked) next.add(appInfo.packageName) else next.remove(appInfo.packageName)
                                        current.copy(enabledAppPackages = next)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NovaColors.White,
                                    checkedTrackColor = NovaColors.ElectricBlue
                                )
                            )
                        }
                        if (idx < SupportedUpiApps.all.lastIndex) {
                            HorizontalDivider(color = NovaColors.Border)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NovaColors.White,
                checkedTrackColor = NovaColors.ElectricBlue
            )
        )
    }
}
