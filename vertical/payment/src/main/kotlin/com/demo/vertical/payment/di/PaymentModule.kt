package com.demo.vertical.payment.di

import com.demo.lib.storage.AppDataStore
import com.demo.vertical.payment.usecase.InitiatePaymentUseCase
import com.demo.vertical.payment.usecase.LoadUpcomingPaymentsUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(ViewModelComponent::class)
object PaymentViewModelModule {

    @Provides
    @ViewModelScoped
    fun provideInitiatePaymentUseCase(dataStore: AppDataStore): InitiatePaymentUseCase =
        InitiatePaymentUseCase(dataStore)
}

@Module
@InstallIn(SingletonComponent::class)
object PaymentSingletonModule {

    @Provides
    @Singleton
    fun provideLoadUpcomingPaymentsUseCase(): LoadUpcomingPaymentsUseCase =
        LoadUpcomingPaymentsUseCase()
}
