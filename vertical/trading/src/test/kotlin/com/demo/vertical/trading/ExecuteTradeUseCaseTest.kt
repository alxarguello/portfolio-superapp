package com.demo.vertical.trading

import com.demo.lib.network.Priority
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.test.FakeAppDataStore
import com.demo.vertical.trading.usecase.ExecuteTradeUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExecuteTradeUseCaseTest {

    private val fakeDataStore = FakeAppDataStore()
    private val useCase = ExecuteTradeUseCase(fakeDataStore)

    @Test
    fun `execute queues TRADE_ORDER with CRITICAL priority`() = runTest {
        val (key, _) = useCase.execute("DEMO", "BUY", 10.0)

        val ops = fakeDataStore.allOperations()
        assertEquals(1, ops.size)
        val op = ops[key]!!
        assertEquals(OperationType.TRADE_ORDER, op.type)
        assertEquals(Priority.CRITICAL, op.priority)
        assertEquals(OperationState.PENDING, op.state)
    }

    @Test
    fun `execute returns flow that emits PENDING`() = runTest {
        val (_, stateFlow) = useCase.execute("SAPP", "SELL", 5.0)
        assertEquals(OperationState.PENDING, stateFlow.first())
    }

    @Test
    fun `execute payload contains side, symbol, and quantity`() = runTest {
        val (key, _) = useCase.execute("ARCH", "BUY", 3.0)
        val payload = String(fakeDataStore.allOperations()[key]!!.payload)
        assertTrue(payload.contains("BUY"))
        assertTrue(payload.contains("ARCH"))
        assertTrue(payload.contains("3.0"))
    }

    @Test
    fun `execute generates unique keys`() = runTest {
        val (key1, _) = useCase.execute("DEMO", "BUY", 1.0)
        val (key2, _) = useCase.execute("DEMO", "SELL", 2.0)
        assertTrue(key1 != key2)
    }
}
