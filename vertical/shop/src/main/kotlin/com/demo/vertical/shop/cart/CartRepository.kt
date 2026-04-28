package com.demo.vertical.shop.cart

import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.OperationState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory cart for the Shop vertical.
 *
 * `@Singleton` per ADR-005: state is observed by the RN cart screen
 * (through NetworkBridge endpoints — Phase 12) and mutated by the
 * post-payment coordinator below. A `@ViewModelScoped` cart would
 * silently fork into independent copies.
 *
 * The cart is purposely not persisted — the demo treats it as session
 * state. Persistence would move it to Room without changing the contract.
 */
@Singleton
class CartRepository @Inject constructor() {

    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    private val _pendingCheckoutOpKey = MutableStateFlow<String?>(null)
    val pendingCheckoutOpKey: StateFlow<String?> = _pendingCheckoutOpKey.asStateFlow()

    fun add(item: CartItem) {
        _items.update { current ->
            val existing = current.indexOfFirst { it.productId == item.productId }
            if (existing >= 0) {
                current.toMutableList().also {
                    val merged = it[existing].copy(quantity = it[existing].quantity + item.quantity)
                    it[existing] = merged
                }
            } else {
                current + item
            }
        }
    }

    fun remove(productId: String) {
        _items.update { current -> current.filterNot { it.productId == productId } }
    }

    fun clear() {
        _items.value = emptyList()
        _pendingCheckoutOpKey.value = null
    }

    /**
     * Mark this cart as awaiting confirmation of [opKey] — the operation key
     * returned by the Payment vertical when checkout fires PayMerchant.
     * The coordinator below clears the cart once the operation reaches CONFIRMED.
     */
    fun markCheckoutPending(opKey: String) {
        _pendingCheckoutOpKey.value = opKey
    }

    fun totalCents(): Long = _items.value.sumOf { it.priceInCents * it.quantity }
}

/**
 * Round-trip closure for the Cart Checkout → Payment → return flow (ADR-014).
 *
 * `start()` launches a coroutine that observes the pending checkout opKey and,
 * when [AppDataStore.observeOperation] reports CONFIRMED for that key, clears
 * the cart. Wiring this on the native side (rather than in RN) keeps the cart
 * mutator and the cart observer pointing at the same `@Singleton` source —
 * the standard pattern for round-trip flows in this codebase.
 *
 * Started from the application scope (e.g., a `@HiltAndroidApp` `Application`'s
 * `onCreate`), since the cart can be checked out and confirmed across multiple
 * vertical-VM lifecycles.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class CartCheckoutCoordinator @Inject constructor(
    private val cart: CartRepository,
    private val dataStore: AppDataStore,
) {

    private var watchJob: Job? = null

    /**
     * Begin watching the pending-checkout opKey. When the cart's
     * `markCheckoutPending(opKey)` is called and the operation later
     * transitions to CONFIRMED, the cart clears itself.
     *
     * `flatMapLatest` ensures only one `observeOperation` collection is
     * active at a time — if the cart is checked out twice in succession,
     * the previous watcher is cancelled. Idempotent on the start side too:
     * calling start() twice does not double-subscribe.
     */
    fun start(scope: CoroutineScope) {
        if (watchJob?.isActive == true) return
        watchJob = scope.launch {
            cart.pendingCheckoutOpKey
                .flatMapLatest { opKey ->
                    if (opKey == null) emptyFlow()
                    else dataStore.observeOperation(opKey)
                }
                .collect { state ->
                    if (state == OperationState.CONFIRMED) cart.clear()
                }
        }
    }
}
