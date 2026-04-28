package com.demo.lib.storage.impl.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.demo.lib.storage.impl.entity.ContactEntity
import com.demo.lib.storage.impl.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {

    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE id = :contactId")
    fun observeById(contactId: String): Flow<ContactEntity?>

    @Query("SELECT * FROM transactions WHERE contactId = :contactId ORDER BY createdAt DESC LIMIT 3")
    fun observeRecentTransactions(contactId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE contactId = :contactId ORDER BY createdAt DESC")
    fun transactionPagingSource(contactId: String): PagingSource<Int, TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<ContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)
}
