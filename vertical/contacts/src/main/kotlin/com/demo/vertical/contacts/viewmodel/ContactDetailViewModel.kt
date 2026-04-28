package com.demo.vertical.contacts.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.storage.ContactItem
import com.demo.lib.storage.TransactionSummary
import com.demo.vertical.contacts.usecase.LoadContactDetailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface ContactDetailUiState {
    data object Loading : ContactDetailUiState
    data class Ready(
        val contact: ContactItem,
        val recentTransactions: List<TransactionSummary>,
    ) : ContactDetailUiState
    data class Error(val message: String) : ContactDetailUiState
}

@HiltViewModel
class ContactDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val loadContactDetail: LoadContactDetailUseCase,
) : ViewModel() {

    private val contactId: String = savedStateHandle["contactId"] ?: ""

    val uiState: StateFlow<ContactDetailUiState> = loadContactDetail.observe(contactId)
        .map<_, ContactDetailUiState> { data ->
            if (data != null) {
                ContactDetailUiState.Ready(
                    contact = data.contact,
                    recentTransactions = data.recentTransactions,
                )
            } else {
                ContactDetailUiState.Error("Contact not found")
            }
        }
        .catch { emit(ContactDetailUiState.Error(it.message ?: "Unknown error")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContactDetailUiState.Loading)
}
