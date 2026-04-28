package com.demo.vertical.contacts.navigation

import androidx.navigation.NavController

class ContactsVerticalRouter(private val navController: NavController) {
    fun goTo(route: ContactsRoute) {
        navController.navigate(route.route)
    }

    fun back() {
        navController.navigateUp()
    }
}
