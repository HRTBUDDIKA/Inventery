package com.example.inventery.ui.statement

import android.app.Application
import androidx.lifecycle.*
import com.example.inventery.data.db.AppDatabase
import com.example.inventery.data.model.BillWithItems
import com.example.inventery.data.repository.InventoryRepository
import kotlinx.coroutines.launch
import java.util.Calendar

class StatementViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val repo = InventoryRepository(db.productDao(), db.billDao())

    val allProducts = repo.allProducts.asLiveData()
    val lowStockProducts = repo.lowStockProducts.asLiveData()
    val recentBills = repo.getRecentBills(5).asLiveData()
    val allBills = repo.allBillsWithItems.asLiveData()

    // ── Selected date for statement ───────────────────────────────────────────
    private val _selectedDateMs = MutableLiveData(todayMs())
    val selectedDateMs: LiveData<Long> = _selectedDateMs

    val dayBills: LiveData<List<BillWithItems>> = _selectedDateMs.switchMap { ms ->
        repo.getBillsForDay(ms).asLiveData()
    }

    // ── Today metrics ─────────────────────────────────────────────────────────
    val todayRevenue = MutableLiveData(0.0)
    val todayBillCount = MutableLiveData(0)

    init {
        refreshTodayMetrics()
    }

    fun refreshTodayMetrics() = viewModelScope.launch {
        todayRevenue.value = repo.getRevenueForDay(todayMs())
        todayBillCount.value = repo.getBillCountForDay(todayMs())
    }

    fun setSelectedDate(ms: Long) { _selectedDateMs.value = ms }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Compute per-product sales count from a bill list */
    fun productSales(bills: List<BillWithItems>): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        bills.forEach { bwi ->
            bwi.items.forEach { item ->
                map[item.productName] = (map[item.productName] ?: 0) + item.quantity
            }
        }
        return map.entries.sortedByDescending { it.value }.associate { it.toPair() }
    }

    /** Last 7-day revenue array for the bar chart */
    fun weeklyRevenue(bills: List<BillWithItems>): List<Float> {
        val now = System.currentTimeMillis()
        return (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_MONTH, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val end = cal.timeInMillis
            bills.filter { it.bill.createdAt in start until end }
                .sumOf { it.bill.totalAmount }.toFloat()
        }
    }

    private fun todayMs(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0);      cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}