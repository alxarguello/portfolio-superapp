package com.demo.vertical.shop.di

import com.demo.lib.storage.impl.dao.ProductDao
import com.demo.vertical.shop.usecase.LoadCatalogueUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
object ShopModule {

    @Provides
    @ViewModelScoped
    fun provideLoadCatalogueUseCase(productDao: ProductDao): LoadCatalogueUseCase =
        LoadCatalogueUseCase(productDao)
}
