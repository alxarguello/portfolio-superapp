package com.demo.lib.network.impl

import com.demo.lib.network.NetworkResponse

/**
 * Abstraction over the actual HTTP transport layer.
 *
 * Production binding is [KtorHttpTransport] (Ktor + CIO engine). Tests bind
 * either [StubHttpTransport] for callers that just want a canned response, or
 * a [KtorHttpTransport] backed by Ktor's in-process `MockEngine` for tests
 * that need to exercise real request/response framing without a socket.
 *
 * SOLID note: this is the only seam the engine swap touches. Replacing Ktor
 * with Cronet, OkHttp, or anything else means writing a new implementation of
 * this interface and rebinding it in DI -- no callers change.
 */
interface HttpTransport {
    suspend fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: Map<String, Any>?,
    ): Result<NetworkResponse>
}
