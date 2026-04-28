package com.demo.lib.rnbridge

import com.demo.lib.network.NetworkClient
import com.demo.lib.network.NetworkResponse
import com.demo.lib.network.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * JS → Native network bridge.
 *
 * In production, this is a `@ReactModule` Turbo Module registered with the
 * React Native instance. JS calls `NetworkBridge.request(params)` and receives
 * a Promise that resolves/rejects based on the native [NetworkClient] result.
 *
 * This class encapsulates the bridge logic independent of the RN SDK types.
 * The actual Turbo Module adapter delegates to this class.
 *
 * ```typescript
 * // JS usage:
 * const response = await NetworkBridge.request({
 *     method: 'GET', path: '/v1/shop/product/123', priority: 'NORMAL'
 * });
 * ```
 */
class NetworkRequestBridge(
    private val networkClient: NetworkClient,
    private val scope: CoroutineScope,
) {
    /**
     * Execute a network request on behalf of JS.
     *
     * @param method HTTP method.
     * @param path Request path.
     * @param priority Priority tier name (CRITICAL, HIGH, NORMAL, LOW).
     * @param onSuccess Called with the [NetworkResponse] on success.
     * @param onError Called with the error message on failure.
     */
    fun request(
        method: String,
        path: String,
        priority: String = "NORMAL",
        onSuccess: (NetworkResponse) -> Unit,
        onError: (String) -> Unit,
    ) {
        scope.launch {
            networkClient.request(
                method = method,
                path = path,
                priority = Priority.valueOf(priority),
            ).fold(
                onSuccess = { onSuccess(it) },
                onFailure = { onError(it.message ?: "Unknown error") },
            )
        }
    }
}
