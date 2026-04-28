package com.demo.lib.storage

/**
 * Status of a scheduled or upcoming payment.
 *
 * Used by the Upcoming Payments screen to show status badges
 * and determine action button labels.
 */
enum class PaymentStatus {
    /** Payment is due within the next 48 hours. */
    DUE_SOON,
    /** Payment due date has passed without completion. */
    OVERDUE,
    /** Payment is scheduled for a future date. */
    SCHEDULED,
    /** Payment has been completed. */
    PAID,
}
