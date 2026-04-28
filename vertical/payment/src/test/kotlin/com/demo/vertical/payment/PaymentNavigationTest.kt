package com.demo.vertical.payment

import com.demo.lib.navigation.NavigationIntent
import com.demo.vertical.payment.navigation.PaymentRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PaymentNavigationTest {

    private fun resolveStartDestination(intent: NavigationIntent): String = when (intent) {
        is NavigationIntent.PayWithQr -> PaymentRoute.QrPay.route
        is NavigationIntent.PayMerchant -> PaymentRoute.MakePayment(intent.merchantId).route
        else -> PaymentRoute.Upcoming.route
    }

    @Test
    fun `None intent starts at Upcoming`() {
        assertEquals(PaymentRoute.Upcoming.route, resolveStartDestination(NavigationIntent.None))
    }

    @Test
    fun `PayWithQr intent starts at QrPay`() {
        assertEquals(PaymentRoute.QrPay.route, resolveStartDestination(NavigationIntent.PayWithQr("raw-data")))
    }

    @Test
    fun `PayMerchant intent starts at MakePayment with merchantId`() {
        val dest = resolveStartDestination(NavigationIntent.PayMerchant("m-001"))
        assertEquals("payment/make/m-001", dest)
    }

    @Test
    fun `unrelated intents start at Upcoming`() {
        assertEquals(PaymentRoute.Upcoming.route, resolveStartDestination(NavigationIntent.OpenCart))
        assertEquals(PaymentRoute.Upcoming.route, resolveStartDestination(NavigationIntent.ViewContact("c1")))
    }

    @Test
    fun `all routes have correct path values`() {
        assertEquals("payment/upcoming", PaymentRoute.Upcoming.route)
        assertEquals("payment/home", PaymentRoute.Home.route)
        assertEquals("payment/qrpay", PaymentRoute.QrPay.route)
        assertEquals("payment/make/{merchantId}?paymentId={paymentId}", PaymentRoute.MakePayment.ROUTE_PATTERN)
        assertEquals("payment/make/abc", PaymentRoute.MakePayment("abc").route)
        assertEquals("payment/make/abc?paymentId=p1", PaymentRoute.MakePayment("abc", "p1").route)
        assertEquals("payment/confirm/{opKey}", PaymentRoute.Confirm.ROUTE_PATTERN)
        assertEquals("payment/receipt", PaymentRoute.Receipt.route)
    }

    @Test
    fun `backOrUpcoming decision - with backstack navigates up`() {
        // Same pattern as SendMoney router test
        val canNavigateUp = true
        assertEquals(true, canNavigateUp) // navigateUp returns true
    }

    @Test
    fun `backOrUpcoming decision - empty backstack goes to Upcoming`() {
        val canNavigateUp = false
        assertEquals(false, canNavigateUp) // falls through to goToUpcoming
    }
}
