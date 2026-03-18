package com.receiptscan.data.repository

import com.receiptscan.data.local.dao.LineItemDao
import com.receiptscan.data.local.dao.ReceiptDao
import com.receiptscan.data.local.entities.LineItem
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.remote.api.ClaudeApiService
import com.receiptscan.data.remote.models.ClaudeMessage
import com.receiptscan.data.remote.models.ClaudeRequest
import com.receiptscan.data.remote.models.ExtractedReceiptData
import com.receiptscan.util.ReceiptPromptBuilder
import com.receiptscan.util.parseExtractedData
import kotlinx.coroutines.flow.Flow
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReceiptRepository @Inject constructor(
    private val receiptDao: ReceiptDao,
    private val lineItemDao: LineItemDao,
    private val claudeApiService: ClaudeApiService
) {
    fun getAllReceipts(): Flow<List<Receipt>> = receiptDao.getAllReceipts()

    fun getRecentReceipts(limit: Int = 10): Flow<List<Receipt>> =
        receiptDao.getRecentReceipts(limit)

    fun searchReceipts(query: String): Flow<List<Receipt>> =
        receiptDao.searchReceipts(query)

    fun getReceiptsByCategory(category: String): Flow<List<Receipt>> =
        receiptDao.getReceiptsByCategory(category)

    fun getReceiptsByProject(project: String): Flow<List<Receipt>> =
        receiptDao.getReceiptsByProject(project)

    fun getReceiptsByDateRange(startDate: Date, endDate: Date): Flow<List<Receipt>> =
        receiptDao.getReceiptsByDateRange(startDate, endDate)

    fun getUnmatchedReceipts(): Flow<List<Receipt>> =
        receiptDao.getUnmatchedReceipts()

    fun getLineItemsForReceipt(receiptId: Long): Flow<List<LineItem>> =
        lineItemDao.getLineItemsForReceipt(receiptId)

    suspend fun getReceiptById(id: Long): Receipt? =
        receiptDao.getReceiptById(id)

    suspend fun insertReceipt(receipt: Receipt): Long =
        receiptDao.insertReceipt(receipt)

    suspend fun updateReceipt(receipt: Receipt) =
        receiptDao.updateReceipt(receipt)

    suspend fun deleteReceipt(receipt: Receipt) =
        receiptDao.deleteReceipt(receipt)

    suspend fun deleteReceiptById(id: Long) =
        receiptDao.deleteReceiptById(id)

    suspend fun insertLineItems(lineItems: List<LineItem>) =
        lineItemDao.insertLineItems(lineItems)

    suspend fun deleteLineItemsForReceipt(receiptId: Long) =
        lineItemDao.deleteLineItemsForReceipt(receiptId)

    suspend fun getLineItemsSync(receiptId: Long): List<LineItem> =
        lineItemDao.getLineItemsForReceiptSync(receiptId)

    suspend fun getTotalAmountForPeriod(startDate: Date, endDate: Date): Double =
        receiptDao.getTotalAmountForPeriod(startDate, endDate) ?: 0.0

    suspend fun getTotalAmountByCategory(category: String, startDate: Date, endDate: Date): Double =
        receiptDao.getTotalAmountByCategory(category, startDate, endDate) ?: 0.0

    suspend fun getDistinctCategories(): List<String> =
        receiptDao.getDistinctCategories()

    suspend fun getDistinctProjects(): List<String> =
        receiptDao.getDistinctProjects()

    suspend fun getReceiptCount(): Int =
        receiptDao.getReceiptCount()

    suspend fun extractDataWithClaude(
        ocrText: String,
        apiKey: String
    ): Result<ExtractedReceiptData> {
        return try {
            val prompt = ReceiptPromptBuilder.buildExtractionPrompt(ocrText)
            val request = ClaudeRequest(
                messages = listOf(
                    ClaudeMessage(role = "user", content = prompt)
                )
            )
            val response = claudeApiService.sendMessage(
                apiKey = apiKey,
                request = request
            )
            if (response.isSuccessful) {
                val body = response.body()
                val text = body?.content?.firstOrNull()?.text ?: ""
                val extracted = parseExtractedData(text)
                Result.success(extracted)
            } else {
                Result.failure(Exception("API error: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
