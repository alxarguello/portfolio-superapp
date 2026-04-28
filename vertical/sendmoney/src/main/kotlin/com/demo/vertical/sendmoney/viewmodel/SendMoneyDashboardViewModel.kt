package com.demo.vertical.sendmoney.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.storage.QuickSendContact
import com.demo.lib.storage.TransferSummary
import com.demo.vertical.sendmoney.usecase.LoadDashboardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.math.BigDecimal
import javax.inject.Inject

sealed interface SendMoneyDashboardUiState {
    data object Loading : SendMoneyDashboardUiState
    data class Ready(
        val balance: BigDecimal,
        val recentTransfers: List<TransferSummary>,
        val quickSendContacts: List<QuickSendContact>,
    ) : SendMoneyDashboardUiState
    data class Error(val message: String) : SendMoneyDashboardUiState
}

@HiltViewModel
class SendMoneyDashboardViewModel @Inject constructor(
    private val loadDashboard: LoadDashboardUseCase,
) : ViewModel() {

    val uiState: StateFlow<SendMoneyDashboardUiState> = loadDashboard.observe()
        .map<_, SendMoneyDashboardUiState> { data ->
            SendMoneyDashboardUiState.Ready(
                balance = data.balance,
                recentTransfers = data.recentTransfers,
                quickSendContacts = data.quickSendContacts,
            )
        }
        .catch { emit(SendMoneyDashboardUiState.Error(it.message ?: "Unknown error")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SendMoneyDashboardUiState.Loading)
}
