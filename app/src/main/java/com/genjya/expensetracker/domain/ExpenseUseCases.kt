package com.genjya.expensetracker.domain

import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

sealed interface SaveExpenseResult {
    data object Saved : SaveExpenseResult
    data object NotFound : SaveExpenseResult
    data class Invalid(val errors: Set<ValidationError>) : SaveExpenseResult
}

class SaveExpenseUseCase(
    private val repository: ExpenseRepository,
    private val validator: ExpenseValidator,
    private val clock: Clock,
) {
    suspend operator fun invoke(amount: String, description: String, category: Category, original: Expense?): SaveExpenseResult {
        val validation = validator.validate(amount, description)
        if (!validation.isValid) return SaveExpenseResult.Invalid(validation.errors)
        val expense = Expense(
            id = original?.id ?: 0,
            amountMinor = requireNotNull(validation.amountMinor),
            currency = original?.currency ?: "UAH",
            category = category,
            description = description.trim(),
            createdAt = original?.createdAt ?: clock.millis(),
        )
        if (original == null) {
            repository.add(expense)
            return SaveExpenseResult.Saved
        }
        return when (repository.update(expense)) {
            WriteOutcome.Updated -> SaveExpenseResult.Saved
            WriteOutcome.NotFound -> SaveExpenseResult.NotFound
        }
    }
}

class DeleteExpenseUseCase(private val repository: ExpenseRepository) {
    suspend operator fun invoke(expense: Expense): WriteOutcome = repository.delete(expense)
}

class GetMonthlyExpenseTotalUseCase {
    operator fun invoke(expenses: List<Expense>, month: YearMonth, zone: ZoneId): BigInteger =
        expenses.asSequence()
            .filter { YearMonth.from(Instant.ofEpochMilli(it.createdAt).atZone(zone)) == month }
            .fold(BigInteger.ZERO) { total, expense -> total + BigInteger.valueOf(expense.amountMinor) }
}

class FilterExpensesUseCase {
    operator fun invoke(expenses: List<Expense>, category: Category?): List<Expense> =
        expenses.filter { category == null || it.category == category }
}
