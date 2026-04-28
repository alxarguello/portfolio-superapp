package com.demo.superapp.di

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.demo.lib.auth.AuthManager
import com.demo.lib.auth.impl.AuthManagerImpl
import com.demo.lib.flags.FeatureFlag
import com.demo.lib.flags.StubFeatureFlag
import com.demo.lib.network.NetworkClient
import com.demo.lib.network.impl.HttpNetworkClient
import com.demo.lib.network.impl.HttpTransport
import com.demo.lib.network.impl.IdempotencyKeyGenerator
import com.demo.lib.observability.CrashReporter
import com.demo.lib.observability.MetricsTracker
import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.impl.AppDatabase
import com.demo.lib.storage.impl.RoomAppDataStore
import com.demo.lib.storage.impl.SeedDataCallback
import com.demo.lib.storage.impl.dao.ContactDao
import com.demo.lib.storage.impl.dao.PendingOperationDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.appPreferences: DataStore<Preferences> by preferencesDataStore(name = "app_preferences")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAuthManager(): AuthManager = AuthManagerImpl()

    @Provides
    @Singleton
    fun provideStubFeatureFlag(): StubFeatureFlag = StubFeatureFlag()

    @Provides
    @Singleton
    fun provideFeatureFlag(stub: StubFeatureFlag): FeatureFlag = stub

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.appPreferences

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        lateinit var database: AppDatabase
        database = Room.databaseBuilder(context, AppDatabase::class.java, "superapp.db")
            .fallbackToDestructiveMigration()
            .addCallback(SeedDataCallback(
                scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO),
                contactDaoProvider = { database.contactDao() },
                productDaoProvider = { database.productDao() },
            ))
            .build()
        return database
    }

    @Provides
    fun providePendingOperationDao(db: AppDatabase): PendingOperationDao =
        db.pendingOperationDao()

    @Provides
    fun provideContactDao(db: AppDatabase): ContactDao =
        db.contactDao()

    @Provides
    fun provideProductDao(db: AppDatabase): com.demo.lib.storage.impl.dao.ProductDao =
        db.productDao()

    @Provides
    @Singleton
    fun provideAppDataStore(dao: PendingOperationDao): AppDataStore =
        RoomAppDataStore(dao)

    @Provides
    @Singleton
    fun provideNetworkClient(
        domainConfig: com.demo.lib.network.DomainConfig,
        authManager: AuthManager,
        transport: HttpTransport,
        idempotencyKeys: IdempotencyKeyGenerator,
    ): NetworkClient = HttpNetworkClient(domainConfig, authManager, transport, idempotencyKeys)

    @Provides
    @Singleton
    fun provideCrashReporter(): CrashReporter = object : CrashReporter {
        override fun setVerticalContext(vertical: String) {
            Log.d("CrashReporter", "vertical=$vertical")
        }
        override fun recordException(throwable: Throwable) {
            Log.e("CrashReporter", "exception", throwable)
        }
        override fun log(message: String) {
            Log.d("CrashReporter", message)
        }
    }

    @Provides
    @Singleton
    fun provideMetricsTracker(): MetricsTracker = object : MetricsTracker {
        override fun track(event: String, tags: Map<String, String>) {
            Log.d("Metrics", "$event $tags")
        }
    }
}
