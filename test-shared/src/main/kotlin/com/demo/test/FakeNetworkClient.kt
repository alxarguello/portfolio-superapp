package com.demo.test

import com.demo.lib.network.DomainConfig
import com.demo.lib.network.NetworkClient
import com.demo.lib.network.NetworkResponse
import com.demo.lib.network.Priority

/**
 * In-memory [NetworkClient] implementation for tests.
 *
 * Configure responses per path via [enqueueResponse]. All requests are
 * captured in [capturedRequests] for assertion.
 */
class FakeNetworkClient : NetworkClient {
    private val responses = mutableMapOf<String, Result<NetworkResponse>>()
    private val _capturedRequests = mutableListOf<CapturedRequest>()

    /** All requests made through this client, in order. */
    val capturedRequests: List<CapturedRequest> get() = _capturedRequests.toList()

    /** Default response returned when no per-path response is configured. */
    var defaultResponse: Result<NetworkResponse> = Result.success(
        NetworkResponse(statusCode = 200, body = "{}")
    )

    override suspend fun request(
        method: String,
        path: String,
        body: Map<String, Any>?,
        priority: Priority,
        vertical: DomainConfig.VerticalDomain?,
    ): Result<NetworkResponse> {
        _capturedRequests.add(CapturedRequest(method, path, body, priority, vertical))
        return responses[path] ?: defaultResponse
    }

    /** Configure a response for a specific [path]. */
    fun enqueueResponse(path: String, response: Result<NetworkResponse>) {
        responses[path] = response
    }

    /** Configure a successful JSON response for a specific [path]. */
    fun enqueueSuccess(path: String, statusCode: Int = 200, body: String = "{}") {
        responses[path] = Result.success(NetworkResponse(statusCode, body))
    }

    /** Configure a transport-level failure for a specific [path]. */
    fun enqueueFailure(path: String, exception: Throwable) {
        responses[path] = Result.failure(exception)
    }

    /** Clear all configured responses and captured requests. */
    fun reset() {
        responses.clear()
        _capturedRequests.clear()
    }

    data class CapturedRequest(
        val method: String,
        val path: String,
        val body: Map<String, Any>?,
        val priority: Priority,
        val vertical: DomainConfig.VerticalDomain?,
    )
}
