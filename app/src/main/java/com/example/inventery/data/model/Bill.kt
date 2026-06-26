package com.example.inventery.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val billNumber: String,          // e.g. "BILL-0001"
    val customerName: String = "Walk-in",
    val totalAmount: Double,
    val createdAt: Long = System.currentTimeMillis()
)
