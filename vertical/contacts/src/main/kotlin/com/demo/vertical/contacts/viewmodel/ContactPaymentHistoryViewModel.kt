package com.demo.vertical.contacts.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.demo.lib.storage.TransactionSummary
import com.demo.vertical.contacts.usecase.LoadContactHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class ContactPaymentHistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    loadContactHistory: LoadContactHistoryUseCase,
) : ViewModel() {

    private val contactId: String = savedStateHandle["contactId"] ?: ""

    val transactions: Flow<PagingData<TransactionSummary>> =
        loadContactHistory.observe(contactId).cachedIn(viewModelScope)
}
