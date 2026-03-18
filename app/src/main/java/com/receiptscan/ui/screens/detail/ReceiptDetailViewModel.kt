package com.receiptscan.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptscan.data.local.entities.LineItem
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.repository.ReceiptRepository
import com.receiptscan.domain.usecase.ExportReceiptsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Date
import javax.inject.Inject

data class DetailUiState(
    val receipt: Receipt? = null,
    val lineItems: List<LineItem> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isEditing: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val exportedFile: File? = null
)

@HiltViewModel
class ReceiptDetailViewModel @Inject constructor(
    private val receiptRepository: ReceiptRepository,
    private val exportReceiptsUseCase: ExportReceiptsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    fun loadReceipt(receiptId: Long) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val receipt = receiptRepository.getReceiptById(receiptId)
                val lineItems = if (receipt != null) {
                    receiptRepository.getLineItemsSync(receiptId)
                } else emptyList()

                _uiState.value = _uiState.value.copy(
                    receipt = receipt,
                    lineItems = lineItems,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to load receipt: ${e.message}"
                )
            }
        }
    }

    fun setEditing(editing: Boolean) {
        _uiState.value = _uiState.value.copy(isEditing = editing)
    }

    fun updateReceipt(
        vendor: String,
        date: Date,
        totalAmount: Double,
        taxAmount: Double,
        subtotal: Double,
        currency: String,
        category: String,
        notes: String,
        tags: String,
        jobProject: String
    ) {
        viewModelScope.launch {
            val current = _uiState.value.receipt ?: return@launch
            _uiState.value = _uiState.value.copy(isSaving = true)
            try {
                val updated = current.copy(
                    vendor = vendor,
                    date = date,
                    totalAmount = totalAmount,
                    taxAmount = taxAmount,
                    subtotal = subtotal,
                    currency = currency,
                    category = category,
                    notes = notes,
                    tags = tags,
                    jobProject = jobProject,
                    updatedAt = Date()
                )
                receiptRepository.updateReceipt(updated)
                _uiState.value = _uiState.value.copy(
                    receipt = updated,
                    isSaving = false,
                    isEditing = false,
                    successMessage = "Receipt updated successfully"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = "Failed to save: ${e.message}"
                )
            }
        }
    }

    fun toggleMatched() {
        viewModelScope.launch {
            val current = _uiState.value.receipt ?: return@launch
            try {
                val updated = current.copy(isMatched = !current.isMatched, updatedAt = Date())
                receiptRepository.updateReceipt(updated)
                _uiState.value = _uiState.value.copy(receipt = updated)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Failed to update: ${e.message}")
            }
        }
    }

    fun deleteReceipt(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val current = _uiState.value.receipt ?: return@launch
            try {
                receiptRepository.deleteReceipt(current)
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Failed to delete: ${e.message}")
            }
        }
    }

    fun exportSingleReceipt() {
        viewModelScope.launch {
            val receipt = _uiState.value.receipt ?: return@launch
            val result = exportReceiptsUseCase.exportToCsv(listOf(receipt))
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

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null, exportedFile = null)
    }
}
