package com.demo.vertical.contacts

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.demo.lib.storage.impl.dao.ContactDao
import com.demo.lib.storage.impl.entity.ContactEntity
import com.demo.lib.storage.impl.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeContactDao : ContactDao {

    private val contacts = MutableStateFlow<List<ContactEntity>>(emptyList())
    private val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())

    override fun observeAll(): Flow<List<ContactEntity>> =
        contacts.map { it.sortedBy { c -> c.name } }

    override fun observeById(contactId: String): Flow<ContactEntity?> =
        contacts.map { list -> list.find { it.id == contactId } }

    override fun observeRecentTransactions(contactId: String): Flow<List<TransactionEntity>> =
        transactions.map { list ->
            list.filter { it.contactId == contactId }
                .sortedByDescending { it.createdAt }
                .take(3)
        }

    override fun transactionPagingSource(contactId: String): PagingSource<Int, TransactionEntity> {
        return object : PagingSource<Int, TransactionEntity>() {
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, TransactionEntity> {
                val filtered = transactions.value
                    .filter { it.contactId == contactId }
                    .sortedByDescending { it.createdAt }
                val page = params.key ?: 0
                val pageSize = params.loadSize
                val start = page * pageSize
                val end = minOf(start + pageSize, filtered.size)
                val data = if (start < filtered.size) filtered.subList(start, end) else emptyList()
                return LoadResult.Page(
                    data = data,
                    prevKey = if (page > 0) page - 1 else null,
                    nextKey = if (end < filtered.size) page + 1 else null,
                )
            }

            override fun getRefreshKey(state: PagingState<Int, TransactionEntity>): Int? = null
        }
    }

    override suspend fun insertContacts(contacts: List<ContactEntity>) {
        this.contacts.update { current -> current + contacts }
    }

    override suspend fun insertTransactions(transactions: List<TransactionEntity>) {
        this.transactions.update { current -> current + transactions }
    }
}
