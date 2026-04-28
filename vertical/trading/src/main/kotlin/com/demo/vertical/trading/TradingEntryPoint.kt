package com.demo.vertical.trading

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.Navigator
import com.demo.vertical.trading.navigation.TradingRoute
import com.demo.vertical.trading.navigation.TradingVerticalRouter
import com.demo.vertical.trading.screen.TradingConfirmScreen
import com.demo.vertical.trading.screen.TradingDashboardScreen
import com.demo.vertical.trading.screen.TradingScreen
import com.demo.vertical.trading.screen.TradingSuccessScreen
import com.demo.vertical.trading.viewmodel.TradingDashboardViewModel
import com.demo.vertical.trading.viewmodel.TradingEvent
import com.demo.vertical.trading.viewmodel.TradingUiState
import com.demo.vertical.trading.viewmodel.TradingViewModel

@Composable
fun TradingEntryPoint(
    sharedNavigator: Navigator,
    intent: NavigationIntent,
) {
    val navController = rememberNavController()
    val router = remember(navController) { TradingVerticalRouter(navController) }

    val startDestination = remember(intent) {
        when (intent) {
            is NavigationIntent.OpenTradingPair -> TradingRoute.Trade(intent.symbol).route
            is NavigationIntent.ExecuteTrade -> TradingRoute.Trade(intent.symbol).route
            else -> TradingRoute.Dashboard.route
        }
    }

    val intentSide = remember(intent) {
        (intent as? NavigationIntent.ExecuteTrade)?.side ?: "BUY"
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(TradingRoute.Dashboard.route) {
            val viewModel: TradingDashboardViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            TradingDashboardScreen(
                uiState = uiState,
                onBuy = { symbol -> router.goTo(TradingRoute.Trade(symbol)) },
                onSell = { symbol -> router.goTo(TradingRoute.Trade(symbol)) },
            )
        }
        composable(
            TradingRoute.Trade.ROUTE_PATTERN,
            arguments = listOf(navArgument("symbol") { type = NavType.StringType }),
        ) { backStackEntry ->
            val symbol = backStackEntry.arguments?.getString("symbol") ?: ""
            val viewModel: TradingViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val settledPrice by viewModel.settledPrice.collectAsStateWithLifecycle()
            val liveTick by viewModel.ticksForSymbol(symbol).collectAsStateWithLifecycle()

            // Settle the price once when entering the screen
            LaunchedEffect(symbol) { viewModel.settlePrice(symbol) }

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is TradingEvent.NavigateToConfirm -> router.goTo(
                            TradingRoute.Confirm(
                                opKey = event.opKey,
                                symbol = event.symbol,
                                side = event.side,
                                quantity = event.quantity.toString(),
                                price = event.price.toString(),
                            ),
                        )
                        is TradingEvent.NavigateToSuccess -> router.goTo(TradingRoute.Success)
                    }
                }
            }

            TradingScreen(
                symbol = symbol,
                settledPrice = settledPrice,
                liveTick = liveTick,
                isLoading = uiState is TradingUiState.Loading,
                initialSide = intentSide,
                onExecute = { side, qty -> viewModel.executeTrade(symbol, side, qty) },
                onCancel = { router.backOrDashboard() },
            )
        }
        composable(
            TradingRoute.Confirm.ROUTE_PATTERN,
            arguments = listOf(
                navArgument("opKey") { type = NavType.StringType },
                navArgument("symbol") { type = NavType.StringType; defaultValue = "" },
                navArgument("side") { type = NavType.StringType; defaultValue = "" },
                navArgument("quantity") { type = NavType.StringType; defaultValue = "" },
                navArgument("price") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { backStackEntry ->
            val opKey = backStackEntry.arguments?.getString("opKey") ?: ""
            val symbol = backStackEntry.arguments?.getString("symbol").orEmpty()
            val side = backStackEntry.arguments?.getString("side").orEmpty()
            val quantity = backStackEntry.arguments?.getString("quantity").orEmpty()
            val price = backStackEntry.arguments?.getString("price").orEmpty()
            TradingConfirmScreen(
                opKey = opKey,
                symbol = symbol,
                side = side,
                quantity = quantity,
                price = price,
                onConfirm = { router.goTo(TradingRoute.Success) },
                onCancel = { router.backOrDashboard() },
            )
        }
        composable(TradingRoute.Success.route) {
            TradingSuccessScreen(onDone = { router.goToDashboard() })
        }
    }
}
