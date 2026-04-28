package com.demo.vertical.payment

import com.demo.lib.network.Priority
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.test.FakeAppDataStore
import com.demo.vertical.payment.usecase.InitiatePaymentUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InitiatePaymentUseCaseTest {

    private val fakeDataStore = FakeAppDataStore()
    private val useCase = InitiatePaymentUseCase(fakeDataStore)

    @Test
    fun `execute queues operation with PAYMENT type and HIGH priority`() = runTest {
        val (key, _) = useCase.execute("merchant-1", "100.00", "MERCHANT")

        val ops = fakeDataStore.allOperations()
        assertEquals(1, ops.size)
        val op = ops[key]!!
        assertEquals(OperationType.PAYMENT, op.type)
        assertEquals(Priority.HIGH, op.priority)
        assertEquals(OperationState.PENDING, op.state)
    }

    @Test
    fun `execute returns flow that emits PENDING`() = runTest {
        val (_, stateFlow) = useCase.execute("merchant-2", "50.00", "QR")
        assertEquals(OperationState.PENDING, stateFlow.first())
    }

    @Test
    fun `execute payload contains method, merchantId, and amount`() = runTest {
        val (key, _) = useCase.execute("merchant-3", "75.00", "QR")
        val payload = String(fakeDataStore.allOperations()[key]!!.payload)
        assertTrue(payload.contains("QR"))
        assertTrue(payload.contains("merchant-3"))
        assertTrue(payload.contains("75.00"))
    }

    @Test
    fun `execute generates unique keys`() = runTest {
        val (key1, _) = useCase.execute("m1", "10", "QR")
        val (key2, _) = useCase.execute("m2", "20", "MERCHANT")
        assertTrue(key1 != key2)
    }
}
