package com.example.inventery.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "bill_items",
    foreignKeys = [ForeignKey(
        entity = Bill::class,
        parentColumns = ["id"],
        childColumns = ["billId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class BillItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val billId: Int,
    val productId: Int,
    val productName: String,
    val barcode: String,
    val unitPrice: Double,
    val quantity: Int,
    val totalPrice: Double = unitPrice * quantity
)
