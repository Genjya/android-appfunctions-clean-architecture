package com.genjya.expensetracker.domain

import kotlinx.coroutines.flow.Flow

enum class WriteOutcome { Updated, NotFound }

interface ExpenseRepository {
    fun observeExpenses(): Flow<List<Expense>>
    suspend fun add(expense: Expense)
    suspend fun update(expense: Expense): WriteOutcome
    suspend fun delete(expense: Expense): WriteOutcome
}
