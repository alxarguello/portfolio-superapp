package com.demo.lib.navigation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Typed intent carried across vertical boundaries.
 *
 * The shell serializes the intent as a base64-encoded JSON string and passes
 * it as a navigation argument. The receiving vertical deserializes and uses
 * it to determine the internal starting screen and any pre-filled data.
 *
 * The intent is opaque to the shell — it never inspects the contents.
 */
@Serializable
sealed class NavigationIntent {
    /** Navigate to SendMoney with an optional pre-filled recipient. */
    @Serializable @SerialName("send_to")
    data class SendTo(val recipient: RecipientHint? = null) : NavigationIntent()

    /** Navigate to Payment with a raw QR code payload. */
    @Serializable @SerialName("pay_with_qr")
    data class PayWithQr(val rawQrPayload: String) : NavigationIntent()

    /** Navigate to Payment for a specific merchant. */
    @Serializable @SerialName("pay_merchant")
    data class PayMerchant(val merchantId: String) : NavigationIntent()

    /** Navigate to Shop product detail. */
    @Serializable @SerialName("open_product")
    data class OpenProduct(val productId: String) : NavigationIntent()

    /** Navigate to Shop cart. */
    @Serializable @SerialName("open_cart")
    data object OpenCart : NavigationIntent()

    /** Navigate to a specific contact profile. */
    @Serializable @SerialName("view_contact")
    data class ViewContact(val contactId: String) : NavigationIntent()

    /** Navigate to the Trading screen for a specific stock symbol. */
    @Serializable @SerialName("open_trading_pair")
    data class OpenTradingPair(val symbol: String) : NavigationIntent()

    /** Navigate to Trading with a pre-selected trade action. */
    @Serializable @SerialName("execute_trade")
    data class ExecuteTrade(val symbol: String, val side: String) : NavigationIntent()

    /** Default: open the vertical's home screen with no pre-filled data. */
    @Serializable @SerialName("none")
    data object None : NavigationIntent()
}
