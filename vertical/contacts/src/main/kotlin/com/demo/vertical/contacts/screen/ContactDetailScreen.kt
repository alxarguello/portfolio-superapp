package com.demo.vertical.contacts.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.demo.lib.storage.ContactItem
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.TransactionSummary
import com.demo.vertical.contacts.viewmodel.ContactDetailUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ContactDetailScreen(
    uiState: ContactDetailUiState,
    onSendMoney: (ContactItem) -> Unit,
    onRequestPayment: (ContactItem) -> Unit,
    onViewAllTransactions: (String) -> Unit,
    onBack: () -> Unit,
) {
    when (uiState) {
        is ContactDetailUiState.Loading -> {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Loading...", style = MaterialTheme.typography.bodyLarge)
            }
        }
        is ContactDetailUiState.Error -> {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Error: ${uiState.message}", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onBack) { Text("Go back") }
            }
        }
        is ContactDetailUiState.Ready -> {
            ContactDetailContent(
                contact = uiState.contact,
                recentTransactions = uiState.recentTransactions,
                onSendMoney = { onSendMoney(uiState.contact) },
                onRequestPayment = { onRequestPayment(uiState.contact) },
                onViewAllTransactions = { onViewAllTransactions(uiState.contact.id) },
            )
        }
    }
}

@Composable
private fun ContactDetailContent(
    contact: ContactItem,
    recentTransactions: List<TransactionSummary>,
    onSendMoney: () -> Unit,
    onRequestPayment: () -> Unit,
    onViewAllTransactions: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Profile header
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(80.dp),
                ) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            contact.name.take(2).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(contact.name, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(contact.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(contact.phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Action buttons
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onSendMoney,
                    modifier = Modifier.weight(1f),
                ) { Text("Send Money") }
                OutlinedButton(
                    onClick = onRequestPayment,
                    modifier = Modifier.weight(1f),
                ) { Text("Request Payment") }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Recent transactions section
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Recent Transactions", style = MaterialTheme.typography.titleLarge)
                if (recentTransactions.isNotEmpty()) {
                    TextButton(onClick = onViewAllTransactions) { Text("View All") }
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item {
                Text(
                    "No transactions yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        } else {
            items(recentTransactions, key = { it.id }) { transaction ->
                HorizontalDivider()
                TransactionListItem(transaction)
            }
        }
    }
}

@Composable
internal fun TransactionListItem(transaction: TransactionSummary) {
    val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    val typeLabel = when (transaction.type) {
        TransactionSummary.TransactionType.SENT -> "Sent"
        TransactionSummary.TransactionType.RECEIVED -> "Received"
    }
    val amountPrefix = when (transaction.type) {
        TransactionSummary.TransactionType.SENT -> "-"
        TransactionSummary.TransactionType.RECEIVED -> "+"
    }
    val amountColor = when (transaction.type) {
        TransactionSummary.TransactionType.SENT -> MaterialTheme.colorScheme.error
        TransactionSummary.TransactionType.RECEIVED -> MaterialTheme.colorScheme.primary
    }

    ListItem(
        headlineContent = { Text(typeLabel) },
        supportingContent = { Text(dateFormat.format(Date(transaction.createdAt))) },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${amountPrefix}$${transaction.amount}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = amountColor,
                )
                TransactionStatusChip(transaction.state)
            }
        },
    )
}

@Composable
internal fun TransactionStatusChip(state: OperationState) {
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
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}
