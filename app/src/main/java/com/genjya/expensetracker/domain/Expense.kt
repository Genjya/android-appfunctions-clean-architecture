package com.genjya.expensetracker.domain

enum class Category { Food, Transport, Shopping, Entertainment, Health, Other }

data class Expense(
    val id: Long = 0,
    val amountMinor: Long,
    val currency: String = "UAH",
    val category: Category,
    val description: String,
    val createdAt: Long,
)
