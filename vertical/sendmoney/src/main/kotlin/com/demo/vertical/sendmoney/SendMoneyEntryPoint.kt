package com.demo.vertical.sendmoney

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
import com.demo.lib.navigation.AppRoute
import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.Navigator
import com.demo.lib.navigation.RecipientHint
import com.demo.lib.rnbridge.ReactNativeScreen
import com.demo.vertical.sendmoney.navigation.SendMoneyRoute
import com.demo.vertical.sendmoney.navigation.SendMoneyVerticalRouter
import com.demo.vertical.sendmoney.screen.EmailSendScreen
import com.demo.vertical.sendmoney.screen.QrScanScreen
import com.demo.vertical.sendmoney.screen.SendMoneyConfirmScreen
import com.demo.vertical.sendmoney.screen.SendMoneyDashboardScreen
import com.demo.vertical.sendmoney.screen.SendMoneyHomeScreen
import com.demo.vertical.sendmoney.screen.SendMoneySuccessScreen
import com.demo.vertical.sendmoney.screen.SmsSendScreen
import com.demo.vertical.sendmoney.viewmodel.SendMoneyDashboardViewModel
import com.demo.vertical.sendmoney.viewmodel.SendMoneyEvent
import com.demo.vertical.sendmoney.viewmodel.SendMoneyUiState
import com.demo.vertical.sendmoney.viewmodel.SendMoneyViewModel

@Composable
fun SendMoneyEntryPoint(
    sharedNavigator: Navigator,
    intent: NavigationIntent,
) {
    val navController = rememberNavController()
    val router = remember(navController) { SendMoneyVerticalRouter(navController) }

    val startDestination = remember(intent) {
        when (intent) {
            is NavigationIntent.SendTo -> when (intent.recipient) {
                is RecipientHint.ByEmail -> SendMoneyRoute.EmailForm.route
                is RecipientHint.ByPhone -> SendMoneyRoute.SmsForm.route
                is RecipientHint.ByQrPayload -> SendMoneyRoute.QrScan.route
                else -> SendMoneyRoute.Dashboard.route
            }
            else -> SendMoneyRoute.Dashboard.route
        }
    }

    // Pre-fill data from intent
    val prefilledEmail = remember(intent) {
        (intent as? NavigationIntent.SendTo)?.recipient?.let { (it as? RecipientHint.ByEmail)?.email } ?: ""
    }
    val prefilledPhone = remember(intent) {
        (intent as? NavigationIntent.SendTo)?.recipient?.let { (it as? RecipientHint.ByPhone)?.phone } ?: ""
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(SendMoneyRoute.Dashboard.route) {
            val viewModel: SendMoneyDashboardViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SendMoneyDashboardScreen(
                uiState = uiState,
                onSendMoney = { router.goTo(SendMoneyRoute.Home) },
                onViewHistory = { router.goTo(SendMoneyRoute.History) },
                onQuickSend = { contact ->
                    sharedNavigator.navigateTo(
                        AppRoute.SendMoney,
                        NavigationIntent.SendTo(RecipientHint.ByEmail(contact.email)),
                    )
                },
            )
        }
        composable(SendMoneyRoute.Home.route) {
            SendMoneyHomeScreen(
                onQrScan = { router.goTo(SendMoneyRoute.QrScan) },
                onEmailSend = { router.goTo(SendMoneyRoute.EmailForm) },
                onSmsSend = { router.goTo(SendMoneyRoute.SmsForm) },
                onViewContacts = { sharedNavigator.navigateTo(AppRoute.Contacts) },
            )
        }
        composable(SendMoneyRoute.QrScan.route) {
            QrScanScreen(
                onSimulateScan = { router.goTo(SendMoneyRoute.EmailForm) },
                onBack = { router.back() },
            )
        }
        composable(SendMoneyRoute.EmailForm.route) {
            val viewModel: SendMoneyViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is SendMoneyEvent.NavigateToConfirm -> router.goTo(
                            SendMoneyRoute.Confirm(event.opKey, event.recipient, event.amount, event.method),
                        )
                        is SendMoneyEvent.NavigateToSuccess -> router.goTo(SendMoneyRoute.Success)
                    }
                }
            }

            EmailSendScreen(
                initialEmail = prefilledEmail.ifEmpty { viewModel.recipientEmail },
                initialAmount = viewModel.amount,
                isLoading = uiState is SendMoneyUiState.Loading,
                onSend = { email, amount -> viewModel.send(email, amount, "EMAIL") },
                onEmailChanged = { viewModel.recipientEmail = it },
                onAmountChanged = { viewModel.amount = it },
                onBack = { router.backOrDashboard() },
            )
        }
        composable(SendMoneyRoute.SmsForm.route) {
            val viewModel: SendMoneyViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is SendMoneyEvent.NavigateToConfirm -> router.goTo(
                            SendMoneyRoute.Confirm(event.opKey, event.recipient, event.amount, event.method),
                        )
                        is SendMoneyEvent.NavigateToSuccess -> router.goTo(SendMoneyRoute.Success)
                    }
                }
            }

            SmsSendScreen(
                initialPhone = prefilledPhone.ifEmpty { viewModel.recipientPhone },
                initialAmount = viewModel.amount,
                isLoading = uiState is SendMoneyUiState.Loading,
                onSend = { phone, amount -> viewModel.send(phone, amount, "SMS") },
                onPhoneChanged = { viewModel.recipientPhone = it },
                onAmountChanged = { viewModel.amount = it },
                onBack = { router.backOrDashboard() },
            )
        }
        composable(
            SendMoneyRoute.Confirm.ROUTE_PATTERN,
            arguments = listOf(
                navArgument("opKey") { type = NavType.StringType },
                navArgument("recipient") { type = NavType.StringType; defaultValue = "" },
                navArgument("amount") { type = NavType.StringType; defaultValue = "" },
                navArgument("method") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { backStackEntry ->
            val opKey = backStackEntry.arguments?.getString("opKey") ?: ""
            val recipient = backStackEntry.arguments?.getString("recipient").orEmpty()
            val amount = backStackEntry.arguments?.getString("amount").orEmpty()
            val method = backStackEntry.arguments?.getString("method").orEmpty()
            // Native confirmation screen — replaced by RN ConfirmationScreen in Phase 11
            SendMoneyConfirmScreen(
                opKey = opKey,
                recipient = recipient,
                amount = amount,
                method = method,
                onConfirm = { router.goTo(SendMoneyRoute.Success) },
                onCancel = { router.backOrDashboard() },
            )
        }
        composable(SendMoneyRoute.History.route) {
            ReactNativeScreen(bundleId = "sendmoney", screenName = "HistoryScreen")
        }
        composable(SendMoneyRoute.Success.route) {
            SendMoneySuccessScreen(
                onDone = { router.goToDashboard() },
            )
        }
    }
}
