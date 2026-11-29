package com.genjya.expensetracker.data

import com.genjya.expensetracker.domain.Expense
import com.genjya.expensetracker.domain.ExpenseRepository
import com.genjya.expensetracker.domain.WriteOutcome
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.map

@Singleton
class RoomExpenseRepository @Inject constructor(private val dao: ExpenseDao) : ExpenseRepository {
    override fun observeExpenses() = dao.observeAll().map { list -> list.map(ExpenseEntity::toDomain) }
    override suspend fun add(expense: Expense) = dao.insert(expense.toEntity())
    override suspend fun update(expense: Expense) = dao.update(expense.toEntity()).toOutcome()
    override suspend fun delete(expense: Expense) = dao.delete(expense.toEntity()).toOutcome()
    private fun Int.toOutcome() = if (this > 0) WriteOutcome.Updated else WriteOutcome.NotFound
}
