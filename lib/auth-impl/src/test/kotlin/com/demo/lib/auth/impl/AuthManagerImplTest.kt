package com.demo.lib.auth.impl

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AuthManagerImplTest {

    @Test
    fun `getValidToken returns a token`() = runTest {
        val auth = AuthManagerImpl()
        val token = auth.getValidToken()
        assertTrue(token.isNotBlank())
    }

    @Test
    fun `getValidToken returns same token when not expiring`() = runTest {
        var now = 1_000_000L
        val auth = AuthManagerImpl(clock = { now })

        val first = auth.getValidToken()
        now += 5_000 // 5 seconds later — well within the 30-min lifetime
        val second = auth.getValidToken()

        assertEquals(first, second)
    }

    @Test
    fun `getValidToken refreshes when token expires within 60 seconds`() = runTest {
        var now = 1_000_000L
        val auth = AuthManagerImpl(clock = { now })

        val first = auth.getValidToken()
        // Jump to 59 seconds before expiry (30 min = 1_800_000ms, threshold = 60_000ms)
        now += 1_800_000L - 59_000L
        val second = auth.getValidToken()

        assertNotEquals(first, second, "Token should have been refreshed")
    }

    @Test
    fun `invalidate forces new token on next call`() = runTest {
        var now = 1_000_000L
        val auth = AuthManagerImpl(clock = { now })
        val first = auth.getValidToken()
        now += 1_000 // advance clock so refreshed token has different timestamp
        auth.invalidate()
        val second = auth.getValidToken()
        assertNotEquals(first, second, "Token should be different after invalidation")
    }
}
