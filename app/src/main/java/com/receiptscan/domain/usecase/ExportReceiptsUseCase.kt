package com.receiptscan.domain.usecase

import android.content.Context
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.repository.ReceiptRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject

class ExportReceiptsUseCase @Inject constructor(
    private val receiptRepository: ReceiptRepository,
    @ApplicationContext private val context: Context
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val qbDateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.US)

    // ── CSV (all receipts) ────────────────────────────────────────────────────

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

    // ── Text report (all receipts) ────────────────────────────────────────────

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
                writer.append("=".repeat(60) + "\n\n")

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

    // ── Month-filtered helper ─────────────────────────────────────────────────

    /** Returns all receipts whose date falls within the given calendar month. */
    suspend fun getReceiptsForMonth(year: Int, month: Int): List<Receipt> {
        val start = Calendar.getInstance().apply {
            set(year, month - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
        val end = Calendar.getInstance().apply {
            set(year, month - 1, 1, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
            add(Calendar.MONTH, 1)
            add(Calendar.DAY_OF_MONTH, -1)
        }.time
        return receiptRepository.getReceiptsByDateRange(start, end).first()
    }

    // ── QuickBooks IIF export (Desktop) ───────────────────────────────────────

    /**
     * Generates a QuickBooks IIF file for a specific month.
     * Import via: File > Utilities > Import > IIF Files in QB Desktop.
     */
    suspend fun exportMonthToIif(year: Int, month: Int): Result<File> {
        return try {
            val receipts = getReceiptsForMonth(year, month)
            val monthTag = "${year}_${month.toString().padStart(2, '0')}"
            val file = File(context.getExternalFilesDir(null), "quickbooks_$monthTag.iif")

            FileWriter(file).use { w ->
                // IIF header definitions
                w.append("!TRNS\tTRNSID\tTRNSTYPE\tDATE\tACCNT\tNAME\tAMOUNT\tDOCNUM\tMEMO\tCLEAR\tTOPRINT\n")
                w.append("!SPL\tSPLID\tTRNSTYPE\tDATE\tACCNT\tNAME\tAMOUNT\tDOCNUM\tMEMO\tCLEAR\n")
                w.append("!ENDTRNS\n")

                receipts.forEachIndexed { idx, r ->
                    val qbDate = qbDateFormat.format(r.date)
                    val amount = r.totalAmount.format()
                    val negAmount = (-r.totalAmount).format()
                    val qbAccount = mapCategoryToQBAccount(r.category)
                    val memo = buildString {
                        append(r.vendor)
                        if (r.notes.isNotBlank()) append(" - ${r.notes}")
                        if (r.jobProject.isNotBlank()) append(" [${r.jobProject}]")
                    }.take(200)

                    // Debit: money leaves bank account
                    w.append("TRNS\t${r.id}\tCHECK\t$qbDate\tChecking\t${r.vendor}\t$negAmount\t${idx + 1}\t$memo\tN\tN\n")
                    // Credit: expense account
                    w.append("SPL\t\tCHECK\t$qbDate\t$qbAccount\t${r.vendor}\t$amount\t${idx + 1}\t$memo\tN\n")
                    w.append("ENDTRNS\n")
                }
            }

            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── QuickBooks ZIP (IIF + CSV + images) ───────────────────────────────────

    /**
     * Creates a ZIP package for a specific month containing:
     *  - quickbooks_YYYY_MM.iif  → import into QuickBooks Desktop
     *  - receipts_YYYY_MM.csv    → reference CSV for QuickBooks Online
     *  - images/                 → all receipt photos for the month
     *  - IMPORT_INSTRUCTIONS.txt → step-by-step import guide
     */
    suspend fun exportMonthToQuickBooksZip(year: Int, month: Int): Result<File> {
        return try {
            val receipts = getReceiptsForMonth(year, month)
            if (receipts.isEmpty()) {
                return Result.failure(
                    Exception("No receipts found for ${monthName(month)} $year")
                )
            }

            val monthTag = "${year}_${month.toString().padStart(2, '0')}"
            val zipFile = File(context.getExternalFilesDir(null), "quickbooks_$monthTag.zip")

            ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->

                // 1. IIF (QuickBooks Desktop)
                val iifResult = exportMonthToIif(year, month)
                iifResult.getOrNull()?.let { iifFile ->
                    zip.putNextEntry(ZipEntry("quickbooks_$monthTag.iif"))
                    iifFile.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    iifFile.delete()
                }

                // 2. CSV (QuickBooks Online reference)
                zip.putNextEntry(ZipEntry("receipts_$monthTag.csv"))
                zip.writer(Charsets.UTF_8).also { w ->
                    w.append("Date,Vendor,Total,Tax,Subtotal,Currency,Category,QB Account,Job/Project,Tags,Notes,Receipt ID\n")
                    receipts.forEach { r ->
                        w.append("${dateFormat.format(r.date)},")
                        w.append("\"${r.vendor.csvSafe()}\",")
                        w.append("${r.totalAmount},")
                        w.append("${r.taxAmount},")
                        w.append("${r.subtotal},")
                        w.append("${r.currency},")
                        w.append("\"${r.category}\",")
                        w.append("\"${mapCategoryToQBAccount(r.category)}\",")
                        w.append("\"${r.jobProject.csvSafe()}\",")
                        w.append("\"${r.tags.csvSafe()}\",")
                        w.append("\"${r.notes.csvSafe()}\",")
                        w.append("${r.id}\n")
                    }
                    w.flush()
                }
                zip.closeEntry()

                // 3. Receipt images
                receipts.forEach { r ->
                    if (r.imagePath.isNotBlank()) {
                        val img = File(r.imagePath)
                        if (img.exists()) {
                            zip.putNextEntry(ZipEntry("images/${r.id}_${img.name}"))
                            img.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }

                // 4. Import instructions
                zip.putNextEntry(ZipEntry("IMPORT_INSTRUCTIONS.txt"))
                zip.writer(Charsets.UTF_8).also { w ->
                    val total = receipts.sumOf { it.totalAmount }
                    w.append("QuickBooks Export — ${monthName(month)} $year\n")
                    w.append("Generated: ${Date()}\n")
                    w.append("Receipts: ${receipts.size}  |  Total: \$${total.format()}\n\n")
                    w.append("HOW TO IMPORT\n")
                    w.append("=============\n\n")
                    w.append("QuickBooks Desktop:\n")
                    w.append("  File > Utilities > Import > IIF Files\n")
                    w.append("  Select: quickbooks_$monthTag.iif\n\n")
                    w.append("QuickBooks Online (direct upload):\n")
                    w.append("  In ReceiptScan: Dashboard > Export > 'Upload to QuickBooks'\n")
                    w.append("  (Requires OAuth authorization in Settings > QuickBooks Integration)\n\n")
                    w.append("QuickBooks Online (manual):\n")
                    w.append("  Use receipts_$monthTag.csv as a reference guide.\n")
                    w.append("  Receipt images are in the images/ folder (named by receipt ID).\n")
                    w.flush()
                }
                zip.closeEntry()
            }

            Result.success(zipFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── QB account mapping ────────────────────────────────────────────────────

    fun mapCategoryToQBAccount(category: String): String = when (category) {
        "Client Meeting"  -> "Meals and Entertainment"
        "Job Materials"   -> "Job Supplies"
        "Travel & Fuel"   -> "Travel"
        "Office Supplies" -> "Office Supplies"
        "Food & Dining"   -> "Meals and Entertainment"
        "Equipment"       -> "Equipment Rental"
        "Utilities"       -> "Utilities"
        "Marketing"       -> "Advertising"
        "Medical"         -> "Medical and Dental"
        "Shipping"        -> "Postage and Delivery"
        "Software"        -> "Computer and Internet Expenses"
        else              -> "Miscellaneous"
    }

    // ── Utils ─────────────────────────────────────────────────────────────────

    private fun Double.format(): String = String.format("%.2f", this)
    private fun String.csvSafe(): String = replace("\"", "\"\"")

    private fun monthName(month: Int): String =
        SimpleDateFormat("MMMM", Locale.US)
            .format(Calendar.getInstance().apply { set(Calendar.MONTH, month - 1) }.time)
}
