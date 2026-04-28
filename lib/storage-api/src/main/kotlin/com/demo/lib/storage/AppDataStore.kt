package com.demo.lib.storage

import com.demo.lib.network.Priority
import kotlinx.coroutines.flow.Flow

/**
 * Local storage abstraction for the offline-first data layer.
 *
 * Room is the single source of truth for all domain state. The UI never
 * reads directly from the network — ViewModels observe Room via Flow,
 * and the network layer writes into Room.
 *
 * Contract obligations:
 * - [queueOperation] must be idempotent: inserting the same [idempotencyKey]
 *   twice is a no-op (INSERT with ON CONFLICT IGNORE).
 * - [observeOperation] must emit the current state immediately and then
 *   emit on every state change until the Flow is cancelled.
 * - Implementations must be thread-safe.
 */
interface AppDataStore {
    /**
     * Queue an operation for background sync.
     *
     * @param type The vertical operation category.
     * @param payload Encrypted operation data.
     * @param idempotencyKey UUIDv7 key for exactly-once delivery.
     * @param priority Sync priority for this operation.
     */
    suspend fun queueOperation(
        type: OperationType,
        payload: ByteArray,
        idempotencyKey: String,
        priority: Priority = Priority.NORMAL,
    )

    /**
     * Observe all operations, optionally filtered by [type].
     *
     * Returns a Flow that emits the current list and re-emits on every change.
     */
    fun observeOperations(type: OperationType? = null): Flow<List<OperationEntity>>

    /**
     * Observe the lifecycle state of a single operation by its idempotency key.
     *
     * Emits the current state immediately and on every state transition.
     */
    fun observeOperation(idempotencyKey: String): Flow<OperationState>

    /** Observe aggregate sync status for UI indicators. */
    fun observeSyncStatus(): Flow<SyncStatus>
}
