package com.demo.vertical.sendmoney.navigation

import androidx.navigation.NavController

class SendMoneyVerticalRouter(private val navController: NavController) {
    fun goTo(route: SendMoneyRoute) {
        navController.navigate(route.route)
    }

    fun back() {
        navController.navigateUp()
    }

    /** Navigate to Dashboard, clearing the entire vertical backstack. */
    fun goToDashboard() {
        navController.navigate(SendMoneyRoute.Dashboard.route) {
            popUpTo(0) { inclusive = true }
        }
    }

    /** Try navigateUp; if nothing to pop, go to Dashboard instead. */
    fun backOrDashboard() {
        if (!navController.navigateUp()) {
            goToDashboard()
        }
    }
}
