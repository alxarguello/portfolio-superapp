package com.demo.vertical.trading.navigation

import androidx.navigation.NavController

class TradingVerticalRouter(private val navController: NavController) {
    fun goTo(route: TradingRoute) {
        navController.navigate(route.route)
    }

    fun back() {
        navController.navigateUp()
    }

    fun goToDashboard() {
        navController.navigate(TradingRoute.Dashboard.route) {
            popUpTo(0) { inclusive = true }
        }
    }

    fun backOrDashboard() {
        if (!navController.navigateUp()) {
            goToDashboard()
        }
    }
}
