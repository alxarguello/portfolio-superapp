package com.demo.lib.navigation.impl

import com.demo.lib.navigation.AppRoute
import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.NavigationIntentSerializer
import com.demo.lib.navigation.RecipientHint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShellNavigatorTest {

    @Test
    fun `buildRouteString with None intent produces correct path`() {
        val route = ShellNavigator.buildRouteString(AppRoute.SendMoney, NavigationIntent.None)
        assertTrue(route.startsWith("vertical/sendmoney?intent="))
    }

    @Test
    fun `buildRouteString with SendTo ByEmail round-trips through decode`() {
        val intent = NavigationIntent.SendTo(RecipientHint.ByEmail("alice@demo.com"))
        val route = ShellNavigator.buildRouteString(AppRoute.SendMoney, intent)

        // Extract the encoded intent from the route
        val encoded = route.substringAfter("intent=")
        val decoded = NavigationIntentSerializer.decode(encoded)

        assertEquals(intent, decoded)
    }

    @Test
    fun `buildRouteString with OpenProduct round-trips correctly`() {
        val intent = NavigationIntent.OpenProduct("p1")
        val route = ShellNavigator.buildRouteString(AppRoute.Shop, intent)

        assertTrue(route.startsWith("vertical/shop?intent="))
        val decoded = NavigationIntentSerializer.decode(route.substringAfter("intent="))
        assertEquals(intent, decoded)
    }

    @Test
    fun `buildRouteString maps all AppRoutes to correct paths`() {
        val cases = mapOf(
            AppRoute.SendMoney to "vertical/sendmoney",
            AppRoute.Payment to "vertical/payment",
            AppRoute.Shop to "vertical/shop",
            AppRoute.Contacts to "vertical/contacts",
            AppRoute.Settings to "vertical/settings",
        )
        for ((route, expectedPrefix) in cases) {
            val result = ShellNavigator.buildRouteString(route, NavigationIntent.None)
            assertTrue(result.startsWith("$expectedPrefix?intent="), "Route $route should start with $expectedPrefix")
        }
    }
}
