package com.demo.vertical.payment.navigation

import androidx.navigation.NavController

class PaymentVerticalRouter(private val navController: NavController) {
    fun goTo(route: PaymentRoute) {
        navController.navigate(route.route)
    }

    fun back() {
        navController.navigateUp()
    }

    fun goToUpcoming() {
        navController.navigate(PaymentRoute.Upcoming.route) {
            popUpTo(0) { inclusive = true }
        }
    }

    fun backOrUpcoming() {
        if (!navController.navigateUp()) {
            goToUpcoming()
        }
    }
}
