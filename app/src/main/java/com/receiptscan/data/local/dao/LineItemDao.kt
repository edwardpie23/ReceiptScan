package com.receiptscan.data.local.dao

import androidx.room.*
import com.receiptscan.data.local.entities.LineItem
import kotlinx.coroutines.flow.Flow

@Dao
interface LineItemDao {

    @Query("SELECT * FROM line_items WHERE receiptId = :receiptId")
    fun getLineItemsForReceipt(receiptId: Long): Flow<List<LineItem>>

    @Query("SELECT * FROM line_items WHERE receiptId = :receiptId")
    suspend fun getLineItemsForReceiptSync(receiptId: Long): List<LineItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItem(lineItem: LineItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(lineItems: List<LineItem>)

    @Update
    suspend fun updateLineItem(lineItem: LineItem)

    @Delete
    suspend fun deleteLineItem(lineItem: LineItem)

    @Query("DELETE FROM line_items WHERE receiptId = :receiptId")
    suspend fun deleteLineItemsForReceipt(receiptId: Long)
}
