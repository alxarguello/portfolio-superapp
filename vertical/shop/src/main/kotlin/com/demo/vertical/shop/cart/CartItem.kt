package com.demo.vertical.shop.cart

data class CartItem(
    val productId: String,
    val name: String,
    val priceInCents: Long,
    val quantity: Int,
)
