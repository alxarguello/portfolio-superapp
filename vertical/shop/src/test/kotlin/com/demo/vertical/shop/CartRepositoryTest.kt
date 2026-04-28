package com.demo.vertical.shop

import com.demo.lib.storage.OperationState
import com.demo.test.FakeAppDataStore
import com.demo.vertical.shop.cart.CartCheckoutCoordinator
import com.demo.vertical.shop.cart.CartItem
import com.demo.vertical.shop.cart.CartRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CartRepositoryTest {

    private fun item(id: String, qty: Int = 1, price: Long = 1000L) =
        CartItem(productId = id, name = "Item $id", priceInCents = price, quantity = qty)

    @Test
    fun `add merges quantity for existing product`() {
        val cart = CartRepository()
        cart.add(item("p1", qty = 2, price = 500L))
        cart.add(item("p1", qty = 3, price = 500L))

        assertEquals(1, cart.items.value.size)
        assertEquals(5, cart.items.value.first().quantity)
        assertEquals(2_500L, cart.totalCents())
    }

    @Test
    fun `remove deletes by productId`() {
        val cart = CartRepository()
        cart.add(item("p1"))
        cart.add(item("p2"))
        cart.remove("p1")

        assertEquals(1, cart.items.value.size)
        assertEquals("p2", cart.items.value.first().productId)
    }

    @Test
    fun `clear empties items and pendingCheckoutOpKey`() {
        val cart = CartRepository()
        cart.add(item("p1"))
        cart.markCheckoutPending("op-123")

        cart.clear()

        assertTrue(cart.items.value.isEmpty())
        assertNull(cart.pendingCheckoutOpKey.value)
    }

    @Test
    fun `coordinator clears cart when pending checkout op confirms`() = runTest {
        val cart = CartRepository()
        val dataStore = FakeAppDataStore()
        val coordinator = CartCheckoutCoordinator(cart, dataStore)
        cart.add(item("p1", qty = 2))
        cart.add(item("p2", qty = 1))

        // Payment vertical queues the operation when checkout fires
        dataStore.queueOperation(
            type = com.demo.lib.storage.OperationType.PAYMENT,
            payload = ByteArray(0),
            idempotencyKey = "op-checkout-1",
        )

        coordinator.start(backgroundScope)
        runCurrent()
        cart.markCheckoutPending("op-checkout-1")
        runCurrent()

        // Payment confirms — the cart should auto-clear
        dataStore.confirmOperation("op-checkout-1")
        runCurrent()

        assertTrue(cart.items.value.isEmpty(), "cart should be cleared after CONFIRMED")
        assertNull(cart.pendingCheckoutOpKey.value, "pending opKey should be reset by clear()")
    }

    @Test
    fun `coordinator does not clear cart while operation is still PENDING`() = runTest {
        val cart = CartRepository()
        val dataStore = FakeAppDataStore()
        val coordinator = CartCheckoutCoordinator(cart, dataStore)
        cart.add(item("p1", qty = 2))
        dataStore.queueOperation(
            type = com.demo.lib.storage.OperationType.PAYMENT,
            payload = ByteArray(0),
            idempotencyKey = "op-pending",
        )

        coordinator.start(backgroundScope)
        runCurrent()
        cart.markCheckoutPending("op-pending")
        runCurrent()

        assertFalse(cart.items.value.isEmpty(), "cart should still have items while pending")
    }
}
