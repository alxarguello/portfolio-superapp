package com.demo.lib.network.impl

import com.demo.lib.network.DomainConfig
import com.demo.lib.network.DomainConfig.VerticalDomain
import com.demo.test.FakeAuthManager
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * End-to-end test: real [HttpNetworkClient] + real [KtorHttpTransport] +
 * Ktor's in-process [MockEngine]. Verifies the full request shape that hits
 * the wire, not just what HttpNetworkClient hands to the transport interface.
 */
class HttpNetworkClientIntegrationTest {

    private val config = DomainConfig(
        domains = mapOf(
            VerticalDomain.SENDMONEY to "https://sendmoney.api.demo",
            VerticalDomain.PAYMENT to "https://payment.api.demo",
            VerticalDomain.SHOP to "https://shop.api.demo",
            VerticalDomain.CONTACTS to "https://contacts.api.demo",
            VerticalDomain.TRADING to "https://trading.api.demo",
            VerticalDomain.AUTH to "https://auth.api.demo",
            VerticalDomain.OBSERVABILITY to "https://obs.api.demo",
        ),
        fallbackDomain = "https://api.demo",
    )

    private val auth = FakeAuthManager(token = "tok")
    private val keyGen = object : IdempotencyKeyGenerator {
        override fun next(): String = "deterministic-key"
    }

    private class CapturingMockEngine {
        var lastRequest: HttpRequestData? = null
        val engine = MockEngine { request ->
            lastRequest = request
            respond(
                content = ByteReadChannel("""{"ok":true}"""),
                status = HttpStatusCode.OK,
            )
        }
    }

    private fun newClient(): Pair<HttpNetworkClient, CapturingMockEngine> {
        val capturing = CapturingMockEngine()
        val httpClient = HttpClient(capturing.engine)
        val transport = KtorHttpTransport(httpClient)
        val client = HttpNetworkClient(config, auth, transport, keyGen)
        return client to capturing
    }

    @Test
    fun `auth bearer token reaches the wire`() = runTest {
        val (client, captured) = newClient()

        client.request("GET", "/v1/sendmoney/balance")

        assertEquals("Bearer tok", captured.lastRequest!!.headers["Authorization"])
    }

    @ParameterizedTest(name = "{0} carries X-Idempotency-Key on the wire")
    @ValueSource(strings = ["POST", "PUT", "PATCH", "DELETE"])
    fun `non-GET methods carry idempotency key on the wire`(method: String) = runTest {
        val (client, captured) = newClient()

        client.request(method, "/v1/sendmoney/transfer", body = mapOf("amount" to 100))

        assertEquals("deterministic-key", captured.lastRequest!!.headers["X-Idempotency-Key"])
    }

    @Test
    fun `GET does not carry idempotency key on the wire`() = runTest {
        val (client, captured) = newClient()

        client.request("GET", "/v1/sendmoney/balance")

        assertFalse(captured.lastRequest!!.headers.contains("X-Idempotency-Key"))
    }

    @Test
    fun `path-based vertical routing reaches the wire with correct domain`() = runTest {
        val (client, captured) = newClient()

        client.request("GET", "/v1/shop/products?limit=10")

        val url = captured.lastRequest!!.url.toString()
        assertTrue(url.startsWith("https://shop.api.demo/"), "expected shop domain, got $url")
        assertTrue(url.contains("/v1/shop/products"), "expected path preserved, got $url")
    }

    @Test
    fun `explicit vertical override reaches the wire with override domain`() = runTest {
        val (client, captured) = newClient()

        client.request("GET", "/v1/sendmoney/balance", vertical = VerticalDomain.PAYMENT)

        val url = captured.lastRequest!!.url.toString()
        assertTrue(url.startsWith("https://payment.api.demo/"), "expected payment domain, got $url")
    }

    @Test
    fun `OBSERVABILITY routing reaches the obs domain`() = runTest {
        val (client, captured) = newClient()

        client.request("POST", "/v1/observability/event", body = mapOf("type" to "screen_view"))

        val url = captured.lastRequest!!.url.toString()
        assertTrue(url.startsWith("https://obs.api.demo/"), "expected obs domain, got $url")
    }

    @Test
    fun `JSON body is encoded and sent with application json content type`() = runTest {
        val (client, captured) = newClient()

        client.request("POST", "/v1/sendmoney/transfer", body = mapOf("amount" to 100, "to" to "alice"))

        val req = captured.lastRequest!!
        // Ktor stores Content-Type on the body, not the request headers map.
        assertEquals("application/json",
            req.body.contentType?.toString()?.split(";")?.first()?.trim())

        val sent = (req.body as io.ktor.http.content.OutgoingContent.ByteArrayContent).bytes()
            .toString(Charsets.UTF_8)
        assertTrue(sent.contains("\"amount\":100"), "missing amount=100 in $sent")
        assertTrue(sent.contains("\"to\":\"alice\""), "missing to=alice in $sent")
    }

    @Test
    fun `200 response body and status are returned to the caller`() = runTest {
        val (client, _) = newClient()

        val result = client.request("GET", "/v1/sendmoney/balance")

        val response = result.getOrThrow()
        assertEquals(200, response.statusCode)
        assertNotNull(response.body)
        assertEquals("""{"ok":true}""", response.body)
    }
}
