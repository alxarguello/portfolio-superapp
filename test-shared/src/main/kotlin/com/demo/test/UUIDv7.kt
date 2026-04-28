package com.demo.test

import java.nio.ByteBuffer
import java.util.UUID

/**
 * Deterministic UUIDv7 generator for tests.
 *
 * UUIDv7 embeds a Unix timestamp in the most significant 48 bits, making
 * keys monotonically increasing and B-tree friendly. This test variant
 * uses a controllable clock so that generated keys are predictable.
 *
 * In production, use `java.util.UUID.randomUUID()` or a real UUIDv7
 * library with the system clock.
 */
class UUIDv7(
    private var currentTimeMillis: Long = 0L,
    private var counter: Int = 0,
) {
    /**
     * Generate the next UUIDv7 string.
     *
     * Each call increments the counter to ensure uniqueness within the
     * same millisecond. Call [advanceTime] to move the clock forward.
     */
    fun next(): String {
        val timestamp = currentTimeMillis
        val seq = counter++

        val buffer = ByteBuffer.allocate(16)
        // Bits 0-47: timestamp
        buffer.putShort((timestamp ushr 32).toShort())
        buffer.putInt((timestamp and 0xFFFFFFFFL).toInt())
        // Bits 48-51: version 7
        // Bits 52-63: seq high bits
        buffer.putShort(((0x7000) or (seq and 0x0FFF)).toShort())
        // Bits 64-65: variant 10
        // Bits 66-127: seq low bits + padding
        buffer.putLong((0x8000000000000000uL or (seq.toLong().toULong() and 0x3FFFFFFFFFFFFFFFuL)).toLong())

        buffer.flip()
        val msb = buffer.getLong()
        val lsb = buffer.getLong()
        return UUID(msb, lsb).toString()
    }

    /** Advance the clock by [millis] milliseconds and reset the counter. */
    fun advanceTime(millis: Long) {
        currentTimeMillis += millis
        counter = 0
    }

    /** Set the clock to an absolute [timeMillis] value and reset the counter. */
    fun setTime(timeMillis: Long) {
        currentTimeMillis = timeMillis
        counter = 0
    }
}
