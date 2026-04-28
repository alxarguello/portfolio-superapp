package com.demo.vertical.payment.navigation

sealed class PaymentRoute(val route: String) {
    data object Upcoming : PaymentRoute("payment/upcoming")
    data object Home : PaymentRoute("payment/home")
    data object QrPay : PaymentRoute("payment/qrpay")
    data class MakePayment(val merchantId: String, val paymentId: String? = null) : PaymentRoute(
        "payment/make/$merchantId" + (paymentId?.let { "?paymentId=$it" } ?: ""),
    ) {
        companion object {
            const val ROUTE_PATTERN = "payment/make/{merchantId}?paymentId={paymentId}"
        }
    }
    data class Confirm(val opKey: String) : PaymentRoute("payment/confirm/$opKey") {
        companion object {
            const val ROUTE_PATTERN = "payment/confirm/{opKey}"
        }
    }
    data object Receipt : PaymentRoute("payment/receipt")
}
