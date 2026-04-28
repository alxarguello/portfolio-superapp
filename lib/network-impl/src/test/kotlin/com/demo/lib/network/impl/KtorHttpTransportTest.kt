package com.demo.lib.network.impl

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.IOException

class KtorHttpTransportTest {

    /** Build a Ktor [HttpClient] driven by a [MockEngine] handler. */
    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): HttpClient =
        HttpClient(MockEngine { request -> handler(request) })

    @Test
    fun `GET 200 round-trips status, body, and headers`() = runTest {
        val transport = KtorHttpTransport(client { _ ->
            respond(
                content = ByteReadChannel("""{"ok":true}"""),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        })

        val result = transport.execute(
            method = "GET",
            url = "https://api.demo.com/v1/sendmoney/balance",
            headers = emptyMap(),
            body = null,
        )

        val response = result.getOrThrow()
        assertEquals(200, response.statusCode)
        assertEquals("""{"ok":true}""", response.body)
        assertTrue(response.headers["Content-Type"]?.contains("application/json") == true)
    }

    @Test
    fun `POST encodes body as JSON and sets Content-Type`() = runTest {
        var captured: HttpRequestData? = null
        val transport = KtorHttpTransport(client { request ->
            captured = request
            respond("""{"ok":true}""", status = HttpStatusCode.OK)
        })

        transport.execute(
            method = "POST",
            url = "https://api.demo.com/v1/sendmoney/transfer",
            headers = emptyMap(),
            body = mapOf("amount" to 100, "to" to "alice"),
        )

        val req = captured!!
        // The transport sets Content-Type via Ktor's contentType(), which lands
        // on the request body, not the request headers (that's how Ktor models
        // it). Check the body's Content-Type instead.
        assertEquals("application/json", req.body.contentType?.toString()?.split(";")?.first()?.trim())

        val sent = (req.body as io.ktor.http.content.OutgoingContent.ByteArrayContent).bytes()
            .toString(Charsets.UTF_8)
        assertTrue(sent.contains("\"amount\":100"), "body did not contain amount=100: $sent")
        assertTrue(sent.contains("\"to\":\"alice\""), "body did not contain to=alice: $sent")
    }

    @Test
    fun `request headers are forwarded to the engine`() = runTest {
        var capturedHeaders: io.ktor.http.Headers? = null
        val transport = KtorHttpTransport(client { request ->
            capturedHeaders = request.headers
            respond("ok", HttpStatusCode.OK)
        })

        transport.execute(
            method = "GET",
            url = "https://api.demo.com/v1/sendmoney/balance",
            headers = mapOf(
                "Authorization" to "Bearer xyz",
                "X-Idempotency-Key" to "key-123",
            ),
            body = null,
        )

        assertEquals("Bearer xyz", capturedHeaders!!["Authorization"])
        assertEquals("key-123", capturedHeaders!!["X-Idempotency-Key"])
    }

    @ParameterizedTest(name = "non-2xx status {0} surfaces as Result.success")
    @ValueSource(ints = [400, 401, 404, 409, 422, 500, 502, 503])
    fun `non-2xx status surfaces as Result success`(code: Int) = runTest {
        val transport = KtorHttpTransport(client { _ ->
            respond("""{"error":"boom"}""", HttpStatusCode.fromValue(code))
        })

        val result = transport.execute(
            method = "GET",
            url = "https://api.demo.com/v1/anything",
            headers = emptyMap(),
            body = null,
        )

        val response = result.getOrThrow()
        assertEquals(code, response.statusCode)
        assertEquals("""{"error":"boom"}""", response.body)
    }

    @Test
    fun `IO failure surfaces as Result failure`() = runTest {
        val boom = IOException("network down")
        val transport = KtorHttpTransport(client { _ -> throw boom })

        val result = transport.execute(
            method = "GET",
            url = "https://api.demo.com/v1/anything",
            headers = emptyMap(),
            body = null,
        )

        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull())
        // The thrown cause may be wrapped by Ktor; assert the message survives
        // somewhere in the chain so the caller has actionable info.
        val chain = generateSequence(result.exceptionOrNull()) { it.cause }
        assertTrue(chain.any { it.message?.contains("network down") == true },
            "expected 'network down' somewhere in the cause chain")
    }

    @Test
    fun `engine error response is surfaced verbatim`() = runTest {
        // respondError() is the library-blessed way to send a non-2xx response.
        val transport = KtorHttpTransport(client { _ ->
            respondError(HttpStatusCode.BadGateway, "upstream is sad")
        })

        val result = transport.execute("GET", "https://api.demo.com/x", emptyMap(), null)

        val response = result.getOrThrow()
        assertEquals(502, response.statusCode)
        assertEquals("upstream is sad", response.body)
    }

    @Test
    fun `coroutine cancellation propagates through transport`() = runTest {
        val started = CompletableDeferred<Unit>()
        val transport = KtorHttpTransport(client { _ ->
            started.complete(Unit)
            // Suspend until the coroutine is cancelled.
            awaitCancellation()
        })

        coroutineScope {
            val job: Job = launch {
                transport.execute("GET", "https://api.demo.com/slow", emptyMap(), null)
            }
            started.await()
            job.cancel()
            withTimeout(1_000) { job.join() }
            assertTrue(job.isCancelled)
        }
    }
}
