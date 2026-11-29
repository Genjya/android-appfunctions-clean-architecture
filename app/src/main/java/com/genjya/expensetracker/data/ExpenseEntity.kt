package com.genjya.expensetracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.genjya.expensetracker.domain.Category
import com.genjya.expensetracker.domain.Expense

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMinor: Long,
    val currency: String = "UAH",
    val category: Category,
    val description: String,
    val createdAt: Long,
)

fun ExpenseEntity.toDomain() = Expense(id, amountMinor, currency, category, description, createdAt)
fun Expense.toEntity() = ExpenseEntity(id, amountMinor, currency, category, description, createdAt)
