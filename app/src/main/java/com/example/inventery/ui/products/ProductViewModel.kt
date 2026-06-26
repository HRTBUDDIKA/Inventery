package com.example.inventery.ui.products

import android.app.Application
import androidx.lifecycle.*
import com.example.inventery.data.db.AppDatabase
import com.example.inventery.data.model.Product
import com.example.inventery.data.repository.InventoryRepository
import com.example.inventery.util.BarcodeGenerator
import kotlinx.coroutines.launch

class ProductViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val repo = InventoryRepository(db.productDao(), db.billDao())

    val allProducts = repo.allProducts.asLiveData()
    val lowStockProducts = repo.lowStockProducts.asLiveData()

    private val _searchQuery = MutableLiveData("")
    val searchResults = _searchQuery.switchMap { q ->
        if (q.isBlank()) repo.allProducts.asLiveData()
        else repo.searchProducts(q).asLiveData()
    }

    fun setSearchQuery(q: String) { _searchQuery.value = q }

    fun addProduct(product: Product) = viewModelScope.launch { repo.addProduct(product) }
    fun updateProduct(product: Product) = viewModelScope.launch { repo.updateProduct(product) }
    fun deleteProduct(product: Product) = viewModelScope.launch { repo.deleteProduct(product) }

    fun generateBarcode() = BarcodeGenerator.generateBarcode()
}