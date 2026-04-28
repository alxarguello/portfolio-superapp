package com.demo.lib.storage

/**
 * Categories of operations that can be queued for offline sync.
 *
 * Each type maps to a vertical's domain operation. The SyncWorker uses
 * the type to determine which backend endpoint to call during sync.
 */
enum class OperationType {
    SEND_MONEY,
    PAYMENT,
    SHOP_PURCHASE,
    TRADE_ORDER,
}
