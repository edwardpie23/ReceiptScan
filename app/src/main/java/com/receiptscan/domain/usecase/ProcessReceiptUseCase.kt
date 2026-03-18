package com.receiptscan.domain.usecase

import com.receiptscan.data.local.entities.LineItem
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.remote.models.ExtractedReceiptData
import com.receiptscan.data.repository.ReceiptRepository
import com.receiptscan.data.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class ProcessReceiptUseCase @Inject constructor(
    private val receiptRepository: ReceiptRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(
        imagePath: String,
        ocrText: String
    ): Result<Long> {
        return try {
            val apiKey = settingsRepository.claudeApiKey.first()

            val extractedData: ExtractedReceiptData = if (apiKey.isNotBlank()) {
                receiptRepository.extractDataWithClaude(ocrText, apiKey).getOrElse {
                    parseBasicOcrData(ocrText)
                }
            } else {
                parseBasicOcrData(ocrText)
            }

            val date = parseDate(extractedData.date) ?: Date()
            val receipt = Receipt(
                imagePath = imagePath,
                vendor = extractedData.vendor,
                date = date,
                totalAmount = extractedData.totalAmount,
                taxAmount = extractedData.taxAmount,
                subtotal = extractedData.subtotal,
                currency = extractedData.currency,
                category = extractedData.category,
                rawOcrText = ocrText,
                isProcessed = true
            )

            val receiptId = receiptRepository.insertReceipt(receipt)

            if (extractedData.lineItems.isNotEmpty()) {
                val lineItems = extractedData.lineItems.map { item ->
                    LineItem(
                        receiptId = receiptId,
                        description = item.description,
                        quantity = item.quantity,
                        unitPrice = item.unitPrice,
                        totalPrice = item.totalPrice
                    )
                }
                receiptRepository.insertLineItems(lineItems)
            }

            Result.success(receiptId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseBasicOcrData(ocrText: String): ExtractedReceiptData {
        val lines = ocrText.lines().filter { it.isNotBlank() }
        val vendor = lines.firstOrNull() ?: "Unknown Vendor"

        val amountRegex = Regex("""(?:total|amount|sum)[:\s]*\$?(\d+\.?\d*)""", RegexOption.IGNORE_CASE)
        val totalAmount = amountRegex.find(ocrText)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0

        return ExtractedReceiptData(
            vendor = vendor.take(50),
            totalAmount = totalAmount
        )
    }

    private fun parseDate(dateStr: String): Date? {
        if (dateStr.isBlank()) return null
        val formats = listOf(
            "yyyy-MM-dd", "MM/dd/yyyy", "dd/MM/yyyy",
            "MMM dd, yyyy", "MMMM dd, yyyy", "MM-dd-yyyy"
        )
        for (format in formats) {
            try {
                return SimpleDateFormat(format, Locale.US).parse(dateStr)
            } catch (e: Exception) {
                continue
            }
        }
        return null
    }
}
