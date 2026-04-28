package com.demo.lib.network

/**
 * Represents an HTTP response from the network layer.
 *
 * @property statusCode HTTP status code (e.g., 200, 404, 500).
 * @property body Response body as a raw string. Empty string if no body.
 * @property headers Response headers as a case-insensitive map.
 */
data class NetworkResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap(),
)
