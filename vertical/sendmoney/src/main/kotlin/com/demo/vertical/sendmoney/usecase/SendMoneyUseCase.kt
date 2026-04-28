package com.demo.vertical.sendmoney.usecase

import com.demo.lib.network.Priority
import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.lib.storage.UUIDv7
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SendMoneyUseCase @Inject constructor(
    private val dataStore: AppDataStore,
) {
    /**
     * Queue a send money operation and return a Flow observing its state.
     *
     * @return Pair of the generated idempotency key and a Flow of [OperationState].
     */
    suspend fun execute(
        recipient: String,
        amount: String,
        method: String,
    ): Pair<String, Flow<OperationState>> {
        val key = UUIDv7.generate()
        val payload = "$method|$recipient|$amount".toByteArray()

        dataStore.queueOperation(
            type = OperationType.SEND_MONEY,
            payload = payload,
            idempotencyKey = key,
            priority = Priority.HIGH,
        )

        return key to dataStore.observeOperation(key)
    }
}
