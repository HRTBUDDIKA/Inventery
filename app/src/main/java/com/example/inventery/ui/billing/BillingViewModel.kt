package com.example.inventery.ui.billing

import android.app.Application
import androidx.lifecycle.*
import com.example.inventery.data.db.AppDatabase
import com.example.inventery.data.model.CartItem
import com.example.inventery.data.model.Product
import com.example.inventery.data.repository.InventoryRepository
import kotlinx.coroutines.launch

class BillingViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val repo = InventoryRepository(db.productDao(), db.billDao())

    // ── Cart ─────────────────────────────────────────────────────────────────
    private val _cartItems = MutableLiveData<MutableList<CartItem>>(mutableListOf())
    val cartItems: LiveData<MutableList<CartItem>> = _cartItems

    val cartTotal: LiveData<Double> = _cartItems.map { it.sumOf { ci -> ci.lineTotal } }
    val cartItemCount: LiveData<Int> = _cartItems.map { it.sumOf { ci -> ci.quantity } }

    // ── Scan result ───────────────────────────────────────────────────────────
    private val _scanResult = MutableLiveData<ScanResult>()
    val scanResult: LiveData<ScanResult> = _scanResult

    sealed class ScanResult {
        data class Found(val product: Product) : ScanResult()
        data class NotFound(val barcode: String) : ScanResult()
        object Duplicate : ScanResult()          // item already in cart (qty bumped)
    }

    // ── Bill finalised ────────────────────────────────────────────────────────
    private val _billFinalized = MutableLiveData<String?>()
    val billFinalized: LiveData<String?> = _billFinalized

    // ── Operations ────────────────────────────────────────────────────────────

    fun lookupBarcode(barcode: String) = viewModelScope.launch {
        val product = repo.getProductByBarcode(barcode)
        if (product == null) {
            _scanResult.value = ScanResult.NotFound(barcode)
        } else {
            addToCart(product)
        }
    }

    fun addToCart(product: Product) {
        val list = _cartItems.value ?: mutableListOf()
        val existing = list.find { it.product.barcode == product.barcode }
        if (existing != null) {
            existing.quantity++
            _scanResult.value = ScanResult.Duplicate
        } else {
            list.add(CartItem(product))
            _scanResult.value = ScanResult.Found(product)
        }
        _cartItems.value = list
    }

    fun incrementQty(barcode: String) {
        val list = _cartItems.value ?: return
        list.find { it.product.barcode == barcode }?.let { it.quantity++ }
        _cartItems.value = list
    }

    fun decrementQty(barcode: String) {
        val list = _cartItems.value ?: return
        val item = list.find { it.product.barcode == barcode }
        if (item != null) {
            item.quantity--
            if (item.quantity <= 0) list.remove(item)
        }
        _cartItems.value = list
    }

    fun removeFromCart(barcode: String) {
        val list = _cartItems.value ?: return
        list.removeAll { it.product.barcode == barcode }
        _cartItems.value = list
    }

    fun clearCart() {
        _cartItems.value = mutableListOf()
        _billFinalized.value = null
    }

    fun finalizeBill(customerName: String) = viewModelScope.launch {
        val items = _cartItems.value ?: return@launch
        if (items.isEmpty()) return@launch
        val bill = repo.createBill(customerName, items)
        _billFinalized.value = bill.billNumber
        clearCart()
    }
}