package com.receiptscan.domain.model

import com.receiptscan.data.local.entities.LineItem
import com.receiptscan.data.local.entities.Receipt

data class ReceiptWithItems(
    val receipt: Receipt,
    val lineItems: List<LineItem> = emptyList()
)

data class CategoryStat(
    val category: String,
    val total: Double,
    val count: Int
)

data class DashboardStats(
    val totalThisMonth: Double,
    val totalLastMonth: Double,
    val receiptCount: Int,
    val categoryStats: List<CategoryStat>,
    val topVendors: List<Pair<String, Double>>,
    val unmatchedCount: Int
)

enum class AgingColor {
    GREEN,   // < 2 days
    YELLOW,  // < 5 days
    ORANGE,  // < 10 days
    RED      // >= 10 days
}

fun Receipt.getAgingColor(): AgingColor {
    val now = System.currentTimeMillis()
    val diffDays = (now - createdAt.time) / (1000 * 60 * 60 * 24)
    return when {
        diffDays < 2 -> AgingColor.GREEN
        diffDays < 5 -> AgingColor.YELLOW
        diffDays < 10 -> AgingColor.ORANGE
        else -> AgingColor.RED
    }
}
