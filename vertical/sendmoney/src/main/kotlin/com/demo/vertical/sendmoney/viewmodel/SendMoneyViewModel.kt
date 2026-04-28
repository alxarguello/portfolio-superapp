package com.demo.vertical.sendmoney.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.storage.AppDataStore
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.SyncStatus
import com.demo.vertical.sendmoney.usecase.SendMoneyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SendMoneyUiState {
    data object Idle : SendMoneyUiState
    data object Loading : SendMoneyUiState
    data class Pending(val idempotencyKey: String) : SendMoneyUiState
    data object Success : SendMoneyUiState
    data class Error(val message: String) : SendMoneyUiState
}

sealed interface SendMoneyEvent {
    data class NavigateToConfirm(
        val opKey: String,
        val recipient: String,
        val amount: String,
        val method: String,
    ) : SendMoneyEvent
    data object NavigateToSuccess : SendMoneyEvent
}

@HiltViewModel
class SendMoneyViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val sendMoneyUseCase: SendMoneyUseCase,
    dataStore: AppDataStore,
) : ViewModel() {

    var recipientEmail: String
        get() = savedState["recipientEmail"] ?: ""
        set(value) { savedState["recipientEmail"] = value }

    var recipientPhone: String
        get() = savedState["recipientPhone"] ?: ""
        set(value) { savedState["recipientPhone"] = value }

    var amount: String
        get() = savedState["amount"] ?: ""
        set(value) { savedState["amount"] = value }

    private val _uiState = MutableStateFlow<SendMoneyUiState>(SendMoneyUiState.Idle)
    val uiState: StateFlow<SendMoneyUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SendMoneyEvent>()
    val events: SharedFlow<SendMoneyEvent> = _events.asSharedFlow()

    val syncStatus: StateFlow<SyncStatus> = dataStore.observeSyncStatus()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncStatus(0, null, false))

    /** The idempotency key of the current pending operation, if any. */
    private var pendingKey: String? = null

    fun send(recipient: String, amount: String, method: String) {
        viewModelScope.launch {
            _uiState.value = SendMoneyUiState.Loading
            try {
                val (key, _) = sendMoneyUseCase.execute(recipient, amount, method)
                pendingKey = key
                _uiState.value = SendMoneyUiState.Pending(key)
                _events.emit(SendMoneyEvent.NavigateToConfirm(key, recipient, amount, method))
            } catch (e: Exception) {
                _uiState.value = SendMoneyUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    /** Called by the UI when the operation state changes (observed via Room Flow). */
    fun onOperationStateChanged(state: OperationState) {
        when (state) {
            OperationState.CONFIRMED -> {
                _uiState.value = SendMoneyUiState.Success
                viewModelScope.launch { _events.emit(SendMoneyEvent.NavigateToSuccess) }
            }
            OperationState.FAILED -> {
                _uiState.value = SendMoneyUiState.Error("Transfer failed")
            }
            else -> { /* PENDING, SYNCING — stay in current state */ }
        }
    }

    fun resetState() {
        _uiState.value = SendMoneyUiState.Idle
        pendingKey = null
    }
}
