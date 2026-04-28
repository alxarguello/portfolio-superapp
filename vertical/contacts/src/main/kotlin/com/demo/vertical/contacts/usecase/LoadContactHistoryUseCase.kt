package com.demo.vertical.contacts.usecase

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.TransactionSummary
import com.demo.lib.storage.impl.dao.ContactDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

class LoadContactHistoryUseCase(private val contactDao: ContactDao) {

    fun observe(contactId: String): Flow<PagingData<TransactionSummary>> =
        Pager(
            config = PagingConfig(pageSize = 20, enablePlaceholders = false),
            pagingSourceFactory = { contactDao.transactionPagingSource(contactId) },
        ).flow.map { pagingData ->
            pagingData.map { tx ->
                TransactionSummary(
                    id = tx.id,
                    contactId = tx.contactId,
                    amount = BigDecimal(tx.amountCents).movePointLeft(2),
                    type = TransactionSummary.TransactionType.valueOf(tx.type),
                    state = OperationState.valueOf(tx.state),
                    createdAt = tx.createdAt,
                )
            }
        }
}
