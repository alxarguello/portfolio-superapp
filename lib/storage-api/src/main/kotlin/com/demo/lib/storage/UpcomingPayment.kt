package com.demo.lib.storage

import java.math.BigDecimal

/**
 * A scheduled or recurring payment shown on the Payment vertical's
 * Upcoming Payments dashboard.
 *
 * The dashboard filters to payments due within ~2 days and displays
 * them as Material 3 cards with "Pay Now" actions.
 *
 * @property id Unique payment identifier.
 * @property merchantId Merchant identifier (used for NavigationIntent.PayMerchant).
 * @property merchantName Display name of the merchant.
 * @property amount Payment amount.
 * @property dueDate Epoch milliseconds when the payment is due.
 * @property status Current payment lifecycle status.
 */
data class UpcomingPayment(
    val id: String,
    val merchantId: String,
    val merchantName: String,
    val amount: BigDecimal,
    val dueDate: Long,
    val status: PaymentStatus,
)
