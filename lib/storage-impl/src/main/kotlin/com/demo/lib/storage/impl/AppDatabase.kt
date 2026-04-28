package com.demo.lib.storage.impl

import androidx.room.Database
import androidx.room.RoomDatabase
import com.demo.lib.storage.impl.dao.ContactDao
import com.demo.lib.storage.impl.dao.PendingOperationDao
import com.demo.lib.storage.impl.dao.ProductDao
import com.demo.lib.storage.impl.entity.ContactEntity
import com.demo.lib.storage.impl.entity.PendingOperationEntity
import com.demo.lib.storage.impl.entity.ProductRoomEntity
import com.demo.lib.storage.impl.entity.TransactionEntity

/**
 * Room database for the SuperApp demo.
 *
 * Registers all entities and provides DAO accessors.
 * In the shell's DI module, this is instantiated with:
 * ```
 * Room.databaseBuilder(context, AppDatabase::class.java, "superapp.db")
 *     .addCallback(SeedDataCallback(...))
 *     .build()
 * ```
 */
@Database(
    entities = [
        PendingOperationEntity::class,
        ProductRoomEntity::class,
        ContactEntity::class,
        TransactionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pendingOperationDao(): PendingOperationDao
    abstract fun productDao(): ProductDao
    abstract fun contactDao(): ContactDao
}
