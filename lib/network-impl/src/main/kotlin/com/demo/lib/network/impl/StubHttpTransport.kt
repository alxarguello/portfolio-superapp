package com.demo.lib.network.impl

import com.demo.lib.network.NetworkResponse

/**
 * In-memory HTTP transport. Returns a configurable canned response.
 *
 * Useful as a fake for tests that don't want to spin up Ktor's MockEngine,
 * or as a debug-build override for offline demo work. The production binding
 * is [KtorHttpTransport].
 */
class StubHttpTransport : HttpTransport {
    var defaultResponse: Result<NetworkResponse> = Result.success(
        NetworkResponse(statusCode = 200, body = "{\"status\":\"ok\"}")
    )

    override suspend fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: Map<String, Any>?,
    ): Result<NetworkResponse> = defaultResponse
}
