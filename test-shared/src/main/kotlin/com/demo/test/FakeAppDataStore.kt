package com.demo.test

import com.demo.lib.network.Priority
import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.OperationEntity
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.OperationType
import com.demo.lib.storage.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [AppDataStore] implementation for tests.
 *
 * Exposes [confirmOperation] and [failOperation] helpers so tests can
 * drive state transitions without a real Room database or SyncWorker.
 *
 * Note on the version-counter pattern: `OperationEntity.equals` overrides
 * equality to compare only `idempotencyKey`, so a state transition produces
 * a map that is `equals()` to the previous one. `MutableStateFlow` would
 * then treat the update as a no-op and silently swallow both the storage
 * write and the downstream emission. We therefore keep `operationsMap` as
 * a plain `var` and drive reactivity off [operationsVersion], which always
 * increments on every mutation.
 */
class FakeAppDataStore : AppDataStore {

    @Volatile
    private var operationsMap: Map<String, OperationEntity> = emptyMap()
    private val operationsVersion = MutableStateFlow(0L)
    private val _syncStatus = MutableStateFlow(SyncStatus(0, null, false))

    override suspend fun queueOperation(
        type: OperationType,
        payload: ByteArray,
        idempotencyKey: String,
        priority: Priority,
    ) {
        if (operationsMap.containsKey(idempotencyKey)) return // idempotent
        operationsMap = operationsMap + (idempotencyKey to OperationEntity(
            idempotencyKey = idempotencyKey,
            type = type,
            payload = payload,
            priority = priority,
            state = OperationState.PENDING,
            createdAt = System.currentTimeMillis(),
        ))
        operationsVersion.value += 1
        updateSyncStatus()
    }

    override fun observeOperations(type: OperationType?): Flow<List<OperationEntity>> =
        operationsVersion.map {
            operationsMap.values
                .filter { type == null || it.type == type }
                .sortedByDescending { it.createdAt }
        }

    override fun observeOperation(idempotencyKey: String): Flow<OperationState> =
        operationsVersion.map {
            operationsMap[idempotencyKey]?.state ?: OperationState.PENDING
        }

    override fun observeSyncStatus(): Flow<SyncStatus> = _syncStatus

    // --- Test helpers ---

    /** Transition an operation to [OperationState.CONFIRMED]. */
    fun confirmOperation(key: String) {
        updateOperationState(key, OperationState.CONFIRMED)
    }

    /** Transition an operation to [OperationState.FAILED]. */
    fun failOperation(key: String) {
        updateOperationState(key, OperationState.FAILED)
    }

    /** Transition an operation to [OperationState.SYNCING]. */
    fun startSyncing(key: String) {
        updateOperationState(key, OperationState.SYNCING)
        _syncStatus.update { it.copy(isSyncing = true) }
    }

    /** Returns all queued operations for assertion. */
    fun allOperations(): Map<String, OperationEntity> = operationsMap

    /** Clear all operations. */
    fun reset() {
        operationsMap = emptyMap()
        operationsVersion.value += 1
        _syncStatus.value = SyncStatus(0, null, false)
    }

    private fun updateOperationState(key: String, state: OperationState) {
        val op = operationsMap[key] ?: return
        operationsMap = operationsMap + (key to op.copy(state = state))
        operationsVersion.value += 1
        updateSyncStatus()
    }

    private fun updateSyncStatus() {
        val pending = operationsMap.values.count {
            it.state == OperationState.PENDING || it.state == OperationState.SYNCING
        }
        _syncStatus.update { it.copy(pendingCount = pending) }
    }
}
