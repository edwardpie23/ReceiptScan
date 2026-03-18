package com.receiptscan.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.repository.ReceiptRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val receipts: List<Receipt> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val totalThisMonth: Double = 0.0,
    val receiptCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val receiptRepository: ReceiptRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("All")
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _receipts: StateFlow<List<Receipt>> = combine(
        _searchQuery.debounce(300),
        _selectedCategory
    ) { query, category ->
        Pair(query, category)
    }.flatMapLatest { (query, category) ->
        when {
            query.isNotBlank() -> receiptRepository.searchReceipts(query)
            category != "All" -> receiptRepository.getReceiptsByCategory(category)
            else -> receiptRepository.getAllReceipts()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val uiState: StateFlow<HomeUiState> = combine(
        _receipts,
        _isLoading,
        _error,
        _searchQuery,
        _selectedCategory
    ) { receipts, isLoading, error, query, category ->
        HomeUiState(
            receipts = receipts,
            isLoading = isLoading,
            error = error,
            searchQuery = query,
            selectedCategory = category,
            totalThisMonth = receipts.sumOf { it.totalAmount },
            receiptCount = receipts.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun deleteReceipt(receipt: Receipt) {
        viewModelScope.launch {
            try {
                receiptRepository.deleteReceipt(receipt)
            } catch (e: Exception) {
                _error.value = "Failed to delete receipt: ${e.message}"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
