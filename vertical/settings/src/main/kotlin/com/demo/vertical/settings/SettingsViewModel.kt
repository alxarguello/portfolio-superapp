package com.demo.vertical.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.demo.lib.flags.StubFeatureFlag
import com.demo.lib.navigation.AppRoute
import com.demo.lib.storage.BottomNavConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val navConfigUseCase: UpdateNavConfigUseCase,
    private val featureFlag: StubFeatureFlag,
) : ViewModel() {

    val navConfig: StateFlow<BottomNavConfig> = navConfigUseCase.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BottomNavConfig.DEFAULT)

    private val _featureFlags = MutableStateFlow(currentFlagState())
    val featureFlags: StateFlow<Map<String, Boolean>> = _featureFlags.asStateFlow()

    private val _validationError = MutableStateFlow<String?>(null)
    val validationError: StateFlow<String?> = _validationError.asStateFlow()

    val availableVerticals: List<AppRoute> = AppRoute.configurableVerticals

    fun updateNavConfig(config: BottomNavConfig) {
        viewModelScope.launch {
            navConfigUseCase.update(config).fold(
                onSuccess = { _validationError.value = null },
                onFailure = { _validationError.value = it.message },
            )
        }
    }

    fun resetNavConfigToDefaults() {
        viewModelScope.launch {
            navConfigUseCase.resetToDefaults()
            _validationError.value = null
        }
    }

    fun toggleFeatureFlag(key: String, enabled: Boolean) {
        featureFlag.setEnabled(key, enabled)
        _featureFlags.value = currentFlagState()
    }

    fun clearValidationError() {
        _validationError.value = null
    }

    private fun currentFlagState(): Map<String, Boolean> = FLAG_KEYS.associateWith {
        featureFlag.isEnabled(it, default = true)
    }

    companion object {
        val FLAG_KEYS = listOf(
            "vertical.sendmoney",
            "vertical.payment",
            "vertical.shop",
            "vertical.contacts",
            "vertical.trading",
        )
    }
}
