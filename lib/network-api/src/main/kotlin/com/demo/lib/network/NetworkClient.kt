package com.demo.lib.network

/**
 * HTTP client abstraction for all API calls.
 *
 * Implementations (e.g., HttpNetworkClient) handle:
 * - Priority-tiered concurrency via semaphore permits
 * - Automatic Bearer token injection from AuthManager
 * - Per-vertical domain resolution from DomainConfig
 * - X-Idempotency-Key header injection
 * - Cancellation-safe request lifecycle via structured concurrency
 *
 * Contract obligations:
 * - Requests must be cancellation-safe: cancelling the coroutine must
 *   cancel the underlying HTTP request.
 * - Implementations must be thread-safe.
 * - Network errors are returned as [Result.failure], not thrown.
 */
interface NetworkClient {
    /**
     * Execute an HTTP request.
     *
     * @param method HTTP method (GET, POST, PUT, DELETE).
     * @param path Request path (e.g., "/v1/sendmoney/transfer").
     * @param body Optional request body as key-value pairs, serialized to JSON.
     * @param priority Concurrency tier for this request. Defaults to [Priority.NORMAL].
     * @param vertical Explicit vertical domain override. If null, the implementation
     *   infers the vertical from the request [path] prefix.
     * @return [Result.success] with [NetworkResponse] on HTTP response (including 4xx/5xx),
     *   or [Result.failure] on transport-level errors (timeout, DNS, connection refused).
     */
    suspend fun request(
        method: String,
        path: String,
        body: Map<String, Any>? = null,
        priority: Priority = Priority.NORMAL,
        vertical: DomainConfig.VerticalDomain? = null,
    ): Result<NetworkResponse>
}
