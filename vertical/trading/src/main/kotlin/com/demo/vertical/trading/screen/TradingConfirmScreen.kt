package com.demo.vertical.trading.screen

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

@Composable
fun TradingConfirmScreen(
    opKey: String,
    symbol: String,
    side: String,
    quantity: String,
    price: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val qty = quantity.toDoubleOrNull()
    val px = price.toDoubleOrNull()
    val total = if (qty != null && px != null) qty * px else null

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Confirm Trade", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Review your order before placing it",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                DetailRow("Action", sideLabel(side))
                Spacer(Modifier.height(8.dp))
                DetailRow("Symbol", symbol.ifBlank { "—" })
                Spacer(Modifier.height(8.dp))
                DetailRow("Quantity", formatQuantity(quantity))
                Spacer(Modifier.height(8.dp))
                DetailRow("Price", formatPrice(price))
                Spacer(Modifier.height(8.dp))
                DetailRow("Estimated total", total?.let { "$${"%.2f".format(it)}" } ?: "—")
                Spacer(Modifier.height(8.dp))
                DetailRow("Reference", opKey.take(8) + "…")
            }
        }
        Spacer(Modifier.height(32.dp))
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) {
            Text(confirmLabel(side, symbol))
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

private fun sideLabel(side: String): String = when (side.uppercase()) {
    "BUY" -> "Buy"
    "SELL" -> "Sell"
    else -> side.ifBlank { "—" }
}

private fun formatQuantity(quantity: String): String =
    quantity.toDoubleOrNull()?.let {
        if (it % 1.0 == 0.0) "${it.toLong()} shares" else "$it shares"
    } ?: quantity.ifBlank { "—" }

private fun formatPrice(price: String): String =
    price.toDoubleOrNull()?.let { "$${"%.2f".format(it)}" } ?: price.ifBlank { "—" }

private fun confirmLabel(side: String, symbol: String): String = when {
    side.isBlank() || symbol.isBlank() -> "Confirm"
    else -> "${sideLabel(side)} $symbol"
}
