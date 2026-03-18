package com.receiptscan.ui.screens.dashboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.repository.QuickBooksRepository
import com.receiptscan.data.repository.ReceiptRepository
import com.receiptscan.data.repository.SettingsRepository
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
import java.util.Calendar
import javax.inject.Inject

data class DashboardUiState(
    val stats: DashboardStats? = null,
    val recentReceipts: List<Receipt> = emptyList(),
    val isLoading: Boolean = true,
    val isExporting: Boolean = false,
    val isUploading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val exportedFile: File? = null,
    // Month picker
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    // QB state
    val qbConnected: Boolean = false,
    val uploadProgress: String = "",
    val uploadResults: List<String> = emptyList()
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getDashboardStatsUseCase: GetDashboardStatsUseCase,
    private val receiptRepository: ReceiptRepository,
    private val exportReceiptsUseCase: ExportReceiptsUseCase,
    private val quickBooksRepository: QuickBooksRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
        checkQbConnection()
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

    private fun checkQbConnection() {
        viewModelScope.launch {
            val token = settingsRepository.qbAccessToken.first()
            val realmId = settingsRepository.qbRealmId.first()
            _uiState.value = _uiState.value.copy(
                qbConnected = token.isNotBlank() && realmId.isNotBlank()
            )
        }
    }

    // ── Month picker ──────────────────────────────────────────────────────────

    fun setSelectedMonth(year: Int, month: Int) {
        _uiState.value = _uiState.value.copy(selectedYear = year, selectedMonth = month)
    }

    // ── CSV / report exports (all receipts) ───────────────────────────────────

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

    // ── QuickBooks ZIP export (selected month) ────────────────────────────────

    fun exportMonthToQuickBooksZip(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true)
            val year = _uiState.value.selectedYear
            val month = _uiState.value.selectedMonth

            val result = exportReceiptsUseCase.exportMonthToQuickBooksZip(year, month)
            result.fold(
                onSuccess = { zipFile ->
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportedFile = zipFile,
                        successMessage = "ZIP ready: ${zipFile.name}"
                    )
                    shareFile(context, zipFile, "application/zip")
                },
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        error = e.message ?: "Export failed"
                    )
                }
            )
        }
    }

    // ── QuickBooks Online direct upload (selected month) ──────────────────────

    fun uploadMonthToQuickBooks() {
        viewModelScope.launch {
            val year = _uiState.value.selectedYear
            val month = _uiState.value.selectedMonth

            _uiState.value = _uiState.value.copy(
                isUploading = true,
                uploadProgress = "Fetching receipts…",
                uploadResults = emptyList()
            )

            try {
                val receipts = exportReceiptsUseCase.getReceiptsForMonth(year, month)
                if (receipts.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        isUploading = false,
                        uploadProgress = "",
                        error = "No receipts found for the selected month"
                    )
                    return@launch
                }

                _uiState.value = _uiState.value.copy(
                    uploadProgress = "Uploading ${receipts.size} receipts to QuickBooks…"
                )

                val results = quickBooksRepository.uploadReceipts(receipts)
                val successCount = results.count { it.success }
                val failCount = results.count { !it.success }

                val resultLines = results.map { r ->
                    if (r.success) "✓ ${r.receipt.vendor} — txn #${r.transactionId}"
                    else "✗ ${r.receipt.vendor} — ${r.error}"
                }

                _uiState.value = _uiState.value.copy(
                    isUploading = false,
                    uploadProgress = "",
                    uploadResults = resultLines,
                    successMessage = "Uploaded $successCount/${receipts.size}" +
                            if (failCount > 0) " ($failCount failed)" else " receipts"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isUploading = false,
                    uploadProgress = "",
                    error = "Upload failed: ${e.message}"
                )
            }
        }
    }

    /** Open the QuickBooks OAuth authorization URL in a Chrome Custom Tab. */
    fun authorizeQuickBooks(context: Context) {
        viewModelScope.launch {
            val clientId = settingsRepository.qbClientId.first()
            val sandboxMode = settingsRepository.qbSandboxMode.first()

            if (clientId.isBlank()) {
                _uiState.value = _uiState.value.copy(
                    error = "Enter your QuickBooks Client ID in Settings first"
                )
                return@launch
            }

            val authUrl = quickBooksRepository.buildAuthUrl(clientId, sandboxMode)
            val customTabsIntent = CustomTabsIntent.Builder().build()
            customTabsIntent.launchUrl(context, Uri.parse(authUrl))
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            error = null,
            successMessage = null,
            exportedFile = null
        )
    }

    fun dismissUploadResults() {
        _uiState.value = _uiState.value.copy(uploadResults = emptyList())
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share QuickBooks Export").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
