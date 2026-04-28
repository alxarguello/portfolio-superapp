package com.demo.lib.storage

import java.math.BigDecimal

/**
 * Summary of a transaction between the user and a specific contact.
 *
 * Displayed in the contact detail's payment history section (paginated).
 *
 * @property id Unique transaction identifier.
 * @property contactId The contact involved in this transaction.
 * @property amount Transaction amount.
 * @property type Whether this was a send or receive operation.
 * @property state Current sync lifecycle state.
 * @property createdAt Epoch milliseconds when the transaction occurred.
 */
data class TransactionSummary(
    val id: String,
    val contactId: String,
    val amount: BigDecimal,
    val type: TransactionType,
    val state: OperationState,
    val createdAt: Long,
) {
    enum class TransactionType {
        SENT,
        RECEIVED,
    }
}
