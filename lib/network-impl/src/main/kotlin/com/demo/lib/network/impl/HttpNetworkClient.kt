package com.demo.lib.network.impl

import com.demo.lib.auth.AuthManager
import com.demo.lib.network.DomainConfig
import com.demo.lib.network.DomainConfig.VerticalDomain
import com.demo.lib.network.NetworkClient
import com.demo.lib.network.NetworkResponse
import com.demo.lib.network.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Engine-agnostic [NetworkClient] implementation. Owns the cross-cutting
 * concerns that sit above the wire:
 *
 *  - Priority-tiered concurrency via per-tier [Semaphore] permits
 *  - Automatic Bearer token injection from [AuthManager]
 *  - Per-vertical domain resolution from [DomainConfig]
 *  - `X-Idempotency-Key` injection on every non-GET request
 *  - `Content-Type: application/json` set when a body is present
 *
 * The actual HTTP byte-shuffling is delegated to [HttpTransport]. The
 * production binding is [KtorHttpTransport]; tests can swap in a
 * `MockEngine`-backed Ktor transport or a [StubHttpTransport].
 */
class HttpNetworkClient(
    private val config: DomainConfig,
    private val auth: AuthManager,
    private val transport: HttpTransport,
    private val idempotencyKeys: IdempotencyKeyGenerator,
) : NetworkClient {

    internal val semaphores = mapOf(
        Priority.CRITICAL to Semaphore(10),
        Priority.HIGH to Semaphore(6),
        Priority.NORMAL to Semaphore(4),
        Priority.LOW to Semaphore(2),
    )

    override suspend fun request(
        method: String,
        path: String,
        body: Map<String, Any>?,
        priority: Priority,
        vertical: VerticalDomain?,
    ): Result<NetworkResponse> {
        val domain = config.domains[vertical ?: inferVertical(path)] ?: config.fallbackDomain
        val url = "$domain$path"
        val token = auth.getValidToken()
        val headers = buildHeaders(method, token, priority, body)

        return withContext(Dispatchers.IO) {
            semaphores.getValue(priority).withPermit {
                transport.execute(
                    method = method,
                    url = url,
                    headers = headers,
                    body = body,
                )
            }
        }
    }

    private fun buildHeaders(
        method: String,
        token: String,
        priority: Priority,
        body: Map<String, Any>?,
    ): Map<String, String> = buildMap {
        put("Authorization", "Bearer $token")
        put("X-Request-Priority", priority.name)
        if (!isGet(method)) {
            put("X-Idempotency-Key", idempotencyKeys.next())
        }
        if (body != null) {
            put("Content-Type", "application/json")
        }
    }

    private fun isGet(method: String): Boolean = method.equals("GET", ignoreCase = true)

    companion object {
        /**
         * Infer the target [VerticalDomain] from the request path prefix.
         * Used when the caller doesn't explicitly specify a vertical.
         */
        fun inferVertical(path: String): VerticalDomain = when {
            path.startsWith("/v1/sendmoney") -> VerticalDomain.SENDMONEY
            path.startsWith("/v1/payment") -> VerticalDomain.PAYMENT
            path.startsWith("/v1/shop") -> VerticalDomain.SHOP
            path.startsWith("/v1/contacts") -> VerticalDomain.CONTACTS
            path.startsWith("/v1/trading") -> VerticalDomain.TRADING
            path.startsWith("/v1/auth") -> VerticalDomain.AUTH
            path.startsWith("/v1/observability") -> VerticalDomain.OBSERVABILITY
            else -> VerticalDomain.SENDMONEY // fallback
        }
    }
}
