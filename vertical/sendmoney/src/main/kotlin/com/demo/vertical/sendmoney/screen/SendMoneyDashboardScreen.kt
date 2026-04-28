package com.demo.vertical.sendmoney.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.QuickSendContact
import com.demo.lib.storage.TransferSummary
import com.demo.vertical.sendmoney.viewmodel.SendMoneyDashboardUiState
import java.math.BigDecimal

@Composable
fun SendMoneyDashboardScreen(
    uiState: SendMoneyDashboardUiState,
    onSendMoney: () -> Unit,
    onViewHistory: () -> Unit,
    onQuickSend: (QuickSendContact) -> Unit,
) {
    when (uiState) {
        is SendMoneyDashboardUiState.Loading -> {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Loading...", style = MaterialTheme.typography.bodyLarge)
            }
        }
        is SendMoneyDashboardUiState.Error -> {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Error: ${uiState.message}", color = MaterialTheme.colorScheme.error)
            }
        }
        is SendMoneyDashboardUiState.Ready -> {
            DashboardContent(
                balance = uiState.balance,
                recentTransfers = uiState.recentTransfers,
                quickSendContacts = uiState.quickSendContacts,
                onSendMoney = onSendMoney,
                onViewHistory = onViewHistory,
                onQuickSend = onQuickSend,
            )
        }
    }
}

@Composable
private fun DashboardContent(
    balance: BigDecimal,
    recentTransfers: List<TransferSummary>,
    quickSendContacts: List<QuickSendContact>,
    onSendMoney: () -> Unit,
    onViewHistory: () -> Unit,
    onQuickSend: (QuickSendContact) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 24.dp),
    ) {
        // Balance hero
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Your Balance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$$balance", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onSendMoney, modifier = Modifier.fillMaxWidth()) {
                    Text("Send Money")
                }
            }
        }

        // Quick Send
        item {
            Spacer(Modifier.height(24.dp))
            Text(
                "Quick Send",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(quickSendContacts) { contact ->
                    QuickSendChip(contact = contact, onClick = { onQuickSend(contact) })
                }
            }
        }

        // Recent Transfers
        item {
            Spacer(Modifier.height(24.dp))
            Text(
                "Recent Transfers",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            if (recentTransfers.isEmpty()) {
                Text(
                    "No recent transfers",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }

        items(recentTransfers, key = { it.idempotencyKey }) { transfer ->
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(transfer.recipientName) },
                supportingContent = { Text("$${transfer.amount}") },
                trailingContent = { StatusChip(transfer.state) },
            )
        }

        item {
            if (recentTransfers.isNotEmpty()) {
                HorizontalDivider()
                TextButton(
                    onClick = onViewHistory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) { Text("View History") }
            }
        }
    }
}

@Composable
private fun QuickSendChip(contact: QuickSendContact, onClick: () -> Unit) {
    Card(modifier = Modifier.clickable(onClick = onClick)) {
        Column(
            Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        contact.name.first().toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(contact.name, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun StatusChip(state: OperationState) {
    val (text, color) = when (state) {
        OperationState.PENDING -> "Pending" to MaterialTheme.colorScheme.tertiary
        OperationState.SYNCING -> "Syncing" to MaterialTheme.colorScheme.secondary
        OperationState.CONFIRMED -> "Confirmed" to MaterialTheme.colorScheme.primary
        OperationState.FAILED -> "Failed" to MaterialTheme.colorScheme.error
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = color.copy(alpha = 0.12f),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}
