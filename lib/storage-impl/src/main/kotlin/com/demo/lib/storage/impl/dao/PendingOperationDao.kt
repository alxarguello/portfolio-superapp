package com.demo.lib.storage.impl.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.demo.lib.storage.impl.entity.PendingOperationEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for pending operations.
 *
 * Key feature: [claimForSync] implements atomic CAS (Compare-And-Swap)
 * to prevent dual execution by concurrent SyncWorkers or the live sync path.
 */
@Dao
interface PendingOperationDao {
    /** Insert idempotently — duplicate key is silently ignored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(op: PendingOperationEntity)

    @Query("UPDATE pending_operations SET state = :state WHERE idempotencyKey = :key")
    suspend fun updateState(key: String, state: String)

    /**
     * Atomic CAS: PENDING -> SYNCING.
     * Returns number of rows affected: 1 = claimed, 0 = already claimed by another path.
     */
    @Query("UPDATE pending_operations SET state = 'SYNCING', lastAttemptAt = :now WHERE idempotencyKey = :key AND state = 'PENDING'")
    suspend fun claimForSync(key: String, now: Long = System.currentTimeMillis()): Int

    @Query("SELECT * FROM pending_operations WHERE idempotencyKey = :key")
    fun observeOperation(key: String): Flow<PendingOperationEntity?>

    @Query("SELECT * FROM pending_operations ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PendingOperationEntity>>

    @Query("SELECT * FROM pending_operations WHERE type = :type ORDER BY createdAt DESC")
    fun observeByType(type: String): Flow<List<PendingOperationEntity>>

    @Query("SELECT COUNT(*) FROM pending_operations WHERE state IN ('PENDING', 'SYNCING')")
    fun observePendingCount(): Flow<Int>
}
