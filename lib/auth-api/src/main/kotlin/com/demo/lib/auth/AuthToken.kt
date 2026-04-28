package com.demo.lib.auth

/**
 * Represents an authentication token with its expiry.
 *
 * @property token The Bearer token string used in Authorization headers.
 * @property expiresAtMillis Epoch milliseconds when this token expires.
 *   Callers should never cache this — use [AuthManager.getValidToken] instead,
 *   which handles silent refresh transparently.
 */
data class AuthToken(
    val token: String,
    val expiresAtMillis: Long,
)
