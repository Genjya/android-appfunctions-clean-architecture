package com.genjya.expensetracker.ui

import com.genjya.expensetracker.data.Category
import com.genjya.expensetracker.data.Expense
import com.genjya.expensetracker.data.ExpenseRepository
import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC)
    private lateinit var repository: FakeRepository
    private lateinit var viewModel: ExpenseViewModel

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeRepository()
        viewModel = ExpenseViewModel(repository, clock)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun validationRejectsInvalidAmountsAndBlankDescriptions() {
        listOf("", "0", "-1", "1.234", "abc", "1e3", "92233720368547758.08").forEach {
            assertNotNull("amount: $it", viewModel.validate(it, "Lunch").amountError)
        }
        assertNotNull(viewModel.validate("12.50", "  ").descriptionError)
        assertTrue(viewModel.validate("12,50", "Lunch").isValid)
    }

    @Test fun monthlyTotalUsesAllCategoriesAndCurrentMonthOnly() = runTest(dispatcher) {
        val subscription = backgroundScope.launch { viewModel.state.collect {} }
        repository.expenses.value = listOf(
            expense(1, 1200, Category.Food, "2026-11-01T00:00:00Z"),
            expense(2, 350, Category.Health, "2026-11-30T23:59:59Z"),
            expense(3, 900, Category.Food, "2026-10-31T23:59:59Z"),
            expense(4, 400, Category.Food, "2026-12-01T00:00:00Z"),
        )
        viewModel.selectCategory(Category.Food)
        advanceUntilIdle()
        assertEquals(BigInteger.valueOf(1550), viewModel.state.value.monthlyTotalMinor)
        assertEquals(listOf(1L, 3L, 4L), viewModel.state.value.expenses.map { it.id })
        subscription.cancel()
    }

    @Test fun categoryFilterCanBeCleared() = runTest(dispatcher) {
        val subscription = backgroundScope.launch { viewModel.state.collect {} }
        repository.expenses.value = listOf(expense(1, 100, Category.Food), expense(2, 200, Category.Transport))
        viewModel.selectCategory(Category.Transport)
        advanceUntilIdle()
        assertEquals(listOf(2L), viewModel.state.value.expenses.map { it.id })
        viewModel.selectCategory(null)
        advanceUntilIdle()
        assertEquals(2, viewModel.state.value.expenses.size)
        subscription.cancel()
    }

    @Test fun addAndEditPersistValidatedValuesAndPreserveIdentityAndTimestamp() = runTest(dispatcher) {
        var saved = false
        assertTrue(viewModel.save("12.34", "  Coffee  ", Category.Food, null) { saved = true }.isValid)
        advanceUntilIdle()
        assertTrue(saved)
        val added = repository.expenses.value.single()
        assertEquals(1234L, added.amountMinor)
        assertEquals("Coffee", added.description)
        assertEquals("UAH", added.currency)
        assertEquals(clock.millis(), added.createdAt)
        viewModel.save("20", "Bus", Category.Transport, added) {}
        advanceUntilIdle()
        val edited = repository.expenses.value.single()
        assertEquals(added.id, edited.id)
        assertEquals(added.createdAt, edited.createdAt)
        assertEquals(2000L, edited.amountMinor)
        assertEquals(Category.Transport, edited.category)
        assertFalse(viewModel.save("0", "", Category.Food, null) {}.isValid)
        advanceUntilIdle()
        assertEquals(listOf(edited), repository.expenses.value)
    }

    private fun expense(id: Long, amount: Long, category: Category, date: String = "2026-11-15T00:00:00Z") =
        Expense(id, amount, "UAH", category, "Expense $id", Instant.parse(date).toEpochMilli())

    private class FakeRepository : ExpenseRepository {
        val expenses = MutableStateFlow<List<Expense>>(emptyList())
        override fun observeExpenses() = expenses
        override suspend fun add(expense: Expense) { expenses.value = expenses.value + expense.copy(id = 1) }
        override suspend fun update(expense: Expense) { expenses.value = expenses.value.map { if (it.id == expense.id) expense else it } }
        override suspend fun delete(expense: Expense) { expenses.value = expenses.value.filterNot { it.id == expense.id } }
    }
}
