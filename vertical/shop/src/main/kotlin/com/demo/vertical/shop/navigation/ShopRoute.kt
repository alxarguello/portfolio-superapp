package com.demo.vertical.shop.navigation

sealed class ShopRoute(val route: String) {
    data object Feed : ShopRoute("shop/feed")
    data class ProductDetail(val productId: String) : ShopRoute("shop/product/$productId") {
        companion object {
            const val ROUTE_PATTERN = "shop/product/{productId}"
        }
    }
    data object Cart : ShopRoute("shop/cart")
}
