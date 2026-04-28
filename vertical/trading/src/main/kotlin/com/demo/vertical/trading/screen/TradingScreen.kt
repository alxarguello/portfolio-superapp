@file:OptIn(ExperimentalMaterial3Api::class)

package com.demo.vertical.trading.screen

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.demo.vertical.trading.data.StockTick

@Composable
fun TradingScreen(
    symbol: String,
    settledPrice: StockTick?,
    liveTick: StockTick?,
    isLoading: Boolean,
    initialSide: String,
    onExecute: (side: String, quantity: Double) -> Unit,
    onCancel: () -> Unit,
) {
    // Use settled price for the trade; show live tick as informational
    val tradePrice = settledPrice ?: liveTick
    var quantity by rememberSaveable { mutableStateOf("") }
    val sides = listOf("BUY", "SELL")
    var selectedSideIndex by rememberSaveable { mutableIntStateOf(if (initialSide == "SELL") 1 else 0) }

    val executeEnabled by remember {
        derivedStateOf {
            !isLoading && quantity.isNotBlank() && (quantity.toDoubleOrNull() ?: 0.0) > 0
        }
    }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
    ) {
        Text("Trade $symbol", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))

        // Trade price card (settled at entry time)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Trade Price", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (tradePrice != null) {
                    Text("$${String.format("%.2f", tradePrice.price)}", style = MaterialTheme.typography.headlineLarge)
                } else {
                    Text("Loading...", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (liveTick != null && settledPrice != null && liveTick.price != settledPrice.price) {
                    val diff = liveTick.price - settledPrice.price
                    val color = if (diff >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    Text(
                        "Live: $${String.format("%.2f", liveTick.price)} (${if (diff >= 0) "+" else ""}${String.format("%.2f", diff)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = color,
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Buy/Sell toggle
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            sides.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedSideIndex == index,
                    onClick = { selectedSideIndex = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = sides.size),
                ) { Text(label) }
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = quantity,
            onValueChange = { quantity = it },
            label = { Text("Quantity (shares)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (tradePrice != null && quantity.toDoubleOrNull() != null) {
            Spacer(Modifier.height(8.dp))
            val total = tradePrice.price * (quantity.toDoubleOrNull() ?: 0.0)
            Text(
                "Estimated total: $${String.format("%.2f", total)}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { onExecute(sides[selectedSideIndex], quantity.toDouble()) },
            enabled = executeEnabled,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (isLoading) "Processing..." else "${sides[selectedSideIndex]} $symbol") }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
    }
}
