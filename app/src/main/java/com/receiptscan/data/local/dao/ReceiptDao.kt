package com.receiptscan.data.local.dao

import androidx.room.*
import com.receiptscan.data.local.entities.Receipt
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface ReceiptDao {

    @Query("SELECT * FROM receipts ORDER BY createdAt DESC")
    fun getAllReceipts(): Flow<List<Receipt>>

    @Query("SELECT * FROM receipts WHERE id = :id")
    suspend fun getReceiptById(id: Long): Receipt?

    @Query("SELECT * FROM receipts WHERE category = :category ORDER BY createdAt DESC")
    fun getReceiptsByCategory(category: String): Flow<List<Receipt>>

    @Query("SELECT * FROM receipts WHERE jobProject = :jobProject ORDER BY createdAt DESC")
    fun getReceiptsByProject(jobProject: String): Flow<List<Receipt>>

    @Query("SELECT * FROM receipts WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getReceiptsByDateRange(startDate: Date, endDate: Date): Flow<List<Receipt>>

    @Query("SELECT * FROM receipts WHERE vendor LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchReceipts(query: String): Flow<List<Receipt>>

    @Query("SELECT SUM(totalAmount) FROM receipts WHERE date BETWEEN :startDate AND :endDate")
    suspend fun getTotalAmountForPeriod(startDate: Date, endDate: Date): Double?

    @Query("SELECT SUM(totalAmount) FROM receipts WHERE category = :category AND date BETWEEN :startDate AND :endDate")
    suspend fun getTotalAmountByCategory(category: String, startDate: Date, endDate: Date): Double?

    @Query("SELECT DISTINCT category FROM receipts")
    suspend fun getDistinctCategories(): List<String>

    @Query("SELECT DISTINCT jobProject FROM receipts WHERE jobProject != ''")
    suspend fun getDistinctProjects(): List<String>

    @Query("SELECT COUNT(*) FROM receipts")
    suspend fun getReceiptCount(): Int

    @Query("SELECT * FROM receipts WHERE isMatched = 0 ORDER BY createdAt DESC")
    fun getUnmatchedReceipts(): Flow<List<Receipt>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: Receipt): Long

    @Update
    suspend fun updateReceipt(receipt: Receipt)

    @Delete
    suspend fun deleteReceipt(receipt: Receipt)

    @Query("DELETE FROM receipts WHERE id = :id")
    suspend fun deleteReceiptById(id: Long)

    @Query("SELECT * FROM receipts ORDER BY createdAt DESC LIMIT :limit")
    fun getRecentReceipts(limit: Int = 10): Flow<List<Receipt>>
}
