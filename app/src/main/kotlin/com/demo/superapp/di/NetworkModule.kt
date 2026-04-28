package com.demo.superapp.di

import com.demo.lib.network.DomainConfig
import com.demo.lib.network.DomainConfig.VerticalDomain
import com.demo.lib.network.impl.HttpTransport
import com.demo.lib.network.impl.IdempotencyKeyGenerator
import com.demo.lib.network.impl.KtorHttpTransport
import com.demo.lib.network.impl.UuidV7IdempotencyKeyGenerator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideDomainConfig(): DomainConfig = DomainConfig(
        scheme = "https",
        domains = mapOf(
            VerticalDomain.SENDMONEY to "https://api.demo.com",
            VerticalDomain.PAYMENT to "https://api.demo.com",
            VerticalDomain.SHOP to "https://api.demo.com",
            VerticalDomain.CONTACTS to "https://api.demo.com",
            VerticalDomain.TRADING to "https://api.demo.com",
            VerticalDomain.AUTH to "https://auth.demo.com",
            VerticalDomain.OBSERVABILITY to "https://obs.demo.com",
        ),
        fallbackDomain = "https://api.demo.com",
    )

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            })
        }
        install(Logging) {
            level = LogLevel.INFO
        }
        // HttpNetworkClient surfaces non-2xx as Result.success with the status
        // code preserved -- it does not treat them as exceptions.
        expectSuccess = false
    }

    @Provides
    @Singleton
    fun provideHttpTransport(client: HttpClient): HttpTransport = KtorHttpTransport(client)

    @Provides
    @Singleton
    fun provideIdempotencyKeyGenerator(): IdempotencyKeyGenerator = UuidV7IdempotencyKeyGenerator()
}
