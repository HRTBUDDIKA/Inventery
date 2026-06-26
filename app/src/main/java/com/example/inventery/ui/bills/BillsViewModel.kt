package com.example.inventery.ui.bills

import android.app.Application
import androidx.lifecycle.*
import com.example.inventery.data.db.AppDatabase
import com.example.inventery.data.model.BillWithItems
import com.example.inventery.data.repository.InventoryRepository
import kotlinx.coroutines.launch

class BillsViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val repo = InventoryRepository(db.productDao(), db.billDao())

    val allBills: LiveData<List<BillWithItems>> = repo.allBillsWithItems.asLiveData()

    private val _selectedDate = MutableLiveData<Long?>(null)

    val filteredBills: LiveData<List<BillWithItems>> = MediatorLiveData<List<BillWithItems>>().apply {
        fun update() {
            val date = _selectedDate.value
            val all = allBills.value ?: emptyList()
            value = if (date == null) all else {
                val cal = java.util.Calendar.getInstance().apply { timeInMillis = date }
                cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                cal.set(java.util.Calendar.MINUTE, 0)
                cal.set(java.util.Calendar.SECOND, 0)
                cal.set(java.util.Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
                val end = cal.timeInMillis
                all.filter { it.bill.createdAt in start until end }
            }
        }
        addSource(allBills) { update() }
        addSource(_selectedDate) { update() }
    }

    fun setDateFilter(ms: Long?) { _selectedDate.value = ms }

    fun getBillWithItems(id: Int) = viewModelScope.run {
        allBills.value?.find { it.bill.id == id }
    }
}