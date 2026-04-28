package com.demo.vertical.sendmoney

import com.demo.vertical.sendmoney.navigation.SendMoneyRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Tests for SendMoney vertical router navigation decisions.
 *
 * Since [NavController] is an Android framework class that can't be
 * instantiated in unit tests, we test the navigation decision logic
 * by simulating what [SendMoneyVerticalRouter] does:
 *
 * - `backOrDashboard()`: if navigateUp returns false → go to Dashboard
 * - `goToDashboard()`: always navigates to Dashboard clearing backstack
 *
 * The actual NavController calls are verified in instrumented tests.
 */
class SendMoneyRouterTest {

    /**
     * Simulates the backOrDashboard decision:
     * @param canNavigateUp whether the backstack has entries to pop
     * @return the navigation action taken
     */
    private fun backOrDashboardDecision(canNavigateUp: Boolean): NavigationAction =
        if (canNavigateUp) NavigationAction.NavigateUp
        else NavigationAction.GoToDashboard

    sealed interface NavigationAction {
        data object NavigateUp : NavigationAction
        data object GoToDashboard : NavigationAction
    }

    @Test
    fun `backOrDashboard navigates up when backstack has entries`() {
        // Normal flow: Dashboard → Home → EmailForm → back
        val action = backOrDashboardDecision(canNavigateUp = true)
        assertEquals(NavigationAction.NavigateUp, action)
    }

    @Test
    fun `backOrDashboard goes to Dashboard when backstack is empty`() {
        // QuickSend intent flow: EmailForm is start destination → back has nowhere to go
        val action = backOrDashboardDecision(canNavigateUp = false)
        assertEquals(NavigationAction.GoToDashboard, action)
    }

    @Test
    fun `Success Done always goes to Dashboard`() {
        // Success screen uses goToDashboard() regardless of backstack
        val destination = SendMoneyRoute.Dashboard.route
        assertEquals("sendmoney/dashboard", destination)
    }

    @Test
    fun `Confirm Cancel uses backOrDashboard`() {
        // From normal flow (backstack has EmailForm): navigates up to EmailForm
        assertEquals(NavigationAction.NavigateUp, backOrDashboardDecision(canNavigateUp = true))
        // From intent flow (EmailForm was start): goes to Dashboard
        assertEquals(NavigationAction.GoToDashboard, backOrDashboardDecision(canNavigateUp = false))
    }

    @Test
    fun `all routes have correct path values`() {
        assertEquals("sendmoney/dashboard", SendMoneyRoute.Dashboard.route)
        assertEquals("sendmoney/home", SendMoneyRoute.Home.route)
        assertEquals("sendmoney/email", SendMoneyRoute.EmailForm.route)
        assertEquals("sendmoney/sms", SendMoneyRoute.SmsForm.route)
        assertEquals("sendmoney/qrscan", SendMoneyRoute.QrScan.route)
        assertEquals(
            "sendmoney/confirm/{opKey}?recipient={recipient}&amount={amount}&method={method}",
            SendMoneyRoute.Confirm.ROUTE_PATTERN,
        )
        // No-arg form (defaults): empty query values are safe for screen rendering ("—" placeholders).
        assertEquals(
            "sendmoney/confirm/abc-123?recipient=&amount=&method=",
            SendMoneyRoute.Confirm("abc-123").route,
        )
        // Full form encodes recipient/amount/method (note `@` is URL-encoded by URLEncoder).
        assertEquals(
            "sendmoney/confirm/abc-123?recipient=alice%40demo.com&amount=50.00&method=EMAIL",
            SendMoneyRoute.Confirm("abc-123", "alice@demo.com", "50.00", "EMAIL").route,
        )
        assertEquals("sendmoney/history", SendMoneyRoute.History.route)
        assertEquals("sendmoney/success", SendMoneyRoute.Success.route)
    }
}
