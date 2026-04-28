package com.demo.vertical.sendmoney

import com.demo.lib.network.Priority
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.test.FakeAppDataStore
import com.demo.vertical.sendmoney.usecase.SendMoneyUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SendMoneyUseCaseTest {

    private val fakeDataStore = FakeAppDataStore()
    private val useCase = SendMoneyUseCase(fakeDataStore)

    @Test
    fun `execute queues operation with SEND_MONEY type and HIGH priority`() = runTest {
        val (key, _) = useCase.execute("alice@demo.com", "100.00", "EMAIL")

        val ops = fakeDataStore.allOperations()
        assertEquals(1, ops.size)
        val op = ops[key]!!
        assertEquals(OperationType.SEND_MONEY, op.type)
        assertEquals(Priority.HIGH, op.priority)
        assertEquals(OperationState.PENDING, op.state)
    }

    @Test
    fun `execute returns flow that emits PENDING`() = runTest {
        val (_, stateFlow) = useCase.execute("bob@demo.com", "50.00", "SMS")
        assertEquals(OperationState.PENDING, stateFlow.first())
    }

    @Test
    fun `execute payload contains method, recipient, and amount`() = runTest {
        val (key, _) = useCase.execute("carol@demo.com", "75.00", "EMAIL")
        val payload = String(fakeDataStore.allOperations()[key]!!.payload)
        assertTrue(payload.contains("EMAIL"))
        assertTrue(payload.contains("carol@demo.com"))
        assertTrue(payload.contains("75.00"))
    }

    @Test
    fun `execute generates unique keys for each call`() = runTest {
        val (key1, _) = useCase.execute("a@b.com", "10", "EMAIL")
        val (key2, _) = useCase.execute("c@d.com", "20", "SMS")
        assertTrue(key1 != key2)
        assertEquals(2, fakeDataStore.allOperations().size)
    }
}
