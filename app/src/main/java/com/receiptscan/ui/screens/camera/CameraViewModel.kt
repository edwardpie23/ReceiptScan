package com.receiptscan.ui.screens.camera

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.receiptscan.domain.usecase.ProcessReceiptUseCase
import com.receiptscan.util.ImageUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CameraUiState(
    val isLoading: Boolean = false,
    val loadingMessage: String = "",
    val error: String? = null,
    val capturedImagePath: String? = null,
    val processedReceiptId: Long? = null,
    val ocrText: String = ""
)

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val processReceiptUseCase: ProcessReceiptUseCase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun processImageUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                loadingMessage = "Processing image..."
            )

            try {
                val file = ImageUtils.copyUriToFile(context, uri)
                if (file == null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Failed to load image"
                    )
                    return@launch
                }
                processImageFile(file)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error: ${e.message}"
                )
            }
        }
    }

    fun processImageFile(file: File) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                loadingMessage = "Running OCR...",
                capturedImagePath = file.absolutePath
            )

            try {
                val ocrText = performOcr(file)

                _uiState.value = _uiState.value.copy(
                    loadingMessage = "Extracting receipt data with AI...",
                    ocrText = ocrText
                )

                val result = processReceiptUseCase(
                    imagePath = file.absolutePath,
                    ocrText = ocrText
                )

                result.fold(
                    onSuccess = { receiptId ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            processedReceiptId = receiptId
                        )
                    },
                    onFailure = { exception ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "Failed to process receipt: ${exception.message}"
                        )
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "OCR failed: ${e.message}"
                )
            }
        }
    }

    private suspend fun performOcr(file: File): String {
        return suspendCancellableCoroutine { continuation ->
            try {
                val image = InputImage.fromFilePath(context, Uri.fromFile(file))
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        continuation.resume(result.text)
                    }
                    .addOnFailureListener { exception ->
                        continuation.resumeWithException(exception)
                    }
            } catch (e: Exception) {
                continuation.resumeWithException(e)
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun resetState() {
        _uiState.value = CameraUiState()
    }
}
