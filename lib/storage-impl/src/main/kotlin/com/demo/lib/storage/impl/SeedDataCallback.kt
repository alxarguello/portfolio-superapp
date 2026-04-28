package com.demo.lib.storage.impl

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.demo.lib.storage.impl.dao.ContactDao
import com.demo.lib.storage.impl.dao.ProductDao
import com.demo.lib.storage.impl.entity.ContactEntity
import com.demo.lib.storage.impl.entity.ProductRoomEntity
import com.demo.lib.storage.impl.entity.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class SeedDataCallback(
    private val scope: CoroutineScope,
    private val contactDaoProvider: () -> ContactDao,
    private val productDaoProvider: () -> ProductDao,
) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        scope.launch {
            val contactDao = contactDaoProvider()
            contactDao.insertContacts(SEED_CONTACTS)
            contactDao.insertTransactions(SEED_TRANSACTIONS)
            productDaoProvider().insertAll(SEED_PRODUCTS)
        }
    }

    companion object {
        val SEED_CONTACTS = listOf(
            ContactEntity("c1", "Alice Johnson", "alice@demo.com", "+1-555-0101"),
            ContactEntity("c2", "Bob Smith", "bob@demo.com", "+1-555-0102"),
            ContactEntity("c3", "Carol Williams", "carol@demo.com", "+1-555-0103"),
            ContactEntity("c4", "David Brown", "david@demo.com", "+1-555-0104"),
            ContactEntity("c5", "Elena Garcia", "elena@demo.com", "+1-555-0105"),
            ContactEntity("c6", "Frank Lee", "frank@demo.com", "+1-555-0106"),
            ContactEntity("c7", "Grace Kim", "grace@demo.com", "+1-555-0107"),
            ContactEntity("c8", "Henry Davis", "henry@demo.com", "+1-555-0108"),
            ContactEntity("c9", "Isabel Martinez", "isabel@demo.com", "+1-555-0109"),
            ContactEntity("c10", "James Wilson", "james@demo.com", "+1-555-0110"),
        )

        private val now = System.currentTimeMillis()

        val SEED_TRANSACTIONS = listOf(
            TransactionEntity("t1", "c1", 5000, "SENT", "CONFIRMED", now - 86_400_000 * 1),
            TransactionEntity("t2", "c1", 2500, "RECEIVED", "CONFIRMED", now - 86_400_000 * 3),
            TransactionEntity("t3", "c1", 7500, "SENT", "CONFIRMED", now - 86_400_000 * 7),
            TransactionEntity("t4", "c2", 15000, "SENT", "CONFIRMED", now - 86_400_000 * 2),
            TransactionEntity("t5", "c2", 3000, "RECEIVED", "CONFIRMED", now - 86_400_000 * 5),
            TransactionEntity("t6", "c2", 10000, "SENT", "PENDING", now - 86_400_000 * 1),
            TransactionEntity("t7", "c3", 4200, "RECEIVED", "CONFIRMED", now - 86_400_000 * 4),
            TransactionEntity("t8", "c3", 8800, "SENT", "CONFIRMED", now - 86_400_000 * 6),
            TransactionEntity("t9", "c3", 1200, "RECEIVED", "FAILED", now - 86_400_000 * 10),
            TransactionEntity("t10", "c4", 6000, "SENT", "CONFIRMED", now - 86_400_000 * 1),
            TransactionEntity("t11", "c4", 3500, "RECEIVED", "CONFIRMED", now - 86_400_000 * 8),
            TransactionEntity("t12", "c5", 9900, "SENT", "CONFIRMED", now - 86_400_000 * 2),
            TransactionEntity("t13", "c5", 2200, "RECEIVED", "PENDING", now - 86_400_000 * 1),
            TransactionEntity("t14", "c5", 4400, "SENT", "CONFIRMED", now - 86_400_000 * 12),
            TransactionEntity("t15", "c6", 7700, "RECEIVED", "CONFIRMED", now - 86_400_000 * 3),
            TransactionEntity("t16", "c6", 1100, "SENT", "FAILED", now - 86_400_000 * 9),
            TransactionEntity("t17", "c7", 5500, "SENT", "CONFIRMED", now - 86_400_000 * 5),
            TransactionEntity("t18", "c7", 3300, "RECEIVED", "CONFIRMED", now - 86_400_000 * 11),
            TransactionEntity("t19", "c8", 8000, "SENT", "CONFIRMED", now - 86_400_000 * 2),
            TransactionEntity("t20", "c8", 6600, "RECEIVED", "PENDING", now - 86_400_000 * 1),
            TransactionEntity("t21", "c9", 4500, "SENT", "CONFIRMED", now - 86_400_000 * 4),
            TransactionEntity("t22", "c9", 2800, "RECEIVED", "CONFIRMED", now - 86_400_000 * 7),
            TransactionEntity("t23", "c9", 9200, "SENT", "CONFIRMED", now - 86_400_000 * 14),
            TransactionEntity("t24", "c10", 1500, "RECEIVED", "CONFIRMED", now - 86_400_000 * 3),
            TransactionEntity("t25", "c10", 7200, "SENT", "CONFIRMED", now - 86_400_000 * 6),
            TransactionEntity("t26", "c1", 3800, "SENT", "PENDING", now - 3_600_000),
            TransactionEntity("t27", "c3", 5100, "SENT", "CONFIRMED", now - 86_400_000 * 15),
            TransactionEntity("t28", "c5", 6300, "RECEIVED", "CONFIRMED", now - 86_400_000 * 20),
            TransactionEntity("t29", "c7", 2100, "SENT", "CONFIRMED", now - 86_400_000 * 18),
            TransactionEntity("t30", "c10", 4800, "RECEIVED", "FAILED", now - 86_400_000 * 13),
        )

        val SEED_PRODUCTS: List<ProductRoomEntity> = buildList {
            val categories = listOf("electronics", "apparel", "home", "books", "sports")
            repeat(50) { i ->
                val category = categories[i % categories.size]
                val priceCents = 999L + (i * 137L) % 9_001L
                add(
                    ProductRoomEntity(
                        id = "p${i + 1}",
                        name = "${category.replaceFirstChar { it.uppercase() }} Item ${i + 1}",
                        description = "Stub product #${i + 1} in $category for the Shop demo.",
                        priceInCents = priceCents,
                        category = category,
                        imageUrl = "https://demo.invalid/products/${i + 1}.jpg",
                        rank = 50 - i,
                    )
                )
            }
        }
    }
}
