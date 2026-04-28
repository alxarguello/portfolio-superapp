package com.demo.vertical.contacts.usecase

import com.demo.lib.storage.ContactItem
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.TransactionSummary
import com.demo.lib.storage.impl.dao.ContactDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal

data class ContactDetailData(
    val contact: ContactItem,
    val recentTransactions: List<TransactionSummary>,
)

class LoadContactDetailUseCase(private val contactDao: ContactDao) {

    fun observe(contactId: String): Flow<ContactDetailData?> =
        combine(
            contactDao.observeById(contactId),
            contactDao.observeRecentTransactions(contactId),
        ) { entity, transactions ->
            entity?.let {
                ContactDetailData(
                    contact = ContactItem(
                        id = it.id,
                        name = it.name,
                        email = it.email,
                        phone = it.phone,
                    ),
                    recentTransactions = transactions.map { tx ->
                        TransactionSummary(
                            id = tx.id,
                            contactId = tx.contactId,
                            amount = BigDecimal(tx.amountCents).movePointLeft(2),
                            type = TransactionSummary.TransactionType.valueOf(tx.type),
                            state = OperationState.valueOf(tx.state),
                            createdAt = tx.createdAt,
                        )
                    },
                )
            }
        }
}
