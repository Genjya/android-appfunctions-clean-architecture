package com.genjya.expensetracker.domain

import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class ExpenseDomainTest {
    private val validator = ExpenseValidator()
    private val clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC)

    @Test fun validationRejectsInvalidAmountsAndDescriptionsAndPreservesPrecision() {
        listOf("", "0", "-1", "1.234", "abc", "1e3", "92233720368547758.08").forEach {
            assertTrue("amount: $it", ValidationError.InvalidAmount in validator.validate(it, "Lunch").errors)
        }
        assertTrue(ValidationError.EmptyDescription in validator.validate("12.50", " ").errors)
        assertEquals(1250L, validator.validate("12,50", "Lunch").amountMinor)
        assertEquals(Long.MAX_VALUE, validator.validate("92233720368547758.07", "Lunch").amountMinor)
        assertEquals(1L, validator.validate("0.01", "Lunch").amountMinor)
    }

    @Test fun monthlyTotalHonorsBoundariesZonesAndDoesNotOverflow() {
        val total = GetMonthlyExpenseTotalUseCase()
        val expenses = listOf(expense(1, Long.MAX_VALUE, "2026-10-31T22:30:00Z"), expense(2, Long.MAX_VALUE, "2026-11-30T21:59:59Z"), expense(3, 1, "2026-11-30T22:00:00Z"))
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE).multiply(BigInteger.TWO), total(expenses, YearMonth.of(2026, 11), ZoneId.of("Europe/Kyiv")))
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE).add(BigInteger.ONE), total(expenses, YearMonth.of(2026, 11), ZoneOffset.UTC))
    }

    @Test fun filteringReturnsMatchingOrAllExpenses() {
        val items = listOf(expense(1, 1), expense(2, 2).copy(category = Category.Health))
        val filter = FilterExpensesUseCase()
        assertEquals(listOf(items[1]), filter(items, Category.Health))
        assertEquals(items, filter(items, null))
    }

    @Test fun saveAndDeleteWorkWithoutViewModelAndReportMissing() = runTest {
        val repo = FakeRepository()
        val save = SaveExpenseUseCase(repo, validator, clock)
        val delete = DeleteExpenseUseCase(repo)
        assertTrue(save("0", "", Category.Food, null) is SaveExpenseResult.Invalid)
        assertTrue(repo.expenses.value.isEmpty())
        assertEquals(SaveExpenseResult.Saved, save("12.34", " Coffee ", Category.Food, null))
        val original = repo.expenses.value.single()
        assertEquals(1234L, original.amountMinor)
        assertEquals("Coffee", original.description)
        assertEquals("UAH", original.currency)
        assertEquals(clock.millis(), original.createdAt)
        assertEquals(SaveExpenseResult.Saved, save("20", "Bus", Category.Transport, original))
        val edited = repo.expenses.value.single()
        assertEquals(original.id, edited.id)
        assertEquals(original.createdAt, edited.createdAt)
        assertEquals(2000L, edited.amountMinor)
        assertEquals(WriteOutcome.Updated, delete(edited))
        assertEquals(WriteOutcome.NotFound, delete(edited))
        assertEquals(SaveExpenseResult.NotFound, save("1", "Gone", Category.Other, edited))
    }

    @Test fun persistenceFailuresPropagateToCaller() = runTest {
        val repo = FakeRepository().apply { failWrites = true }
        val failure = runCatching { SaveExpenseUseCase(repo, validator, clock)("1", "Test", Category.Food, null) }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        val deleteFailure = runCatching { DeleteExpenseUseCase(repo)(expense(1, 100)) }.exceptionOrNull()
        assertTrue(deleteFailure is IllegalStateException)
        val updateFailure = runCatching { SaveExpenseUseCase(repo, validator, clock)("1", "Test", Category.Food, expense(1, 100)) }.exceptionOrNull()
        assertTrue(updateFailure is IllegalStateException)
    }

    private fun expense(id: Long, amount: Long, date: String = "2026-11-15T00:00:00Z") = Expense(id, amount, "UAH", Category.Food, "Expense", Instant.parse(date).toEpochMilli())

    class FakeRepository : ExpenseRepository {
        val expenses = MutableStateFlow<List<Expense>>(emptyList())
        var failWrites = false
        override fun observeExpenses() = expenses
        override suspend fun add(expense: Expense) { check(!failWrites); expenses.value = expenses.value + expense.copy(id = 1) }
        override suspend fun update(expense: Expense): WriteOutcome {
            check(!failWrites)
            if (expenses.value.none { it.id == expense.id }) return WriteOutcome.NotFound
            expenses.value = expenses.value.map { if (it.id == expense.id) expense else it }
            return WriteOutcome.Updated
        }
        override suspend fun delete(expense: Expense): WriteOutcome {
            check(!failWrites)
            if (expenses.value.none { it.id == expense.id }) return WriteOutcome.NotFound
            expenses.value = expenses.value.filterNot { it.id == expense.id }
            return WriteOutcome.Updated
        }
    }
}
