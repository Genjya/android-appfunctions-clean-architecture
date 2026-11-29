package com.genjya.expensetracker.data

import com.genjya.expensetracker.domain.Category
import com.genjya.expensetracker.domain.Expense
import com.genjya.expensetracker.domain.WriteOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomExpenseRepositoryTest {
    @Test fun mapsAllFieldsAndReportsRowsChanged() = runTest {
        val dao = FakeDao()
        val repository = RoomExpenseRepository(dao)
        val expense = Expense(42, 12345, "UAH", Category.Transport, "Train", 123456789)
        repository.add(expense)
        assertEquals(expense, repository.observeExpenses().first().single())
        assertEquals(expense.toEntity(), dao.items.value.single())
        dao.rowsChanged = 1
        assertEquals(WriteOutcome.Updated, repository.update(expense))
        assertEquals(WriteOutcome.Updated, repository.delete(expense))
        dao.rowsChanged = 0
        assertEquals(WriteOutcome.NotFound, repository.update(expense))
        assertEquals(WriteOutcome.NotFound, repository.delete(expense))
    }

    private class FakeDao : ExpenseDao {
        val items = MutableStateFlow<List<ExpenseEntity>>(emptyList())
        var rowsChanged = 0
        override fun observeAll() = items
        override suspend fun insert(expense: ExpenseEntity) { items.value = items.value + expense }
        override suspend fun update(expense: ExpenseEntity) = rowsChanged
        override suspend fun delete(expense: ExpenseEntity) = rowsChanged
    }
}
