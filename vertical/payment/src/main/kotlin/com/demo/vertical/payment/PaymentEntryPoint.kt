package com.demo.vertical.payment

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
import com.demo.vertical.payment.navigation.PaymentRoute
import com.demo.vertical.payment.navigation.PaymentVerticalRouter
import com.demo.vertical.payment.screen.PaymentConfirmScreen
import com.demo.vertical.payment.screen.PaymentHomeScreen
import com.demo.vertical.payment.screen.PaymentReceiptScreen
import com.demo.vertical.payment.screen.QrPayScreen
import com.demo.vertical.payment.screen.UpcomingPaymentsScreen
import com.demo.vertical.payment.viewmodel.PaymentEvent
import com.demo.vertical.payment.viewmodel.PaymentViewModel
import com.demo.vertical.payment.viewmodel.UpcomingPaymentsViewModel

@Composable
fun PaymentEntryPoint(
    sharedNavigator: Navigator,
    intent: NavigationIntent,
) {
    val navController = rememberNavController()
    val router = remember(navController) { PaymentVerticalRouter(navController) }

    val startDestination = remember(intent) {
        when (intent) {
            is NavigationIntent.PayWithQr -> PaymentRoute.QrPay.route
            is NavigationIntent.PayMerchant -> PaymentRoute.MakePayment(intent.merchantId).route
            else -> PaymentRoute.Upcoming.route
        }
    }

    val qrPayload = remember(intent) {
        (intent as? NavigationIntent.PayWithQr)?.rawQrPayload
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(PaymentRoute.Upcoming.route) {
            val viewModel: UpcomingPaymentsViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            UpcomingPaymentsScreen(
                uiState = uiState,
                onPayNow = { payment ->
                    router.goTo(PaymentRoute.MakePayment(payment.merchantId, payment.id))
                },
                onMakePayment = { router.goTo(PaymentRoute.Home) },
            )
        }
        composable(PaymentRoute.Home.route) {
            PaymentHomeScreen(
                onQrPay = { router.goTo(PaymentRoute.QrPay) },
                onBack = { router.back() },
            )
        }
        composable(PaymentRoute.QrPay.route) {
            val viewModel: PaymentViewModel = hiltViewModel()

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is PaymentEvent.NavigateToConfirm -> router.goTo(PaymentRoute.Confirm(event.opKey))
                        is PaymentEvent.NavigateToReceipt -> router.goTo(PaymentRoute.Receipt)
                    }
                }
            }

            QrPayScreen(
                qrPayload = qrPayload,
                onSimulateScan = { viewModel.pay("qr-merchant", "25.00", "QR") },
                onBack = { router.backOrUpcoming() },
            )
        }
        composable(
            PaymentRoute.MakePayment.ROUTE_PATTERN,
            arguments = listOf(
                navArgument("merchantId") { type = NavType.StringType },
                navArgument("paymentId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val merchantId = backStackEntry.arguments?.getString("merchantId") ?: ""
            val paymentId = backStackEntry.arguments?.getString("paymentId")
            val viewModel: PaymentViewModel = hiltViewModel()

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is PaymentEvent.NavigateToConfirm -> router.goTo(PaymentRoute.Confirm(event.opKey))
                        is PaymentEvent.NavigateToReceipt -> router.goTo(PaymentRoute.Receipt)
                    }
                }
            }

            PaymentConfirmScreen(
                opKey = merchantId,
                onConfirm = { viewModel.pay(merchantId, "50.00", "MERCHANT", paymentId) },
                onCancel = { router.backOrUpcoming() },
                title = "Review Payment",
                subtitle = "Review the details below and tap Pay to submit",
                referenceLabel = "Merchant",
                confirmLabel = "Pay $50.00",
            )
        }
        composable(
            PaymentRoute.Confirm.ROUTE_PATTERN,
            arguments = listOf(navArgument("opKey") { type = NavType.StringType }),
        ) { backStackEntry ->
            val opKey = backStackEntry.arguments?.getString("opKey") ?: ""
            PaymentConfirmScreen(
                opKey = opKey,
                onConfirm = { router.goTo(PaymentRoute.Receipt) },
                onCancel = { router.backOrUpcoming() },
            )
        }
        composable(PaymentRoute.Receipt.route) {
            PaymentReceiptScreen(onDone = { router.goToUpcoming() })
        }
    }
}
