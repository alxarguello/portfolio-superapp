package com.demo.vertical.shop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.demo.lib.flags.FeatureFlag
import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.Navigator
import com.demo.lib.rnbridge.ReactNativeScreen
import com.demo.vertical.shop.navigation.ShopRoute

/**
 * Shop vertical — entirely RN-hosted, gated on the `vertical.shop` flag.
 *
 * When the flag is off, [ShopFeatureFlagGate] swaps the RN NavHost for
 * [ShopUnavailableScreen]. The shell already disables the Shop tab in
 * BottomNavBar on the same flag, so this gate is the second line of
 * defense: it covers deep-link entries and runtime flag flips while the
 * user is on a Shop screen.
 *
 * Each enabled-path route wraps [ReactNativeScreen] with the "shop"
 * bundle and the appropriate screen name. The inner NavHost handles
 * route arguments and passes them as props to the RN component.
 */
@Composable
fun ShopEntryPoint(
    sharedNavigator: Navigator,
    intent: NavigationIntent,
    featureFlag: FeatureFlag,
) {
    ShopFeatureFlagGate(featureFlag = featureFlag) {
        val navController = rememberNavController()

        val startDestination = remember(intent) {
            when (intent) {
                is NavigationIntent.OpenProduct -> ShopRoute.ProductDetail(intent.productId).route
                is NavigationIntent.OpenCart -> ShopRoute.Cart.route
                else -> ShopRoute.Feed.route
            }
        }

        NavHost(navController = navController, startDestination = startDestination) {
            composable(ShopRoute.Feed.route) {
                ReactNativeScreen(bundleId = "shop", screenName = "FeedScreen")
            }
            composable(
                ShopRoute.ProductDetail.ROUTE_PATTERN,
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: ""
                ReactNativeScreen(
                    bundleId = "shop",
                    screenName = "ProductDetailScreen",
                    props = mapOf("productId" to productId),
                )
            }
            composable(ShopRoute.Cart.route) {
                ReactNativeScreen(bundleId = "shop", screenName = "CartScreen")
            }
        }
    }
}
