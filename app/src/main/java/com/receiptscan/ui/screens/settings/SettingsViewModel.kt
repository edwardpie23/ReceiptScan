package com.receiptscan.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptscan.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val claudeApiKey: String = "",
    val defaultCurrency: String = "USD",
    val defaultCategory: String = "Other",
    val isSaving: Boolean = false,
    val successMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        combine(
            settingsRepository.claudeApiKey,
            settingsRepository.defaultCurrency,
            settingsRepository.defaultCategory
        ) { apiKey, currency, category ->
            Triple(apiKey, currency, category)
        }.onEach { (apiKey, currency, category) ->
            _uiState.value = _uiState.value.copy(
                claudeApiKey = apiKey,
                defaultCurrency = currency,
                defaultCategory = category
            )
        }.launchIn(viewModelScope)
    }

    fun saveApiKey(apiKey: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            try {
                settingsRepository.saveClaudeApiKey(apiKey.trim())
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    successMessage = "API key saved successfully"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = "Failed to save: ${e.message}"
                )
            }
        }
    }

    fun saveDefaultCurrency(currency: String) {
        viewModelScope.launch {
            try {
                settingsRepository.saveDefaultCurrency(currency)
                _uiState.value = _uiState.value.copy(successMessage = "Currency updated")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Failed to save: ${e.message}")
            }
        }
    }

    fun saveDefaultCategory(category: String) {
        viewModelScope.launch {
            try {
                settingsRepository.saveDefaultCategory(category)
                _uiState.value = _uiState.value.copy(successMessage = "Category updated")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Failed to save: ${e.message}")
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, error = null)
    }
}
