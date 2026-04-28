package com.demo.vertical.settings.navigation

import androidx.navigation.NavController

class SettingsVerticalRouter(private val navController: NavController) {
    fun goTo(route: SettingsRoute) {
        navController.navigate(route.route)
    }

    fun back() {
        navController.navigateUp()
    }
}
