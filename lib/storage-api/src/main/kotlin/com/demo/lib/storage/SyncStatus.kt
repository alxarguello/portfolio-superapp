package com.demo.lib.storage

/**
 * Aggregate sync status exposed to the UI layer.
 *
 * ViewModels observe this via [AppDataStore.observeSyncStatus] to show
 * sync indicators (e.g., "3 pending operations", spinner while syncing).
 *
 * @property pendingCount Number of operations in [OperationState.PENDING] or [OperationState.SYNCING].
 * @property lastSyncedAt Epoch milliseconds of the last successful sync, or null if never synced.
 * @property isSyncing True if a SyncWorker is currently running.
 */
data class SyncStatus(
    val pendingCount: Int,
    val lastSyncedAt: Long?,
    val isSyncing: Boolean,
)
