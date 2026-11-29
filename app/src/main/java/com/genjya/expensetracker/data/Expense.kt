package com.genjya.expensetracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Category { Food, Transport, Shopping, Entertainment, Health, Other }

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMinor: Long,
    val currency: String = "UAH",
    val category: Category,
    val description: String,
    val createdAt: Long,
)
