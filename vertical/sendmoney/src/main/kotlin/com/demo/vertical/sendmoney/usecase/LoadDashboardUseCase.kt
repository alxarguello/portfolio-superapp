package com.demo.vertical.sendmoney.usecase

import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.OperationType
import com.demo.lib.storage.QuickSendContact
import com.demo.lib.storage.TransferSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import javax.inject.Inject

data class DashboardData(
    val balance: BigDecimal,
    val recentTransfers: List<TransferSummary>,
    val quickSendContacts: List<QuickSendContact>,
)

class LoadDashboardUseCase @Inject constructor(
    private val dataStore: AppDataStore,
) {
    fun observe(): Flow<DashboardData> =
        dataStore.observeOperations(OperationType.SEND_MONEY).map { ops ->
            DashboardData(
                balance = STUB_BALANCE,
                recentTransfers = ops.take(5).map { op ->
                    val parts = String(op.payload).split("|")
                    TransferSummary(
                        idempotencyKey = op.idempotencyKey,
                        recipientName = parts.getOrElse(1) { "Unknown" },
                        recipientEmail = parts.getOrElse(1) { "" },
                        amount = parts.getOrElse(2) { "0" }.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                        state = op.state,
                        createdAt = op.createdAt,
                    )
                },
                quickSendContacts = STUB_CONTACTS,
            )
        }

    companion object {
        private val STUB_BALANCE = BigDecimal("1234.56")
        private val STUB_CONTACTS = listOf(
            QuickSendContact("c1", "Alice", "alice@demo.com"),
            QuickSendContact("c2", "Bob", "bob@demo.com"),
            QuickSendContact("c3", "Carol", "carol@demo.com"),
        )
    }
}
