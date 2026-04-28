package com.demo.lib.storage.impl.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for operations queued for background sync.
 *
 * Uses UUIDv7 as primary key — monotonic, B-tree friendly.
 * Payload is AES-GCM encrypted before write (encryption handled by RoomAppDataStore).
 */
@Entity(tableName = "pending_operations")
data class PendingOperationEntity(
    @PrimaryKey val idempotencyKey: String,
    val type: String,
    val payload: ByteArray,
    val priority: String,
    val state: String,
    val createdAt: Long,
    val lastAttemptAt: Long? = null,
    val retryCount: Int = 0,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PendingOperationEntity) return false
        return idempotencyKey == other.idempotencyKey
    }

    override fun hashCode(): Int = idempotencyKey.hashCode()
}
