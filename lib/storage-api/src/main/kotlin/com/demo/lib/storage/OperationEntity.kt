package com.demo.lib.storage

import com.demo.lib.network.Priority

/**
 * Domain representation of a pending operation.
 *
 * This is the API-layer model observed by ViewModels via Flow.
 * The storage-impl module maps this to/from the Room entity internally.
 *
 * @property idempotencyKey UUIDv7 key ensuring exactly-once delivery.
 * @property type The vertical operation category.
 * @property payload Encrypted operation data (opaque at this layer).
 * @property priority Request priority for when this operation is synced.
 * @property state Current lifecycle state.
 * @property createdAt Epoch milliseconds when the operation was queued.
 * @property lastAttemptAt Epoch milliseconds of the last sync attempt, or null.
 * @property retryCount Number of failed sync attempts.
 */
data class OperationEntity(
    val idempotencyKey: String,
    val type: OperationType,
    val payload: ByteArray,
    val priority: Priority,
    val state: OperationState,
    val createdAt: Long,
    val lastAttemptAt: Long? = null,
    val retryCount: Int = 0,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is OperationEntity) return false
        return idempotencyKey == other.idempotencyKey
    }

    override fun hashCode(): Int = idempotencyKey.hashCode()
}
