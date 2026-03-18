package com.receiptscan.domain.usecase

import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.repository.ReceiptRepository
import com.receiptscan.domain.model.CategoryStat
import com.receiptscan.domain.model.DashboardStats
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.Date
import javax.inject.Inject

class GetDashboardStatsUseCase @Inject constructor(
    private val receiptRepository: ReceiptRepository
) {
    suspend operator fun invoke(): DashboardStats {
        val now = Calendar.getInstance()

        val startOfMonth = now.clone() as Calendar
        startOfMonth.set(Calendar.DAY_OF_MONTH, 1)
        startOfMonth.set(Calendar.HOUR_OF_DAY, 0)
        startOfMonth.set(Calendar.MINUTE, 0)
        startOfMonth.set(Calendar.SECOND, 0)
        startOfMonth.set(Calendar.MILLISECOND, 0)

        val endOfMonth = now.clone() as Calendar
        endOfMonth.set(Calendar.DAY_OF_MONTH, endOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH))
        endOfMonth.set(Calendar.HOUR_OF_DAY, 23)
        endOfMonth.set(Calendar.MINUTE, 59)
        endOfMonth.set(Calendar.SECOND, 59)

        val startOfLastMonth = startOfMonth.clone() as Calendar
        startOfLastMonth.add(Calendar.MONTH, -1)

        val endOfLastMonth = startOfMonth.clone() as Calendar
        endOfLastMonth.add(Calendar.DAY_OF_MONTH, -1)
        endOfLastMonth.set(Calendar.HOUR_OF_DAY, 23)
        endOfLastMonth.set(Calendar.MINUTE, 59)
        endOfLastMonth.set(Calendar.SECOND, 59)

        val totalThisMonth = receiptRepository.getTotalAmountForPeriod(
            startOfMonth.time, endOfMonth.time
        )
        val totalLastMonth = receiptRepository.getTotalAmountForPeriod(
            startOfLastMonth.time, endOfLastMonth.time
        )

        val allReceipts = receiptRepository.getAllReceipts().first()
        val receiptCount = allReceipts.size

        val categoryStats = buildCategoryStats(allReceipts, startOfMonth.time, endOfMonth.time)
        val topVendors = buildTopVendors(allReceipts)

        val unmatchedCount = receiptRepository.getUnmatchedReceipts().first().size

        return DashboardStats(
            totalThisMonth = totalThisMonth,
            totalLastMonth = totalLastMonth,
            receiptCount = receiptCount,
            categoryStats = categoryStats,
            topVendors = topVendors,
            unmatchedCount = unmatchedCount
        )
    }

    private fun buildCategoryStats(receipts: List<Receipt>, startDate: Date, endDate: Date): List<CategoryStat> {
        val monthReceipts = receipts.filter { it.date >= startDate && it.date <= endDate }
        return monthReceipts
            .groupBy { it.category }
            .map { (category, items) ->
                CategoryStat(
                    category = category,
                    total = items.sumOf { it.totalAmount },
                    count = items.size
                )
            }
            .sortedByDescending { it.total }
    }

    private fun buildTopVendors(receipts: List<Receipt>): List<Pair<String, Double>> {
        return receipts
            .filter { it.vendor.isNotBlank() }
            .groupBy { it.vendor }
            .mapValues { (_, items) -> items.sumOf { it.totalAmount } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { Pair(it.key, it.value) }
    }
}
