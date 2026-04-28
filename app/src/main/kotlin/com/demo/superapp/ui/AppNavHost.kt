package com.demo.superapp.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.demo.lib.flags.FeatureFlag
import com.demo.lib.navigation.AppRoute
import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.NavigationIntentSerializer
import com.demo.lib.navigation.Navigator
import com.demo.lib.storage.BottomNavConfig
import com.demo.vertical.contacts.ContactsEntryPoint
import com.demo.vertical.payment.PaymentEntryPoint
import com.demo.vertical.sendmoney.SendMoneyEntryPoint
import com.demo.vertical.settings.SettingsEntryPoint
import com.demo.vertical.shop.ShopEntryPoint
import com.demo.vertical.trading.TradingEntryPoint

/**
 * NavGraphBuilder extension that registers a vertical destination with
 * optional [NavigationIntent] argument decoding.
 */
fun NavGraphBuilder.verticalDestination(
    route: AppRoute,
    content: @Composable (NavigationIntent) -> Unit,
) {
    composable(
        route = "${route.path}?intent={intent}",
        arguments = listOf(
            navArgument("intent") {
                type = NavType.StringType
                defaultValue = NavigationIntentSerializer.encode(NavigationIntent.None)
            },
        ),
    ) { backStackEntry ->
        val encodedIntent = backStackEntry.arguments?.getString("intent") ?: ""
        val intent = runCatching { NavigationIntentSerializer.decode(encodedIntent) }
            .getOrDefault(NavigationIntent.None)
        content(intent)
    }
}

@Composable
fun AppNavHost(
    config: BottomNavConfig,
    featureFlag: FeatureFlag,
    navigator: Navigator,
    navController: NavHostController = rememberNavController(),
) {

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route?.substringBefore("?")

    Scaffold(
        bottomBar = {
            BottomNavBar(
                config = config,
                currentRoute = currentRoute,
                featureFlag = featureFlag,
                onItemSelected = { route ->
                    navController.navigate("${route.path}?intent=${NavigationIntentSerializer.encode(NavigationIntent.None)}") {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { innerPadding ->
        val startRoute = "${config.mainVertical}?intent={intent}"

        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            verticalDestination(AppRoute.SendMoney) { intent ->
                SendMoneyEntryPoint(sharedNavigator = navigator, intent = intent)
            }
            verticalDestination(AppRoute.Payment) { intent ->
                PaymentEntryPoint(sharedNavigator = navigator, intent = intent)
            }
            verticalDestination(AppRoute.Shop) { intent ->
                ShopEntryPoint(sharedNavigator = navigator, intent = intent, featureFlag = featureFlag)
            }
            verticalDestination(AppRoute.Contacts) { intent ->
                ContactsEntryPoint(sharedNavigator = navigator, intent = intent)
            }
            verticalDestination(AppRoute.Trading) { intent ->
                TradingEntryPoint(sharedNavigator = navigator, intent = intent)
            }
            verticalDestination(AppRoute.Settings) { intent ->
                SettingsEntryPoint(sharedNavigator = navigator, intent = intent)
            }
        }
    }
}
