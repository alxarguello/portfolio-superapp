package com.demo.lib.storage

import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/**
 * UUIDv7 generator for idempotency keys.
 *
 * Embeds a Unix timestamp in the most significant 48 bits, producing
 * monotonically increasing keys that are B-tree friendly for Room indexes.
 *
 * Thread-safe via [AtomicInteger] counter.
 */
object UUIDv7 {
    private val counter = AtomicInteger(0)
    private var lastTimestamp = 0L

    fun generate(): String {
        val timestamp = System.currentTimeMillis()
        val seq: Int
        synchronized(this) {
            if (timestamp != lastTimestamp) {
                lastTimestamp = timestamp
                counter.set(0)
            }
            seq = counter.getAndIncrement()
        }

        val buffer = ByteBuffer.allocate(16)
        buffer.putShort((timestamp ushr 32).toShort())
        buffer.putInt((timestamp and 0xFFFFFFFFL).toInt())
        buffer.putShort(((0x7000) or (seq and 0x0FFF)).toShort())
        buffer.putLong((0x8000000000000000uL or (seq.toLong().toULong() and 0x3FFFFFFFFFFFFFFFuL)).toLong())

        buffer.flip()
        return UUID(buffer.getLong(), buffer.getLong()).toString()
    }
}
