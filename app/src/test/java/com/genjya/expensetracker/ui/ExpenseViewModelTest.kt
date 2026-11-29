package com.genjya.expensetracker.ui

import com.genjya.expensetracker.domain.*
import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private lateinit var repository: ExpenseDomainTest.FakeRepository
    private lateinit var viewModel: ExpenseViewModel

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = ExpenseDomainTest.FakeRepository()
        val validator = ExpenseValidator()
        viewModel = ExpenseViewModel(repository, clock, validator, SaveExpenseUseCase(repository, validator, clock), DeleteExpenseUseCase(repository), GetMonthlyExpenseTotalUseCase(), FilterExpensesUseCase())
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun validationErrorsAreMappedToMessages() {
        val result = viewModel.validate("0", " ")
        assertNotNull(result.amountError)
        assertNotNull(result.descriptionError)
        assertTrue(viewModel.validate("12,50", "Lunch").isValid)
    }

    @Test fun stateShowsFilteredListButTotalAcrossCategories() = runTest(dispatcher) {
        val subscription = backgroundScope.launch { viewModel.state.collect {} }
        repository.expenses.value = listOf(expense(1, 1200, Category.Food), expense(2, 350, Category.Health))
        viewModel.selectCategory(Category.Food)
        advanceUntilIdle()
        assertEquals(BigInteger.valueOf(1550), viewModel.state.value.monthlyTotalMinor)
        assertEquals(listOf(1L), viewModel.state.value.expenses.map { it.id })
        subscription.cancel()
    }

    @Test fun saveReportsSuccessAndPersistenceFailures() = runTest(dispatcher) {
        var saved = false
        viewModel.save("12.34", "Coffee", Category.Food, null) { saved = true }
        advanceUntilIdle()
        assertTrue(saved)
        assertFalse(viewModel.saving.value)
        repository.failWrites = true
        saved = false
        viewModel.save("1", "Coffee", Category.Food, null) { saved = true }
        advanceUntilIdle()
        assertFalse(saved)
        assertNotNull(viewModel.error.value)
        assertFalse(viewModel.saving.value)
    }

    @Test fun missingExpenseIsReported() = runTest(dispatcher) {
        val missing = expense(99, 100, Category.Food)
        viewModel.delete(missing)
        advanceUntilIdle()
        assertEquals("This expense no longer exists.", viewModel.error.value)
    }

    private fun expense(id: Long, amount: Long, category: Category) =
        Expense(id, amount, "UAH", category, "Expense", Instant.parse("2026-11-15T00:00:00Z").toEpochMilli())
}
