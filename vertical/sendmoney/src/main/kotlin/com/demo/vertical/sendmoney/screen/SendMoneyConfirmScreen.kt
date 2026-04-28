package com.demo.vertical.sendmoney.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Native Compose confirmation screen — replaced by RN ConfirmationScreen in Phase 11.
 *
 * Shows the recipient, amount, and method so the user is reviewing real details
 * (not just an opaque operation key). The entry-point composable threads these
 * through the route args so this screen has no dependency on the form VM.
 */
@Composable
fun SendMoneyConfirmScreen(
    opKey: String,
    recipient: String,
    amount: String,
    method: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Confirm Transfer", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Review the details before sending",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                DetailRow("To", recipient.ifBlank { "—" })
                Spacer(Modifier.height(8.dp))
                DetailRow("Amount", formatAmount(amount))
                Spacer(Modifier.height(8.dp))
                DetailRow("Via", methodLabel(method))
                Spacer(Modifier.height(8.dp))
                DetailRow("Reference", opKey.take(8) + "…")
            }
        }
        Spacer(Modifier.height(32.dp))
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) {
            Text("Send ${formatAmount(amount)}")
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Cancel")
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun methodLabel(method: String): String = when (method.uppercase()) {
    "EMAIL" -> "Email"
    "SMS" -> "SMS"
    "QR" -> "QR Code"
    else -> method.ifBlank { "—" }
}

private fun formatAmount(amount: String): String =
    runCatching {
        val value = BigDecimal(amount).setScale(2, RoundingMode.HALF_UP)
        "$$value"
    }.getOrElse { if (amount.isBlank()) "—" else "$$amount" }
