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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novapayment.announcer.data.AnnouncementLanguage
import com.novapayment.announcer.data.PaymentApp
import com.novapayment.announcer.data.VoiceDescriptor
import com.novapayment.announcer.data.VoiceGender
import com.novapayment.announcer.domain.SpeechFormatter
import com.novapayment.announcer.domain.VoiceSelector
import com.novapayment.announcer.ui.theme.NovaBorder
import com.novapayment.announcer.ui.theme.NovaElectricBlue
import com.novapayment.announcer.ui.theme.NovaInk
import com.novapayment.announcer.ui.theme.NovaMuted
import com.novapayment.announcer.ui.theme.NovaSoftBlue
import com.novapayment.announcer.ui.theme.NovaWarning
import com.novapayment.announcer.ui.theme.NovaWhite

@Composable
fun VoiceStudioScreen(
    language: AnnouncementLanguage,
    gender: VoiceGender,
    rate: Float,
    pitch: Float,
    availableVoices: List<VoiceDescriptor>,
    selectedHindiVoiceName: String,
    lastResult: String?,
    onLanguageChange: (AnnouncementLanguage) -> Unit,
    onGenderChange: (VoiceGender) -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onSelectHindiVoice: (String) -> Unit,
    onTestVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit
) {
    val hindiPreview = SpeechFormatter.renderHindi(PaymentApp.PHONEPE, "Rahul Sharma", 1250.0)
    val match = VoiceSelector.selectStrict(
        available = availableVoices,
        languagePrefix = "hi",
        preferredVoiceName = selectedHindiVoiceName,
        preferredGender = gender
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Text(
            "Hindi & English TTS · Strict gender voice verification",
            fontSize = 12.sp,
            color = NovaMuted
        )
        Text("Voice Studio", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = NovaInk)

        Text("Announcement Language", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnnouncementLanguage.entries.forEach { option ->
                val selected = option == language
                if (selected) {
                    Button(
                        onClick = { onLanguageChange(option) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NovaElectricBlue)
                    ) { Text(option.label, fontSize = 11.sp, maxLines = 1) }
                } else {
                    OutlinedButton(
                        onClick = { onLanguageChange(option) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(option.label, fontSize = 11.sp, maxLines = 1, color = NovaInk) }
                }
            }
        }

        Text("Preferred Voice Gender", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VoiceGender.entries.forEach { option ->
                val selected = option == gender
                if (selected) {
                    Button(
                        onClick = { onGenderChange(option) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NovaElectricBlue)
                    ) { Text(option.label, fontSize = 12.sp) }
                } else {
                    OutlinedButton(
                        onClick = { onGenderChange(option) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(option.label, fontSize = 12.sp, color = NovaInk) }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = NovaSoftBlue),
            border = BorderStroke(1.dp, NovaBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (match.voice != null) "Verified voice ready" else "Compatible voice required",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (match.voice != null) NovaElectricBlue else NovaWarning
                )
                Text(match.reason, fontSize = 12.sp, color = NovaInk)
                if (match.voice == null) {
                    OutlinedButton(onClick = onOpenTtsSettings, shape = RoundedCornerShape(10.dp)) {
                        Text("Open Android TTS Settings", fontSize = 12.sp)
                    }
                }
            }
        }

        // Installed Hindi voices selector list
        val hindiVoices = availableVoices.filter { it.languageTag.lowercase().startsWith("hi") }
        if (hindiVoices.isNotEmpty()) {
            Text("Installed Hindi Voices (${hindiVoices.size})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
            hindiVoices.forEach { voice ->
                val detected = VoiceSelector.detectGender(voice)
                val active = voice.name == selectedHindiVoiceName
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (active) NovaSoftBlue else NovaWhite
                    ),
                    border = BorderStroke(1.dp, if (active) NovaElectricBlue else NovaBorder),
                    onClick = { onSelectHindiVoice(voice.name) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(voice.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
                        Text("${voice.languageTag} · ${detected.label}", fontSize = 11.sp, color = NovaMuted)
                    }
                }
            }
        }

        Column {
            Text("Speech Speed: ${"%.2f".format(rate)}x", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
            Slider(value = rate, onValueChange = onRateChange, valueRange = 0.6f..1.6f)
        }

        Column {
            Text("Pitch (tone only): ${"%.2f".format(pitch)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = NovaInk)
            Slider(value = pitch, onValueChange = onPitchChange, valueRange = 0.6f..1.5f)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = NovaSoftBlue),
            border = BorderStroke(1.dp, NovaBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Hindi displayText (UI)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NovaElectricBlue)
                Text(hindiPreview.displayText, fontSize = 13.sp, color = NovaInk)
                Spacer(Modifier.height(4.dp))
                Text("Hindi speechText (TTS)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NovaElectricBlue)
                Text(hindiPreview.speechText, fontSize = 13.sp, color = NovaInk)
            }
        }

        Button(
            onClick = onTestVoice,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NovaElectricBlue)
        ) {
            Text("Verify & Test Voice", fontWeight = FontWeight.SemiBold)
        }

        if (!lastResult.isNullOrBlank()) {
            Text(lastResult, fontSize = 12.sp, color = NovaInk)
        }

        Spacer(Modifier.height(20.dp))
    }
}
