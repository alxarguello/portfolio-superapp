package com.demo.lib.auth.impl

import com.demo.lib.auth.AuthManager
import com.demo.lib.auth.AuthToken
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Production [AuthManager] implementation.
 *
 * In a real app this would use [EncryptedSharedPreferences] for token storage
 * (AES-256-GCM, hardware-backed Keystore), BiometricPrompt gating for
 * CRITICAL operations, and Play Integrity device attestation.
 *
 * For the demo, tokens are stored in memory with simulated refresh logic.
 * The architecture (silent refresh, expiry check, mutex-guarded refresh)
 * is real — only the persistence and biometric layers are stubbed.
 */
class AuthManagerImpl(
    private val clock: () -> Long = System::currentTimeMillis,
) : AuthManager {

    private val mutex = Mutex()

    @Volatile
    private var currentToken: AuthToken? = null

    override suspend fun getValidToken(): String = mutex.withLock {
        val token = currentToken
        if (token != null && !isExpiringSoon(token)) {
            return@withLock token.token
        }
        // Silent refresh — in production this calls the auth server
        val refreshed = refreshToken()
        currentToken = refreshed
        refreshed.token
    }

    override fun invalidate() {
        currentToken = null
    }

    /**
     * Returns true if the token expires within 60 seconds.
     * This triggers a proactive silent refresh before the token actually expires,
     * preventing failed requests due to race conditions.
     */
    private fun isExpiringSoon(token: AuthToken): Boolean {
        return token.expiresAtMillis - clock() < REFRESH_THRESHOLD_MS
    }

    /**
     * Simulates a token refresh. In production this would call the auth server
     * with a refresh token stored in EncryptedSharedPreferences.
     */
    private suspend fun refreshToken(): AuthToken {
        // Demo: generate a new token valid for 30 minutes
        return AuthToken(
            token = "demo-token-${clock()}",
            expiresAtMillis = clock() + TOKEN_LIFETIME_MS,
        )
    }

    companion object {
        private const val REFRESH_THRESHOLD_MS = 60_000L       // 60 seconds
        private const val TOKEN_LIFETIME_MS = 30 * 60 * 1000L  // 30 minutes
    }
}
