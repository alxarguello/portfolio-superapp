package com.demo.lib.network.impl

import com.demo.lib.storage.UUIDv7

/**
 * Generates the value used for the `X-Idempotency-Key` header on non-GET
 * requests. Pulled out as an interface so:
 *   - tests can inject a deterministic generator
 *   - SyncWorker retries can reuse a stored key for the same logical operation
 *     (the whole point of idempotency keys: stable across retries)
 */
interface IdempotencyKeyGenerator {
    fun next(): String
}

class UuidV7IdempotencyKeyGenerator : IdempotencyKeyGenerator {
    override fun next(): String = UUIDv7.generate()
}
