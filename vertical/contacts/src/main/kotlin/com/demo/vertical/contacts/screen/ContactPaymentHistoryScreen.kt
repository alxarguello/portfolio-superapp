package com.demo.vertical.contacts.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.demo.lib.storage.TransactionSummary

@Composable
fun ContactPaymentHistoryScreen(
    transactions: LazyPagingItems<TransactionSummary>,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "Payment History",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(24.dp),
        )

        when (transactions.loadState.refresh) {
            is LoadState.Loading -> {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                }
            }
            is LoadState.Error -> {
                val error = (transactions.loadState.refresh as LoadState.Error).error
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Error: ${error.message}",
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { transactions.retry() }) {
                        Text("Retry")
                    }
                }
            }
            is LoadState.NotLoading -> {
                if (transactions.itemCount == 0) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "No transactions",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(
                            count = transactions.itemCount,
                            key = { index -> transactions[index]?.id ?: index },
                        ) { index ->
                            val transaction = transactions[index]
                            if (transaction != null) {
                                TransactionListItem(transaction)
                                HorizontalDivider()
                            }
                        }

                        // Append loading/error
                        when (transactions.loadState.append) {
                            is LoadState.Loading -> {
                                item {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                            is LoadState.Error -> {
                                item {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text("Error loading more", color = MaterialTheme.colorScheme.error)
                                        Spacer(Modifier.height(8.dp))
                                        Button(onClick = { transactions.retry() }) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                            is LoadState.NotLoading -> {}
                        }
                    }
                }
            }
        }
    }
}
