package com.receiptscan.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.receiptscan.data.local.database.Converters
import java.util.Date

@Entity(tableName = "receipts")
@TypeConverters(Converters::class)
data class Receipt(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val imagePath: String = "",
    val vendor: String = "",
    val date: Date = Date(),
    val totalAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val subtotal: Double = 0.0,
    val currency: String = "USD",
    val category: String = "Other",
    val rawOcrText: String = "",
    val notes: String = "",
    val tags: String = "", // comma-separated tags
    val jobProject: String = "",
    val isProcessed: Boolean = false,
    val isMatched: Boolean = false,
    val matchedTransactionId: String = "",
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
)
