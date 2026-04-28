package com.demo.lib.storage

/**
 * Lifecycle states for a queued offline operation.
 *
 * State transitions: [PENDING] -> [SYNCING] -> [CONFIRMED] or [FAILED].
 * The [PENDING] -> [SYNCING] transition uses atomic CAS (Compare-And-Swap)
 * to prevent dual execution by concurrent SyncWorkers.
 */
enum class OperationState {
    /** Queued locally, waiting for sync. */
    PENDING,
    /** Claimed by SyncWorker, sync in progress. */
    SYNCING,
    /** Successfully synced to the backend. */
    CONFIRMED,
    /** Sync failed after all retry attempts exhausted. */
    FAILED,
}
