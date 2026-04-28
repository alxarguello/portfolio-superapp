package com.demo.vertical.payment.usecase

import com.demo.lib.storage.PaymentStatus
import com.demo.lib.storage.UpcomingPayment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import javax.inject.Inject

class LoadUpcomingPaymentsUseCase @Inject constructor() {

    private val payments = MutableStateFlow(createSeedPayments())

    fun observe(now: Long = System.currentTimeMillis()): Flow<List<UpcomingPayment>> =
        payments.map { list ->
            list.map { it.withUpdatedStatus(now) }
                .filter { it.status != PaymentStatus.PAID }
                .sortedBy { it.dueDate }
        }

    fun markPaid(paymentId: String) {
        payments.value = payments.value.map {
            if (it.id == paymentId) it.copy(status = PaymentStatus.PAID) else it
        }
    }

    /** Expose all payments for testing. */
    fun allPayments(): List<UpcomingPayment> = payments.value

    companion object {
        private const val HOUR_MS = 3_600_000L
        private const val DAY_MS = 24 * HOUR_MS

        private fun createSeedPayments(): List<UpcomingPayment> {
            val now = System.currentTimeMillis()
            return listOf(
                UpcomingPayment("p1", "m1", "Electric Company", BigDecimal("89.50"), now + 6 * HOUR_MS, PaymentStatus.DUE_SOON),
                UpcomingPayment("p2", "m2", "Internet Provider", BigDecimal("59.99"), now + 30 * HOUR_MS, PaymentStatus.DUE_SOON),
                UpcomingPayment("p3", "m3", "Water Utility", BigDecimal("42.00"), now + 2 * DAY_MS, PaymentStatus.SCHEDULED),
                UpcomingPayment("p4", "m4", "Phone Plan", BigDecimal("75.00"), now + 7 * DAY_MS, PaymentStatus.SCHEDULED),
                UpcomingPayment("p5", "m5", "Insurance", BigDecimal("120.00"), now - DAY_MS, PaymentStatus.OVERDUE),
            )
        }

        fun UpcomingPayment.withUpdatedStatus(now: Long): UpcomingPayment {
            if (status == PaymentStatus.PAID) return this
            val newStatus = when {
                dueDate < now -> PaymentStatus.OVERDUE
                dueDate - now < 48 * HOUR_MS -> PaymentStatus.DUE_SOON
                else -> PaymentStatus.SCHEDULED
            }
            return if (newStatus != status) copy(status = newStatus) else this
        }
    }
}
