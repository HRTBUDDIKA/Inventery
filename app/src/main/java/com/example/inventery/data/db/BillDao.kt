package com.example.inventery.data.db

import androidx.room.*
import com.example.inventery.data.model.Bill
import com.example.inventery.data.model.BillItem
import com.example.inventery.data.model.BillWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {

    @Insert
    suspend fun insertBill(bill: Bill): Long

    @Insert
    suspend fun insertBillItems(items: List<BillItem>)

    @Query("SELECT * FROM bills ORDER BY createdAt DESC")
    fun getAllBills(): Flow<List<Bill>>

    @Transaction
    @Query("SELECT * FROM bills WHERE id = :billId")
    suspend fun getBillWithItems(billId: Int): BillWithItems?

    @Transaction
    @Query("SELECT * FROM bills ORDER BY createdAt DESC")
    fun getAllBillsWithItems(): Flow<List<BillWithItems>>

    // ── Date-filtered queries (pass epoch millis for start/end of day) ────────

    @Transaction
    @Query("""
        SELECT * FROM bills
        WHERE createdAt >= :startMs AND createdAt < :endMs
        ORDER BY createdAt DESC
    """)
    fun getBillsByDate(startMs: Long, endMs: Long): Flow<List<BillWithItems>>

    @Query("""
        SELECT SUM(totalAmount) FROM bills
        WHERE createdAt >= :startMs AND createdAt < :endMs
    """)
    suspend fun getRevenueForDay(startMs: Long, endMs: Long): Double?

    @Query("""
        SELECT COUNT(*) FROM bills
        WHERE createdAt >= :startMs AND createdAt < :endMs
    """)
    suspend fun getBillCountForDay(startMs: Long, endMs: Long): Int

    // ── Last N bills (dashboard) ──────────────────────────────────────────────

    @Transaction
    @Query("SELECT * FROM bills ORDER BY createdAt DESC LIMIT :limit")
    fun getRecentBills(limit: Int = 5): Flow<List<BillWithItems>>

    // ── Next bill number ─────────────────────────────────────────────────────

    @Query("SELECT COUNT(*) FROM bills")
    suspend fun getTotalBillCount(): Int
}