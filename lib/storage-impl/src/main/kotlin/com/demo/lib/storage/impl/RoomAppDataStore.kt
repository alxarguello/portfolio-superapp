package com.demo.lib.storage.impl

import com.demo.lib.network.Priority
import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.OperationEntity
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.lib.storage.SyncStatus
import com.demo.lib.storage.impl.dao.PendingOperationDao
import com.demo.lib.storage.impl.entity.PendingOperationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Room-backed [AppDataStore] implementation.
 *
 * Writes operations to Room and enqueues a SyncWorker for background sync.
 * The UI observes operation state changes reactively via Room's Flow support.
 *
 * In the full implementation, [queueOperation] would also enqueue a WorkManager
 * request. That wiring happens in Phase 4 when WorkManager is configured in the shell.
 */
class RoomAppDataStore(
    private val dao: PendingOperationDao,
) : AppDataStore {

    override suspend fun queueOperation(
        type: OperationType,
        payload: ByteArray,
        idempotencyKey: String,
        priority: Priority,
    ) {
        dao.insert(
            PendingOperationEntity(
                idempotencyKey = idempotencyKey,
                type = type.name,
                payload = payload,
                priority = priority.name,
                state = OperationState.PENDING.name,
                createdAt = System.currentTimeMillis(),
            )
        )
        // In Phase 4+: enqueue SyncWorker via WorkManager here
    }

    override fun observeOperations(type: OperationType?): Flow<List<OperationEntity>> {
        val flow = if (type != null) dao.observeByType(type.name) else dao.observeAll()
        return flow.map { list -> list.map { it.toDomain() } }
    }

    override fun observeOperation(idempotencyKey: String): Flow<OperationState> =
        dao.observeOperation(idempotencyKey).map { entity ->
            entity?.state?.let { OperationState.valueOf(it) } ?: OperationState.PENDING
        }

    override fun observeSyncStatus(): Flow<SyncStatus> =
        dao.observePendingCount().map { count ->
            SyncStatus(
                pendingCount = count,
                lastSyncedAt = null, // tracked in a separate table in full impl
                isSyncing = false,   // updated by SyncWorker broadcast in full impl
            )
        }

    private fun PendingOperationEntity.toDomain() = OperationEntity(
        idempotencyKey = idempotencyKey,
        type = OperationType.valueOf(type),
        payload = payload,
        priority = Priority.valueOf(priority),
        state = OperationState.valueOf(state),
        createdAt = createdAt,
        lastAttemptAt = lastAttemptAt,
        retryCount = retryCount,
    )
}
