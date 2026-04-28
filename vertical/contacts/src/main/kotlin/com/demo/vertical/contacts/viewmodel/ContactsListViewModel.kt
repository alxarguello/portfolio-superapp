package com.demo.vertical.contacts.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.storage.ContactItem
import com.demo.vertical.contacts.usecase.LoadContactsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface ContactsListUiState {
    data object Loading : ContactsListUiState
    data class Ready(
        val contacts: List<ContactItem>,
        val searchQuery: String,
    ) : ContactsListUiState
    data class Error(val message: String) : ContactsListUiState
}

@HiltViewModel
class ContactsListViewModel @Inject constructor(
    private val loadContacts: LoadContactsUseCase,
) : ViewModel() {

    val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<ContactsListUiState> = combine(
        loadContacts.observe(),
        searchQuery,
    ) { contacts, query ->
        val filtered = if (query.isBlank()) {
            contacts
        } else {
            contacts.filter { it.name.contains(query, ignoreCase = true) }
        }
        ContactsListUiState.Ready(contacts = filtered, searchQuery = query) as ContactsListUiState
    }
        .catch { emit(ContactsListUiState.Error(it.message ?: "Unknown error")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContactsListUiState.Loading)

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }
}
