package com.novapayment.announcer.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novapayment.announcer.ui.theme.NovaElectricBlue
import com.novapayment.announcer.ui.theme.NovaInk
import com.novapayment.announcer.ui.theme.NovaMuted

@Composable
fun ProfileScreen(
    initialDisplayName: String,
    initialBusinessName: String,
    recordCount: Int,
    onSave: (String, String) -> Unit
) {
    var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var businessName by remember(initialBusinessName) { mutableStateOf(initialBusinessName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Text("Local Guest Profile · No registration required", fontSize = 12.sp, color = NovaMuted)
        Text("Profile", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = NovaInk)

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Display name") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = businessName,
            onValueChange = { businessName = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Shop or business label (optional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Button(
            onClick = { onSave(displayName, businessName) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NovaElectricBlue)
        ) {
            Text("Save Profile", fontWeight = FontWeight.SemiBold)
        }

        Text(
            "$recordCount local payment notification records stored on this device. No banking credentials or plaintext passwords are ever collected.",
            fontSize = 12.sp,
            color = NovaMuted
        )
    }
}
