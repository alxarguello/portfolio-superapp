package com.demo.lib.network

/**
 * Request priority levels controlling concurrency limits.
 *
 * Each priority tier has a fixed semaphore permit count that caps
 * the number of concurrent in-flight requests at that tier:
 * - [CRITICAL]: 10 permits — biometric-gated operations (send money confirmation)
 * - [HIGH]: 6 permits — user-initiated actions (form submissions)
 * - [NORMAL]: 4 permits — default for most requests
 * - [LOW]: 2 permits — background prefetch, analytics
 */
enum class Priority {
    CRITICAL,
    HIGH,
    NORMAL,
    LOW,
}
