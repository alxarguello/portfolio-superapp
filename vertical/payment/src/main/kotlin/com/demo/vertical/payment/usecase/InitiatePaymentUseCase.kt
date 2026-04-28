package com.demo.vertical.payment.usecase

import com.demo.lib.network.Priority
import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.lib.storage.UUIDv7
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class InitiatePaymentUseCase @Inject constructor(
    private val dataStore: AppDataStore,
) {
    suspend fun execute(
        merchantId: String,
        amount: String,
        method: String,
    ): Pair<String, Flow<OperationState>> {
        val key = UUIDv7.generate()
        val payload = "$method|$merchantId|$amount".toByteArray()

        dataStore.queueOperation(
            type = OperationType.PAYMENT,
            payload = payload,
            idempotencyKey = key,
            priority = Priority.HIGH,
        )

        return key to dataStore.observeOperation(key)
    }
}
