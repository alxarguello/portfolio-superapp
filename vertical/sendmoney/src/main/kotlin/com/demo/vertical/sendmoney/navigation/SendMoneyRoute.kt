package com.demo.vertical.sendmoney.navigation

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class SendMoneyRoute(val route: String) {
    data object Dashboard : SendMoneyRoute("sendmoney/dashboard")
    data object Home : SendMoneyRoute("sendmoney/home")
    data object QrScan : SendMoneyRoute("sendmoney/qrscan")
    data object EmailForm : SendMoneyRoute("sendmoney/email")
    data object SmsForm : SendMoneyRoute("sendmoney/sms")

    /**
     * Confirm route — needs the user-entered details so the screen can show *what*
     * is being confirmed. opKey is the path arg; recipient/amount/method are query
     * args (URL-encoded so emails/phones/`+` survive the round trip).
     */
    data class Confirm(
        val opKey: String,
        val recipient: String = "",
        val amount: String = "",
        val method: String = "",
    ) : SendMoneyRoute(
        "sendmoney/confirm/$opKey" +
            "?recipient=${urlEncode(recipient)}" +
            "&amount=${urlEncode(amount)}" +
            "&method=${urlEncode(method)}",
    ) {
        companion object {
            const val ROUTE_PATTERN =
                "sendmoney/confirm/{opKey}?recipient={recipient}&amount={amount}&method={method}"
        }
    }

    data object History : SendMoneyRoute("sendmoney/history")
    data object Success : SendMoneyRoute("sendmoney/success")

    private companion object {
        fun urlEncode(value: String): String =
            URLEncoder.encode(value, StandardCharsets.UTF_8.name())
    }
}
