package com.demo.vertical.trading.screen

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.demo.vertical.trading.data.TradingPosition
import com.demo.vertical.trading.viewmodel.TradingDashboardUiState

@Composable
fun TradingDashboardScreen(
    uiState: TradingDashboardUiState,
    onBuy: (symbol: String) -> Unit,
    onSell: (symbol: String) -> Unit,
) {
    when (uiState) {
        is TradingDashboardUiState.Loading -> {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Loading portfolio...", style = MaterialTheme.typography.bodyLarge)
            }
        }
        is TradingDashboardUiState.Error -> {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Error: ${uiState.message}", color = MaterialTheme.colorScheme.error)
            }
        }
        is TradingDashboardUiState.Ready -> {
            LazyColumn(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    PortfolioSummaryCard(totalValue = uiState.totalValue, totalGainLoss = uiState.totalGainLoss)
                }
                items(uiState.positions, key = { it.symbol }) { position ->
                    StockCard(position = position, onBuy = { onBuy(position.symbol) }, onSell = { onSell(position.symbol) })
                }
            }
        }
    }
}

@Composable
private fun PortfolioSummaryCard(totalValue: Double, totalGainLoss: Double) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Portfolio Value", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$${String.format("%.2f", totalValue)}", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(4.dp))
            val color = if (totalGainLoss >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            val prefix = if (totalGainLoss >= 0) "+" else ""
            Text("$prefix${String.format("%.2f", totalGainLoss)}", style = MaterialTheme.typography.titleMedium, color = color)
        }
    }
}

@Composable
private fun StockCard(position: TradingPosition, onBuy: () -> Unit, onSell: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(position.symbol, style = MaterialTheme.typography.titleLarge)
                    Text(position.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("$${String.format("%.2f", position.currentPrice)}", style = MaterialTheme.typography.titleLarge)
                    val color = if (position.gainLoss >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    val prefix = if (position.gainLossPercent >= 0) "+" else ""
                    Text("$prefix${String.format("%.1f", position.gainLossPercent)}%", style = MaterialTheme.typography.bodyMedium, color = color)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${position.quantity.toInt()} shares", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text("$${String.format("%.2f", position.marketValue)}", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onBuy, modifier = Modifier.weight(1f)) { Text("Buy") }
                OutlinedButton(onClick = onSell, modifier = Modifier.weight(1f)) { Text("Sell") }
            }
        }
    }
}
