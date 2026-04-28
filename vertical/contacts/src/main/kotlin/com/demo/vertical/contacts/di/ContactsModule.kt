package com.demo.vertical.contacts.di

import com.demo.lib.storage.impl.dao.ContactDao
import com.demo.vertical.contacts.usecase.LoadContactDetailUseCase
import com.demo.vertical.contacts.usecase.LoadContactHistoryUseCase
import com.demo.vertical.contacts.usecase.LoadContactsUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
object ContactsModule {

    @Provides
    @ViewModelScoped
    fun provideLoadContactsUseCase(contactDao: ContactDao): LoadContactsUseCase =
        LoadContactsUseCase(contactDao)

    @Provides
    @ViewModelScoped
    fun provideLoadContactDetailUseCase(contactDao: ContactDao): LoadContactDetailUseCase =
        LoadContactDetailUseCase(contactDao)

    @Provides
    @ViewModelScoped
    fun provideLoadContactHistoryUseCase(contactDao: ContactDao): LoadContactHistoryUseCase =
        LoadContactHistoryUseCase(contactDao)
}
