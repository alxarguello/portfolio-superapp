package com.demo.vertical.trading.navigation

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class TradingRoute(val route: String) {
    data object Dashboard : TradingRoute("trading/dashboard")
    data class Trade(val symbol: String) : TradingRoute("trading/trade/$symbol") {
        companion object {
            const val ROUTE_PATTERN = "trading/trade/{symbol}"
        }
    }

    /**
     * Confirm route — needs the actual order details (symbol, side, qty, price)
     * so the screen can show *what* the user is confirming. opKey is the path
     * arg; the rest are query args (per Confirmation Step Display Contract).
     */
    data class Confirm(
        val opKey: String,
        val symbol: String = "",
        val side: String = "",
        val quantity: String = "",
        val price: String = "",
    ) : TradingRoute(
        "trading/confirm/$opKey" +
            "?symbol=${urlEncode(symbol)}" +
            "&side=${urlEncode(side)}" +
            "&quantity=${urlEncode(quantity)}" +
            "&price=${urlEncode(price)}",
    ) {
        companion object {
            const val ROUTE_PATTERN =
                "trading/confirm/{opKey}?symbol={symbol}&side={side}&quantity={quantity}&price={price}"
        }
    }

    data object Success : TradingRoute("trading/success")

    private companion object {
        fun urlEncode(value: String): String =
            URLEncoder.encode(value, StandardCharsets.UTF_8.name())
    }
}
