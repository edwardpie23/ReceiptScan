package com.receiptscan.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {

    fun formatCurrency(amount: Double, currency: String = "USD"): String {
        return try {
            val format = NumberFormat.getCurrencyInstance(Locale.US)
            format.format(amount)
        } catch (e: Exception) {
            "$currency ${String.format("%.2f", amount)}"
        }
    }

    fun formatDate(date: Date, pattern: String = "MMM dd, yyyy"): String {
        return SimpleDateFormat(pattern, Locale.US).format(date)
    }

    fun formatDateShort(date: Date): String = formatDate(date, "MM/dd/yy")

    fun formatAmount(amount: Double): String = String.format("%.2f", amount)

    fun getDaysAgo(date: Date): Long {
        val diffMs = System.currentTimeMillis() - date.time
        return diffMs / (1000 * 60 * 60 * 24)
    }

    fun getRelativeTimeString(date: Date): String {
        val days = getDaysAgo(date)
        return when {
            days == 0L -> "Today"
            days == 1L -> "Yesterday"
            days < 7 -> "$days days ago"
            days < 30 -> "${days / 7} weeks ago"
            days < 365 -> "${days / 30} months ago"
            else -> "${days / 365} years ago"
        }
    }
}
