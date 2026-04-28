package com.demo.vertical.shop.navigation

import androidx.navigation.NavController

class ShopVerticalRouter(private val navController: NavController) {
    fun goTo(route: ShopRoute) {
        navController.navigate(route.route)
    }

    fun back() {
        navController.navigateUp()
    }
}
