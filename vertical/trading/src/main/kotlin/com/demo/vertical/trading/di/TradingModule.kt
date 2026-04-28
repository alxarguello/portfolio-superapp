package com.demo.vertical.trading.di

import com.demo.lib.storage.AppDataStore
import com.demo.vertical.trading.data.TickSimulator
import com.demo.vertical.trading.usecase.ExecuteTradeUseCase
import com.demo.vertical.trading.usecase.LoadPortfolioUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TradingSingletonModule {
    @Provides
    @Singleton
    fun provideTickSimulator(): TickSimulator = TickSimulator()

    @Provides
    @Singleton
    fun provideLoadPortfolioUseCase(tickSimulator: TickSimulator): LoadPortfolioUseCase =
        LoadPortfolioUseCase(tickSimulator)
}

@Module
@InstallIn(ViewModelComponent::class)
object TradingViewModelModule {
    @Provides
    @ViewModelScoped
    fun provideExecuteTradeUseCase(dataStore: AppDataStore): ExecuteTradeUseCase =
        ExecuteTradeUseCase(dataStore)
}
