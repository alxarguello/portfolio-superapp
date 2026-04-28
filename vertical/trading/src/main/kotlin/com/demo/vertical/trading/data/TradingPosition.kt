package com.demo.vertical.trading.data

data class TradingPosition(
    val symbol: String,
    val name: String,
    val quantity: Double,
    val averageCost: Double,
    val currentPrice: Double,
) {
    val marketValue: Double get() = quantity * currentPrice
    val gainLoss: Double get() = (currentPrice - averageCost) * quantity
    val gainLossPercent: Double get() = if (averageCost > 0) (currentPrice - averageCost) / averageCost * 100 else 0.0
}
