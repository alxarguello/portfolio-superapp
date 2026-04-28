package com.demo.vertical.payment.screen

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.demo.lib.storage.PaymentStatus
import com.demo.lib.storage.UpcomingPayment
import com.demo.vertical.payment.viewmodel.UpcomingPaymentsUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UpcomingPaymentsScreen(
    uiState: UpcomingPaymentsUiState,
    onPayNow: (UpcomingPayment) -> Unit,
    onMakePayment: () -> Unit,
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onMakePayment) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) { innerPadding ->
        when (uiState) {
            is UpcomingPaymentsUiState.Loading -> {
                Column(Modifier.fillMaxSize().padding(innerPadding), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Loading...", style = MaterialTheme.typography.bodyLarge)
                }
            }
            is UpcomingPaymentsUiState.Empty -> {
                Column(Modifier.fillMaxSize().padding(innerPadding), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No upcoming payments", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("All caught up!", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            is UpcomingPaymentsUiState.Error -> {
                Column(Modifier.fillMaxSize().padding(innerPadding), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Error: ${uiState.message}", color = MaterialTheme.colorScheme.error)
                }
            }
            is UpcomingPaymentsUiState.Ready -> {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 16.dp,
                        bottom = innerPadding.calculateBottomPadding() + 80.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text("Upcoming Payments", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    items(uiState.payments, key = { it.id }) { payment ->
                        PaymentCard(payment = payment, onPayNow = { onPayNow(payment) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentCard(payment: UpcomingPayment, onPayNow: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(payment.merchantName, style = MaterialTheme.typography.titleMedium)
                StatusBadge(payment.status)
            }
            Spacer(Modifier.height(4.dp))
            Text("$${payment.amount}", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text("Due: ${formatDate(payment.dueDate)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onPayNow, modifier = Modifier.fillMaxWidth()) {
                Text("Pay Now")
            }
        }
    }
}

@Composable
private fun StatusBadge(status: PaymentStatus) {
    val (text, color) = when (status) {
        PaymentStatus.DUE_SOON -> "Due Soon" to MaterialTheme.colorScheme.tertiary
        PaymentStatus.OVERDUE -> "Overdue" to MaterialTheme.colorScheme.error
        PaymentStatus.SCHEDULED -> "Scheduled" to MaterialTheme.colorScheme.secondary
        PaymentStatus.PAID -> "Paid" to MaterialTheme.colorScheme.primary
    }
    Surface(shape = MaterialTheme.shapes.small, color = color.copy(alpha = 0.12f)) {
        Text(text, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = color)
    }
}

private fun formatDate(epochMillis: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(epochMillis))
}
