package com.demo.lib.rnbridge

import com.demo.lib.network.DomainConfig
import com.demo.lib.network.NetworkClient
import com.demo.lib.network.NetworkResponse
import com.demo.lib.network.Priority
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkRequestBridgeTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Test
    fun `request calls NetworkClient and invokes onSuccess`() = testScope.runTest {
        val fakeClient = FakeNetworkClient(
            Result.success(NetworkResponse(200, """{"status":"ok"}"""))
        )
        val bridge = NetworkRequestBridge(fakeClient, testScope)

        var response: NetworkResponse? = null
        bridge.request("GET", "/v1/shop/products", "NORMAL", onSuccess = { response = it }, onError = {})

        advanceUntilIdle()

        assertNotNull(response)
        assertEquals(200, response?.statusCode)
    }

    @Test
    fun `request invokes onError on failure`() = testScope.runTest {
        val fakeClient = FakeNetworkClient(Result.failure(RuntimeException("timeout")))
        val bridge = NetworkRequestBridge(fakeClient, testScope)

        var error: String? = null
        bridge.request("POST", "/v1/sendmoney/transfer", "HIGH", onSuccess = {}, onError = { error = it })

        advanceUntilIdle()

        assertEquals("timeout", error)
    }
}

private class FakeNetworkClient(private val result: Result<NetworkResponse>) : NetworkClient {
    override suspend fun request(
        method: String,
        path: String,
        body: Map<String, Any>?,
        priority: Priority,
        vertical: DomainConfig.VerticalDomain?,
    ): Result<NetworkResponse> = result
}
