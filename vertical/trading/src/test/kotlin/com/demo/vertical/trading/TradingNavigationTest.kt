package com.demo.vertical.trading

import com.demo.lib.navigation.NavigationIntent
import com.demo.vertical.trading.navigation.TradingRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TradingNavigationTest {

    private fun resolveStartDestination(intent: NavigationIntent): String = when (intent) {
        is NavigationIntent.OpenTradingPair -> TradingRoute.Trade(intent.symbol).route
        is NavigationIntent.ExecuteTrade -> TradingRoute.Trade(intent.symbol).route
        else -> TradingRoute.Dashboard.route
    }

    @Test
    fun `None intent starts at Dashboard`() {
        assertEquals(TradingRoute.Dashboard.route, resolveStartDestination(NavigationIntent.None))
    }

    @Test
    fun `OpenTradingPair intent starts at Trade with symbol`() {
        assertEquals("trading/trade/DEMO", resolveStartDestination(NavigationIntent.OpenTradingPair("DEMO")))
    }

    @Test
    fun `ExecuteTrade intent starts at Trade with symbol`() {
        assertEquals("trading/trade/SAPP", resolveStartDestination(NavigationIntent.ExecuteTrade("SAPP", "BUY")))
    }

    @Test
    fun `unrelated intents start at Dashboard`() {
        assertEquals(TradingRoute.Dashboard.route, resolveStartDestination(NavigationIntent.OpenCart))
        assertEquals(TradingRoute.Dashboard.route, resolveStartDestination(NavigationIntent.ViewContact("c1")))
    }

    @Test
    fun `all routes have correct path values`() {
        assertEquals("trading/dashboard", TradingRoute.Dashboard.route)
        assertEquals("trading/trade/{symbol}", TradingRoute.Trade.ROUTE_PATTERN)
        assertEquals("trading/trade/ARCH", TradingRoute.Trade("ARCH").route)
        assertEquals(
            "trading/confirm/{opKey}?symbol={symbol}&side={side}&quantity={quantity}&price={price}",
            TradingRoute.Confirm.ROUTE_PATTERN,
        )
        // No-arg form (defaults) — empty query values are safe placeholders.
        assertEquals(
            "trading/confirm/key-1?symbol=&side=&quantity=&price=",
            TradingRoute.Confirm("key-1").route,
        )
        // Full form encodes the order details.
        assertEquals(
            "trading/confirm/key-1?symbol=ARCH&side=BUY&quantity=10.0&price=42.50",
            TradingRoute.Confirm("key-1", "ARCH", "BUY", "10.0", "42.50").route,
        )
        assertEquals("trading/success", TradingRoute.Success.route)
    }
}
