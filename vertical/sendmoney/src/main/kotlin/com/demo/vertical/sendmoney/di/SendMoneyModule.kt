package com.demo.vertical.sendmoney.di

import com.demo.lib.storage.AppDataStore
import com.demo.vertical.sendmoney.usecase.LoadDashboardUseCase
import com.demo.vertical.sendmoney.usecase.SendMoneyUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
object SendMoneyModule {

    @Provides
    @ViewModelScoped
    fun provideSendMoneyUseCase(dataStore: AppDataStore): SendMoneyUseCase =
        SendMoneyUseCase(dataStore)

    @Provides
    @ViewModelScoped
    fun provideLoadDashboardUseCase(dataStore: AppDataStore): LoadDashboardUseCase =
        LoadDashboardUseCase(dataStore)
}
