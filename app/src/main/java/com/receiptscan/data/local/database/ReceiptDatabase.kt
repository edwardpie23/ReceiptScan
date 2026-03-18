package com.receiptscan.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.receiptscan.data.local.dao.LineItemDao
import com.receiptscan.data.local.dao.ReceiptDao
import com.receiptscan.data.local.dao.TagDao
import com.receiptscan.data.local.entities.LineItem
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.local.entities.Tag

@Database(
    entities = [Receipt::class, LineItem::class, Tag::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ReceiptDatabase : RoomDatabase() {
    abstract fun receiptDao(): ReceiptDao
    abstract fun lineItemDao(): LineItemDao
    abstract fun tagDao(): TagDao

    companion object {
        const val DATABASE_NAME = "receipt_database"
    }
}
