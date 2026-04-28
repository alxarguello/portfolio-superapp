package com.demo.vertical.payment.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.storage.OperationState
import com.demo.vertical.payment.usecase.InitiatePaymentUseCase
import com.demo.vertical.payment.usecase.LoadUpcomingPaymentsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PaymentUiState {
    data object Idle : PaymentUiState
    data object Loading : PaymentUiState
    data class Pending(val idempotencyKey: String) : PaymentUiState
    data object Success : PaymentUiState
    data class Error(val message: String) : PaymentUiState
}

sealed interface PaymentEvent {
    data class NavigateToConfirm(val opKey: String) : PaymentEvent
    data object NavigateToReceipt : PaymentEvent
}

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val initiatePayment: InitiatePaymentUseCase,
    private val upcomingPayments: LoadUpcomingPaymentsUseCase,
) : ViewModel() {

    var merchantId: String
        get() = savedState["merchantId"] ?: ""
        set(value) { savedState["merchantId"] = value }

    var amount: String
        get() = savedState["amount"] ?: ""
        set(value) { savedState["amount"] = value }

    private val _uiState = MutableStateFlow<PaymentUiState>(PaymentUiState.Idle)
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<PaymentEvent>()
    val events: SharedFlow<PaymentEvent> = _events.asSharedFlow()

    fun pay(merchantId: String, amount: String, method: String, upcomingPaymentId: String? = null) {
        viewModelScope.launch {
            _uiState.value = PaymentUiState.Loading
            try {
                val (key, _) = initiatePayment.execute(merchantId, amount, method)
                if (upcomingPaymentId != null) {
                    upcomingPayments.markPaid(upcomingPaymentId)
                }
                _uiState.value = PaymentUiState.Pending(key)
                _events.emit(PaymentEvent.NavigateToConfirm(key))
            } catch (e: Exception) {
                _uiState.value = PaymentUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun onOperationStateChanged(state: OperationState) {
        when (state) {
            OperationState.CONFIRMED -> {
                _uiState.value = PaymentUiState.Success
                viewModelScope.launch { _events.emit(PaymentEvent.NavigateToReceipt) }
            }
            OperationState.FAILED -> {
                _uiState.value = PaymentUiState.Error("Payment failed")
            }
            else -> {}
        }
    }
}
