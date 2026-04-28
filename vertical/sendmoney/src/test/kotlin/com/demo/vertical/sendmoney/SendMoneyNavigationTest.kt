package com.demo.vertical.sendmoney

import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.RecipientHint
import com.demo.vertical.sendmoney.navigation.SendMoneyRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Tests for SendMoney vertical navigation logic.
 *
 * Intent → start destination resolution is computed in [SendMoneyEntryPoint]
 * via a `remember(intent)` block. We extract the same logic here to verify
 * all intent variants resolve to the correct start destination.
 *
 * Router navigation (backOrDashboard, goToDashboard) depends on NavController
 * and is verified via instrumented/UI tests. These unit tests cover the
 * decision logic only.
 */
class SendMoneyNavigationTest {

    private fun resolveStartDestination(intent: NavigationIntent): String = when (intent) {
        is NavigationIntent.SendTo -> when (intent.recipient) {
            is RecipientHint.ByEmail -> SendMoneyRoute.EmailForm.route
            is RecipientHint.ByPhone -> SendMoneyRoute.SmsForm.route
            is RecipientHint.ByQrPayload -> SendMoneyRoute.QrScan.route
            else -> SendMoneyRoute.Dashboard.route
        }
        else -> SendMoneyRoute.Dashboard.route
    }

    @Test
    fun `None intent starts at Dashboard`() {
        assertEquals(SendMoneyRoute.Dashboard.route, resolveStartDestination(NavigationIntent.None))
    }

    @Test
    fun `SendTo with ByEmail starts at EmailForm`() {
        val intent = NavigationIntent.SendTo(RecipientHint.ByEmail("alice@demo.com"))
        assertEquals(SendMoneyRoute.EmailForm.route, resolveStartDestination(intent))
    }

    @Test
    fun `SendTo with ByPhone starts at SmsForm`() {
        val intent = NavigationIntent.SendTo(RecipientHint.ByPhone("+15551234567"))
        assertEquals(SendMoneyRoute.SmsForm.route, resolveStartDestination(intent))
    }

    @Test
    fun `SendTo with ByQrPayload starts at QrScan`() {
        val intent = NavigationIntent.SendTo(RecipientHint.ByQrPayload("qr-data"))
        assertEquals(SendMoneyRoute.QrScan.route, resolveStartDestination(intent))
    }

    @Test
    fun `SendTo with null recipient starts at Dashboard`() {
        val intent = NavigationIntent.SendTo(recipient = null)
        assertEquals(SendMoneyRoute.Dashboard.route, resolveStartDestination(intent))
    }

    @Test
    fun `SendTo with ById starts at Dashboard`() {
        val intent = NavigationIntent.SendTo(RecipientHint.ById("user-123"))
        assertEquals(SendMoneyRoute.Dashboard.route, resolveStartDestination(intent))
    }

    @Test
    fun `unrelated intents start at Dashboard`() {
        assertEquals(SendMoneyRoute.Dashboard.route, resolveStartDestination(NavigationIntent.OpenCart))
        assertEquals(SendMoneyRoute.Dashboard.route, resolveStartDestination(NavigationIntent.OpenProduct("p1")))
        assertEquals(SendMoneyRoute.Dashboard.route, resolveStartDestination(NavigationIntent.ViewContact("c1")))
    }
}
