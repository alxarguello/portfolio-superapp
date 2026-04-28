package com.demo.vertical.trading.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.storage.OperationState
import com.demo.vertical.trading.data.StockTick
import com.demo.vertical.trading.data.TickSimulator
import com.demo.vertical.trading.usecase.ExecuteTradeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface TradingUiState {
    data object Idle : TradingUiState
    data object Loading : TradingUiState
    data class Pending(val idempotencyKey: String) : TradingUiState
    data object Success : TradingUiState
    data class Error(val message: String) : TradingUiState
}

sealed interface TradingEvent {
    data class NavigateToConfirm(
        val opKey: String,
        val symbol: String,
        val side: String,
        val quantity: Double,
        val price: Double,
    ) : TradingEvent
    data object NavigateToSuccess : TradingEvent
}

@HiltViewModel
class TradingViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val executeTradeUseCase: ExecuteTradeUseCase,
    private val tickSimulator: TickSimulator,
) : ViewModel() {

    var symbol: String
        get() = savedState["symbol"] ?: ""
        set(value) { savedState["symbol"] = value }

    var quantity: String
        get() = savedState["quantity"] ?: ""
        set(value) { savedState["quantity"] = value }

    var side: String
        get() = savedState["side"] ?: "BUY"
        set(value) { savedState["side"] = value }

    private val _uiState = MutableStateFlow<TradingUiState>(TradingUiState.Idle)
    val uiState: StateFlow<TradingUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<TradingEvent>()
    val events: SharedFlow<TradingEvent> = _events.asSharedFlow()

    /** Settled price at the moment the user entered the Trade screen. */
    private val _settledPrice = MutableStateFlow<StockTick?>(null)
    val settledPrice: StateFlow<StockTick?> = _settledPrice.asStateFlow()

    private val tickFlows = mutableMapOf<String, StateFlow<StockTick?>>()

    /**
     * Live price for the selected symbol, sampled at 5s intervals.
     * Demonstrates: `filter(symbol) + conflate() + sample(5000ms)` backpressure.
     * The raw TickSimulator emits ~20 ticks/sec per symbol; this delivers 1 per 5s to the UI.
     *
     * Cached per symbol to avoid creating a new Flow chain on every recomposition.
     */
    fun ticksForSymbol(sym: String): StateFlow<StockTick?> =
        tickFlows.getOrPut(sym) {
            tickSimulator.ticks()
                .filter { it.symbol == sym }
                .conflate()
                .sample(5_000) // 1 update per 5 seconds — backpressure demo
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
        }

    /**
     * Settle the price when the user enters the Trade screen.
     * The trade form uses this fixed price, not the live tick.
     */
    fun settlePrice(sym: String) {
        viewModelScope.launch {
            val tick = tickSimulator.ticks()
                .filter { it.symbol == sym }
                .first()
            _settledPrice.value = tick
        }
    }

    fun executeTrade(symbol: String, side: String, quantity: Double) {
        viewModelScope.launch {
            _uiState.value = TradingUiState.Loading
            try {
                val (key, _) = executeTradeUseCase.execute(symbol, side, quantity)
                val price = _settledPrice.value?.price ?: 0.0
                _uiState.value = TradingUiState.Pending(key)
                _events.emit(TradingEvent.NavigateToConfirm(key, symbol, side, quantity, price))
            } catch (e: Exception) {
                _uiState.value = TradingUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun onOperationStateChanged(state: OperationState) {
        when (state) {
            OperationState.CONFIRMED -> {
                _uiState.value = TradingUiState.Success
                viewModelScope.launch { _events.emit(TradingEvent.NavigateToSuccess) }
            }
            OperationState.FAILED -> {
                _uiState.value = TradingUiState.Error("Trade failed")
            }
            else -> {}
        }
    }
}
