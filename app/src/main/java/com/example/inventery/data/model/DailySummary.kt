package com.example.inventery.data.model

data class DailySummary(
    val date: String,
    val totalRevenue: Double,
    val billCount: Int,
    val itemsSold: Int
)