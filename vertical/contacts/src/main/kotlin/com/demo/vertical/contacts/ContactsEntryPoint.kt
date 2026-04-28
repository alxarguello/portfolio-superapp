package com.demo.vertical.contacts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.paging.compose.collectAsLazyPagingItems
import com.demo.lib.navigation.AppRoute
import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.Navigator
import com.demo.lib.navigation.RecipientHint
import com.demo.vertical.contacts.navigation.ContactsRoute
import com.demo.vertical.contacts.navigation.ContactsVerticalRouter
import com.demo.vertical.contacts.screen.ContactDetailScreen
import com.demo.vertical.contacts.screen.ContactPaymentHistoryScreen
import com.demo.vertical.contacts.screen.ContactsListScreen
import com.demo.vertical.contacts.viewmodel.ContactDetailViewModel
import com.demo.vertical.contacts.viewmodel.ContactPaymentHistoryViewModel
import com.demo.vertical.contacts.viewmodel.ContactsListViewModel

@Composable
fun ContactsEntryPoint(
    sharedNavigator: Navigator,
    intent: NavigationIntent,
) {
    val navController = rememberNavController()
    val router = remember(navController) { ContactsVerticalRouter(navController) }

    val startDestination = remember(intent) {
        when (intent) {
            is NavigationIntent.ViewContact -> ContactsRoute.Detail(intent.contactId).route
            else -> ContactsRoute.List.route
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(ContactsRoute.List.route) {
            val viewModel: ContactsListViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

            ContactsListScreen(
                uiState = uiState,
                searchQuery = searchQuery,
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onContactClick = { contactId -> router.goTo(ContactsRoute.Detail(contactId)) },
            )
        }
        composable(
            ContactsRoute.Detail.ROUTE_PATTERN,
            arguments = listOf(navArgument("contactId") { type = NavType.StringType }),
        ) {
            val viewModel: ContactDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            ContactDetailScreen(
                uiState = uiState,
                onSendMoney = { contact ->
                    sharedNavigator.navigateTo(
                        AppRoute.SendMoney,
                        NavigationIntent.SendTo(RecipientHint.ByEmail(contact.email)),
                    )
                },
                onRequestPayment = { contact ->
                    sharedNavigator.navigateTo(
                        AppRoute.Payment,
                        NavigationIntent.PayMerchant(contact.id),
                    )
                },
                onViewAllTransactions = { contactId ->
                    router.goTo(ContactsRoute.PaymentHistory(contactId))
                },
                onBack = { router.back() },
            )
        }
        composable(
            ContactsRoute.PaymentHistory.ROUTE_PATTERN,
            arguments = listOf(navArgument("contactId") { type = NavType.StringType }),
        ) {
            val viewModel: ContactPaymentHistoryViewModel = hiltViewModel()
            val transactions = viewModel.transactions.collectAsLazyPagingItems()

            ContactPaymentHistoryScreen(
                transactions = transactions,
                onBack = { router.back() },
            )
        }
    }
}
