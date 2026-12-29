package com.novapayment.announcer.ui.screens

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
import androidx.compose.material3.OutlinedButton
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
import com.novapayment.announcer.data.PaymentAlertRecord
import com.novapayment.announcer.ui.theme.NovaInk
import com.novapayment.announcer.ui.theme.NovaMuted

@Composable
fun HistoryScreen(
    records: List<PaymentAlertRecord>,
    onClearHistory: () -> Unit,
    onExportCsv: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(records, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) records
        else records.filter {
            it.sender.lowercase().contains(q) ||
                it.app.displayName.lowercase().contains(q) ||
                it.displayText.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Local notification log · Not proof of bank settlement",
                    fontSize = 12.sp,
                    color = NovaMuted
                )
                Text(
                    "Notification History",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaInk
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search sender, app, or text") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Export CSV") }
                OutlinedButton(
                    onClick = onClearHistory,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Clear History") }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    "No matching notification records stored on this device.",
                    modifier = Modifier.padding(vertical = 24.dp),
                    fontSize = 13.sp,
                    color = NovaMuted
                )
            }
        } else {
            items(filtered, key = { it.id }) { rec ->
                AlertRow(rec)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
