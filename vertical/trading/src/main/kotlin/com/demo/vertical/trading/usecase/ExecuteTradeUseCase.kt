package com.demo.vertical.trading.usecase

import com.demo.lib.network.Priority
import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.lib.storage.UUIDv7
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ExecuteTradeUseCase @Inject constructor(
    private val dataStore: AppDataStore,
) {
    suspend fun execute(
        symbol: String,
        side: String,
        quantity: Double,
    ): Pair<String, Flow<OperationState>> {
        val key = UUIDv7.generate()
        val payload = "$side|$symbol|$quantity".toByteArray()

        dataStore.queueOperation(
            type = OperationType.TRADE_ORDER,
            payload = payload,
            idempotencyKey = key,
            priority = Priority.CRITICAL,
        )

        return key to dataStore.observeOperation(key)
    }
}
