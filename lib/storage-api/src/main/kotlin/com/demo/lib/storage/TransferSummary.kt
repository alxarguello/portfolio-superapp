package com.demo.lib.storage

import java.math.BigDecimal

/**
 * Summary of a money transfer for display on the SendMoney dashboard.
 *
 * Observed via Flow from Room. The dashboard shows the most recent
 * transfers with their current sync state (Pending/Confirmed/Failed).
 *
 * @property idempotencyKey Unique operation key (UUIDv7).
 * @property recipientName Display name of the transfer recipient.
 * @property recipientEmail Recipient email (used for "quick send" re-triggering).
 * @property amount Transfer amount.
 * @property state Current sync lifecycle state.
 * @property createdAt Epoch milliseconds when the transfer was queued.
 */
data class TransferSummary(
    val idempotencyKey: String,
    val recipientName: String,
    val recipientEmail: String,
    val amount: BigDecimal,
    val state: OperationState,
    val createdAt: Long,
)
