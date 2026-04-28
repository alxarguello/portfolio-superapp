package com.demo.lib.network.impl

import com.demo.lib.network.NetworkResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.headers
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

/**
 * [HttpTransport] implementation backed by Ktor's [HttpClient].
 *
 * Engine selection is the caller's responsibility (CIO on Android/JVM,
 * Darwin on iOS for KMP). This class only owns request/response marshaling.
 *
 * Status codes are surfaced verbatim via [Result.success] -- a 4xx or 5xx is
 * not an exception. Only IO errors (network down, DNS failure, TLS error)
 * become [Result.failure]. Coroutine cancellation propagates as a normal
 * [CancellationException] -- it is rethrown, not wrapped.
 */
class KtorHttpTransport(
    private val client: HttpClient,
    private val json: Json = DefaultJson,
) : HttpTransport {

    override suspend fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: Map<String, Any>?,
    ): Result<NetworkResponse> {
        return try {
            val response: HttpResponse = client.request(url) {
                this.method = HttpMethod.parse(method.uppercase())
                headers {
                    headers.forEach { (k, v) -> append(k, v) }
                }
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(JsonElement.serializer(), body.toJsonElement()))
                }
            }
            Result.success(response.toNetworkResponse())
        } catch (ce: CancellationException) {
            // Cooperative cancellation: never swallowed.
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun HttpResponse.toNetworkResponse(): NetworkResponse =
        NetworkResponse(
            statusCode = status.value,
            body = bodyAsText(),
            headers = headers.entries().associate { (name, values) -> name to values.joinToString(",") },
        )

    companion object {
        internal val DefaultJson: Json = Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }
    }
}

/** Convert the loosely-typed [Map<String, Any>] body into a kotlinx-serialization [JsonElement]. */
private fun Any?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is JsonElement -> this
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is String -> JsonPrimitive(this)
    is Map<*, *> -> buildJsonObject {
        for ((k, v) in this@toJsonElement) {
            put(k.toString(), v.toJsonElement())
        }
    }
    is Iterable<*> -> buildJsonArray {
        for (v in this@toJsonElement) {
            add(v.toJsonElement())
        }
    }
    else -> JsonPrimitive(toString())
}
