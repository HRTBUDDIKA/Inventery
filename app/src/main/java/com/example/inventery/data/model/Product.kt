package com.example.inventery.data.model


import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
     @PrimaryKey(autoGenerate = true) val id: Int = 0,
     val barcode: String,
     val name: String,
     val category: String = "General",
     val price: Double,
     val stock: Int,
     val unit: String = "pcs",
     val createdAt: Long = System.currentTimeMillis()
)
