package com.demo.lib.navigation.impl

import androidx.navigation.NavController
import com.demo.lib.navigation.AppRoute
import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.NavigationIntentSerializer
import com.demo.lib.navigation.Navigator

/**
 * Shell-level [Navigator] backed by the app's root [NavController].
 *
 * Translates [AppRoute] + [NavigationIntent] into NavController calls.
 * The intent is serialized as a Base64 JSON query parameter — the shell
 * never inspects its contents.
 *
 * In a Hilt-wired app, the [NavController] is provided via CompositionLocal
 * rather than constructor injection (it's only available inside a Composable).
 */
class ShellNavigator(
    private val navController: NavController,
) : Navigator {

    override fun navigateTo(route: AppRoute, intent: NavigationIntent) {
        val encoded = NavigationIntentSerializer.encode(intent)
        navController.navigate("${route.path}?intent=$encoded")
    }

    override fun navigateBack() {
        navController.navigateUp()
    }

    companion object {
        /**
         * Build the full route string for a given [route] and [intent].
         *
         * Exposed for testing — allows verifying route construction without
         * a real NavController.
         */
        fun buildRouteString(route: AppRoute, intent: NavigationIntent): String {
            val encoded = NavigationIntentSerializer.encode(intent)
            return "${route.path}?intent=$encoded"
        }
    }
}
