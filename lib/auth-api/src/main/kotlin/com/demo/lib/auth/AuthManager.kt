package com.demo.lib.auth

/**
 * Manages authentication tokens for network requests.
 *
 * Implementations handle token storage, silent refresh, and invalidation.
 * Verticals never manage tokens directly — they call [getValidToken] and
 * receive a ready-to-use Bearer token string.
 *
 * Contract obligations:
 * - [getValidToken] must return a non-expired token. If the current token
 *   expires within 60 seconds, the implementation must refresh silently.
 * - [invalidate] clears the stored token, forcing a fresh login on the
 *   next [getValidToken] call.
 * - Implementations must be thread-safe.
 */
interface AuthManager {
    /** Returns a valid Bearer token string, refreshing silently if needed. */
    suspend fun getValidToken(): String

    /** Clears stored credentials, forcing re-authentication on next call. */
    fun invalidate()
}
