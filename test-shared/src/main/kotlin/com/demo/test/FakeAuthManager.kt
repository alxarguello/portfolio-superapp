package com.demo.test

import com.demo.lib.auth.AuthManager

/**
 * In-memory [AuthManager] implementation for tests.
 *
 * Returns a fixed token string. Tracks [invalidateCount] for assertion
 * that production code calls [invalidate] at the right time.
 */
class FakeAuthManager(
    private val token: String = "fake-token-for-tests",
) : AuthManager {
    /** Number of times [invalidate] has been called. */
    var invalidateCount: Int = 0
        private set

    override suspend fun getValidToken(): String = token

    override fun invalidate() {
        invalidateCount++
    }

    /** Reset call counters. */
    fun reset() {
        invalidateCount = 0
    }
}
