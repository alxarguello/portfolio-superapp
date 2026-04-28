package com.demo.vertical.trading.data

data class StockTick(
    val symbol: String,
    val price: Double,
    val timestamp: Long,
)
