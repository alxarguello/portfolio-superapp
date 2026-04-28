package com.demo.lib.storage.impl.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = ContactEntity::class,
            parentColumns = ["id"],
            childColumns = ["contactId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("contactId")],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val contactId: String,
    val amountCents: Long,
    val type: String,
    val state: String,
    val createdAt: Long,
)
