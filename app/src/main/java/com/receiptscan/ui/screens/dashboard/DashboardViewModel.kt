package com.receiptscan.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.repository.ReceiptRepository
import com.receiptscan.domain.model.DashboardStats
import com.receiptscan.domain.usecase.ExportReceiptsUseCase
import com.receiptscan.domain.usecase.GetDashboardStatsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class DashboardUiState(
    val stats: DashboardStats? = null,
    val recentReceipts: List<Receipt> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val successMessage: String? = null,
    val exportedFile: File? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getDashboardStatsUseCase: GetDashboardStatsUseCase,
    private val receiptRepository: ReceiptRepository,
    private val exportReceiptsUseCase: ExportReceiptsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val stats = getDashboardStatsUseCase()
                val recent = receiptRepository.getRecentReceipts(5).first()
                _uiState.value = _uiState.value.copy(
                    stats = stats,
                    recentReceipts = recent,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to load dashboard: ${e.message}"
                )
            }
        }
    }

    fun exportAllToCsv() {
        viewModelScope.launch {
            val result = exportReceiptsUseCase.exportToCsv()
            result.fold(
                onSuccess = { file ->
                    _uiState.value = _uiState.value.copy(
                        exportedFile = file,
                        successMessage = "Exported to ${file.name}"
                    )
                },
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(error = "Export failed: ${e.message}")
                }
            )
        }
    }

    fun exportAllToPdf() {
        viewModelScope.launch {
            val result = exportReceiptsUseCase.exportToPdf()
            result.fold(
                onSuccess = { file ->
                    _uiState.value = _uiState.value.copy(
                        exportedFile = file,
                        successMessage = "Report exported to ${file.name}"
                    )
                },
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(error = "Export failed: ${e.message}")
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null, exportedFile = null)
    }
}
