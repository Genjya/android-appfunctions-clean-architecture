package com.genjya.expensetracker.data

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {
    fun observeExpenses(): Flow<List<Expense>>
    suspend fun add(expense: Expense)
    suspend fun update(expense: Expense)
    suspend fun delete(expense: Expense)
}

@Singleton
class RoomExpenseRepository @Inject constructor(private val dao: ExpenseDao) : ExpenseRepository {
    override fun observeExpenses() = dao.observeAll()
    override suspend fun add(expense: Expense) = dao.insert(expense)
    override suspend fun update(expense: Expense) = dao.update(expense)
    override suspend fun delete(expense: Expense) = dao.delete(expense)
}
