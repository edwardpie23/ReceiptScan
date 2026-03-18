package com.receiptscan.domain.usecase

import android.content.Context
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.repository.ReceiptRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class ExportReceiptsUseCase @Inject constructor(
    private val receiptRepository: ReceiptRepository,
    @ApplicationContext private val context: Context
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    suspend fun exportToCsv(receipts: List<Receipt>? = null): Result<File> {
        return try {
            val data = receipts ?: receiptRepository.getAllReceipts().first()
            val fileName = "receipts_${dateFormat.format(Date())}.csv"
            val file = File(context.getExternalFilesDir(null), fileName)

            FileWriter(file).use { writer ->
                writer.append("ID,Vendor,Date,Total,Tax,Subtotal,Currency,Category,Job/Project,Tags,Notes,Matched\n")
                data.forEach { receipt ->
                    writer.append("${receipt.id},")
                    writer.append("\"${receipt.vendor.replace("\"", "\"\"")}\",")
                    writer.append("${dateFormat.format(receipt.date)},")
                    writer.append("${receipt.totalAmount},")
                    writer.append("${receipt.taxAmount},")
                    writer.append("${receipt.subtotal},")
                    writer.append("${receipt.currency},")
                    writer.append("\"${receipt.category}\",")
                    writer.append("\"${receipt.jobProject.replace("\"", "\"\"")}\",")
                    writer.append("\"${receipt.tags.replace("\"", "\"\"")}\",")
                    writer.append("\"${receipt.notes.replace("\"", "\"\"")}\",")
                    writer.append("${receipt.isMatched}\n")
                }
            }

            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportToPdf(receipts: List<Receipt>? = null): Result<File> {
        return try {
            val data = receipts ?: receiptRepository.getAllReceipts().first()
            val fileName = "receipts_${dateFormat.format(Date())}.txt"
            val file = File(context.getExternalFilesDir(null), fileName)

            FileWriter(file).use { writer ->
                writer.append("RECEIPT EXPORT REPORT\n")
                writer.append("Generated: ${Date()}\n")
                writer.append("Total Receipts: ${data.size}\n")
                writer.append("Total Amount: $${data.sumOf { it.totalAmount }.format()}\n")
                writer.append("=" .repeat(60) + "\n\n")

                data.forEach { receipt ->
                    writer.append("Receipt #${receipt.id}\n")
                    writer.append("Vendor: ${receipt.vendor}\n")
                    writer.append("Date: ${dateFormat.format(receipt.date)}\n")
                    writer.append("Total: ${receipt.currency} ${receipt.totalAmount.format()}\n")
                    writer.append("Tax: ${receipt.currency} ${receipt.taxAmount.format()}\n")
                    writer.append("Category: ${receipt.category}\n")
                    if (receipt.jobProject.isNotBlank()) writer.append("Project: ${receipt.jobProject}\n")
                    if (receipt.tags.isNotBlank()) writer.append("Tags: ${receipt.tags}\n")
                    if (receipt.notes.isNotBlank()) writer.append("Notes: ${receipt.notes}\n")
                    writer.append("-".repeat(40) + "\n\n")
                }
            }

            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun Double.format(): String = String.format("%.2f", this)
}
