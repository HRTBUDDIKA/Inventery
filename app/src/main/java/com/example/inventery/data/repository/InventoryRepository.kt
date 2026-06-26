package com.example.inventery.data.repository

import com.example.inventery.data.db.BillDao
import com.example.inventery.data.db.ProductDao
import com.example.inventery.data.model.*
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class InventoryRepository(
    private val productDao: ProductDao,
    private val billDao: BillDao
) {

    // ── Products ─────────────────────────────────────────────────────────────

    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val lowStockProducts: Flow<List<Product>> = productDao.getLowStockProducts()

    suspend fun addProduct(product: Product) = productDao.insert(product)
    suspend fun updateProduct(product: Product) = productDao.update(product)
    suspend fun deleteProduct(product: Product) = productDao.delete(product)
    suspend fun getProductByBarcode(barcode: String) = productDao.getByBarcode(barcode)
    fun searchProducts(query: String) = productDao.search(query)

    // ── Bills ─────────────────────────────────────────────────────────────────

    val allBillsWithItems: Flow<List<BillWithItems>> = billDao.getAllBillsWithItems()
    fun getRecentBills(limit: Int = 5) = billDao.getRecentBills(limit)

    suspend fun createBill(
        customerName: String,
        cartItems: List<CartItem>
    ): Bill {
        val count = billDao.getTotalBillCount()
        val billNumber = "BILL-%04d".format(count + 1)
        val total = cartItems.sumOf { it.lineTotal }

        val bill = Bill(
            billNumber = billNumber,
            customerName = customerName.ifBlank { "Walk-in" },
            totalAmount = total
        )

        val billId = billDao.insertBill(bill).toInt()

        val billItems = cartItems.map { ci ->
            BillItem(
                billId = billId,
                productId = ci.product.id,
                productName = ci.product.name,
                barcode = ci.product.barcode,
                unitPrice = ci.product.price,
                quantity = ci.quantity
            )
        }
        billDao.insertBillItems(billItems)

        // Reduce stock
        cartItems.forEach { ci ->
            productDao.decrementStock(ci.product.id, ci.quantity)
        }

        return bill.copy(id = billId)
    }

    suspend fun getBillWithItems(billId: Int) = billDao.getBillWithItems(billId)

    // ── Statement / daily ─────────────────────────────────────────────────────

    fun getBillsForDay(dateMs: Long): Flow<List<BillWithItems>> {
        val (start, end) = dayRange(dateMs)
        return billDao.getBillsByDate(start, end)
    }

    suspend fun getRevenueForDay(dateMs: Long): Double {
        val (start, end) = dayRange(dateMs)
        return billDao.getRevenueForDay(start, end) ?: 0.0
    }

    suspend fun getBillCountForDay(dateMs: Long): Int {
        val (start, end) = dayRange(dateMs)
        return billDao.getBillCountForDay(start, end)
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private fun dayRange(epochMs: Long): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0);      cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        return start to cal.timeInMillis
    }
}