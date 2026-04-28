package com.demo.lib.network.impl

import com.demo.lib.network.DomainConfig
import com.demo.lib.network.DomainConfig.VerticalDomain
import com.demo.lib.network.NetworkResponse
import com.demo.lib.network.Priority
import com.demo.test.FakeAuthManager
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class HttpNetworkClientTest {

    private val config = DomainConfig(
        domains = mapOf(
            VerticalDomain.SENDMONEY to "https://sendmoney.api.demo",
            VerticalDomain.PAYMENT to "https://payment.api.demo",
            VerticalDomain.SHOP to "https://shop.api.demo",
            VerticalDomain.CONTACTS to "https://contacts.api.demo",
            VerticalDomain.AUTH to "https://auth.api.demo",
            VerticalDomain.OBSERVABILITY to "https://obs.api.demo",
        ),
        fallbackDomain = "https://api.demo",
    )

    private val auth = FakeAuthManager(token = "test-token")
    private val keyGen = FixedIdempotencyKeyGenerator("idem-fixed-key")

    /**
     * A capturing transport: records the last execute() call so the test can
     * assert what HttpNetworkClient produced. Returns a configurable response.
     */
    private class CapturingTransport(
        private val response: Result<NetworkResponse> = Result.success(NetworkResponse(200, "{}")),
    ) : HttpTransport {
        var method: String? = null
        var url: String? = null
        var headers: Map<String, String> = emptyMap()
        var body: Map<String, Any>? = null

        override suspend fun execute(
            method: String,
            url: String,
            headers: Map<String, String>,
            body: Map<String, Any>?,
        ): Result<NetworkResponse> {
            this.method = method
            this.url = url
            this.headers = headers
            this.body = body
            return response
        }
    }

    private class FixedIdempotencyKeyGenerator(private val value: String) : IdempotencyKeyGenerator {
        override fun next(): String = value
    }

    @ParameterizedTest(name = "inferVertical: {0} -> {1}")
    @CsvSource(
        "/v1/sendmoney/transfer, SENDMONEY",
        "/v1/payment/initiate, PAYMENT",
        "/v1/shop/products, SHOP",
        "/v1/contacts/list, CONTACTS",
        "/v1/trading/quote, TRADING",
        "/v1/auth/refresh, AUTH",
        "/v1/observability/log, OBSERVABILITY",
    )
    fun `inferVertical routes to correct domain`(path: String, expected: String) {
        val result = HttpNetworkClient.inferVertical(path)
        assertEquals(VerticalDomain.valueOf(expected), result)
    }

    @Test
    fun `request injects auth token in headers`() = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        client.request("GET", "/v1/sendmoney/balance")

        assertEquals("Bearer test-token", transport.headers["Authorization"])
    }

    @Test
    fun `request routes to correct domain based on path`() = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        client.request("GET", "/v1/shop/products")

        assertEquals("https://shop.api.demo/v1/shop/products", transport.url)
    }

    @Test
    fun `request with explicit vertical overrides path inference`() = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        // Path says sendmoney but explicit vertical says SHOP.
        client.request("GET", "/v1/sendmoney/balance", vertical = VerticalDomain.SHOP)

        assertEquals("https://shop.api.demo/v1/sendmoney/balance", transport.url)
    }

    @Test
    fun `request routes OBSERVABILITY paths to obs domain`() = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        client.request("POST", "/v1/observability/event", body = mapOf("type" to "screen_view"))

        assertEquals("https://obs.api.demo/v1/observability/event", transport.url)
    }

    @ParameterizedTest(name = "{0} carries X-Idempotency-Key")
    @ValueSource(strings = ["POST", "PUT", "PATCH", "DELETE"])
    fun `non-GET requests carry idempotency key`(method: String) = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        client.request(method, "/v1/sendmoney/transfer", body = mapOf("amount" to 100))

        assertEquals("idem-fixed-key", transport.headers["X-Idempotency-Key"])
    }

    @Test
    fun `GET requests do not carry idempotency key`() = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        client.request("GET", "/v1/sendmoney/balance")

        assertFalse(transport.headers.containsKey("X-Idempotency-Key"))
    }

    @Test
    fun `request with body sets Content-Type to application json`() = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        client.request("POST", "/v1/sendmoney/transfer", body = mapOf("amount" to 100))

        assertEquals("application/json", transport.headers["Content-Type"])
    }

    @Test
    fun `request without body does not set Content-Type`() = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        client.request("GET", "/v1/sendmoney/balance")

        assertFalse(transport.headers.containsKey("Content-Type"))
    }

    @Test
    fun `request emits priority header`() = runTest {
        val transport = CapturingTransport()
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        client.request("GET", "/v1/sendmoney/balance", priority = Priority.CRITICAL)

        assertEquals("CRITICAL", transport.headers["X-Request-Priority"])
    }

    @Test
    fun `request returns transport result verbatim`() = runTest {
        val expected = NetworkResponse(404, "{\"error\":\"not_found\"}")
        val transport = CapturingTransport(response = Result.success(expected))
        val client = HttpNetworkClient(config, auth, transport, keyGen)

        val result = client.request("GET", "/v1/sendmoney/missing")

        assertNotNull(result.getOrNull())
        assertEquals(404, result.getOrNull()?.statusCode)
    }

    @Test
    fun `CRITICAL semaphore allows 10 concurrent requests`() = runTest {
        var concurrentCount = 0
        var maxConcurrent = 0
        val transport = object : HttpTransport {
            override suspend fun execute(
                method: String,
                url: String,
                headers: Map<String, String>,
                body: Map<String, Any>?,
            ): Result<NetworkResponse> {
                concurrentCount++
                if (concurrentCount > maxConcurrent) maxConcurrent = concurrentCount
                delay(50)
                concurrentCount--
                return Result.success(NetworkResponse(200, "{}"))
            }
        }

        val client = HttpNetworkClient(config, auth, transport, keyGen)
        val jobs = (1..12).map {
            async {
                client.request("GET", "/v1/sendmoney/test", priority = Priority.CRITICAL)
            }
        }
        jobs.forEach { it.await() }

        assertTrue(maxConcurrent <= 10, "CRITICAL permits should cap at 10, was $maxConcurrent")
    }
}
