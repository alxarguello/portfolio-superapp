package com.demo.vertical.payment.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.storage.UpcomingPayment
import com.demo.vertical.payment.usecase.LoadUpcomingPaymentsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface UpcomingPaymentsUiState {
    data object Loading : UpcomingPaymentsUiState
    data class Ready(val payments: List<UpcomingPayment>) : UpcomingPaymentsUiState
    data object Empty : UpcomingPaymentsUiState
    data class Error(val message: String) : UpcomingPaymentsUiState
}

@HiltViewModel
class UpcomingPaymentsViewModel @Inject constructor(
    private val loadUpcoming: LoadUpcomingPaymentsUseCase,
) : ViewModel() {

    val uiState: StateFlow<UpcomingPaymentsUiState> = loadUpcoming.observe()
        .map<List<UpcomingPayment>, UpcomingPaymentsUiState> { payments ->
            if (payments.isEmpty()) UpcomingPaymentsUiState.Empty
            else UpcomingPaymentsUiState.Ready(payments)
        }
        .catch { emit(UpcomingPaymentsUiState.Error(it.message ?: "Unknown error")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpcomingPaymentsUiState.Loading)

    fun markPaid(paymentId: String) {
        loadUpcoming.markPaid(paymentId)
    }
}
