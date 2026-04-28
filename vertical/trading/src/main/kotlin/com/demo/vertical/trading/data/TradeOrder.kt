package com.demo.vertical.trading.data

data class TradeOrder(
    val symbol: String,
    val side: String,     // "BUY" or "SELL"
    val quantity: Double,
    val limitPrice: Double?,  // null = market order
)
