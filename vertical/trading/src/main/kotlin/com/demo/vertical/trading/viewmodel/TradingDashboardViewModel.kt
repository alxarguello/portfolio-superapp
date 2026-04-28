package com.demo.vertical.trading.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.vertical.trading.data.TradingPosition
import com.demo.vertical.trading.usecase.LoadPortfolioUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface TradingDashboardUiState {
    data object Loading : TradingDashboardUiState
    data class Ready(
        val positions: List<TradingPosition>,
        val totalValue: Double,
        val totalGainLoss: Double,
    ) : TradingDashboardUiState
    data class Error(val message: String) : TradingDashboardUiState
}

@HiltViewModel
class TradingDashboardViewModel @Inject constructor(
    private val loadPortfolio: LoadPortfolioUseCase,
) : ViewModel() {

    val uiState: StateFlow<TradingDashboardUiState> = loadPortfolio.observe()
        .map<List<TradingPosition>, TradingDashboardUiState> { positions ->
            TradingDashboardUiState.Ready(
                positions = positions,
                totalValue = positions.sumOf { it.marketValue },
                totalGainLoss = positions.sumOf { it.gainLoss },
            )
        }
        .catch { emit(TradingDashboardUiState.Error(it.message ?: "Unknown error")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradingDashboardUiState.Loading)
}
