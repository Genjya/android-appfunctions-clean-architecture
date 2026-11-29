package com.genjya.expensetracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genjya.expensetracker.data.Category
import com.genjya.expensetracker.data.Expense
import com.genjya.expensetracker.data.ExpenseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExpenseUiState(
    val expenses: List<Expense> = emptyList(),
    val selectedCategory: Category? = null,
    val monthlyTotalMinor: BigInteger = BigInteger.ZERO,
)

data class ExpenseValidation(val amountError: String? = null, val descriptionError: String? = null) {
    val isValid: Boolean get() = amountError == null && descriptionError == null
}

@HiltViewModel
class ExpenseViewModel @Inject constructor(
    private val repository: ExpenseRepository,
    private val clock: Clock,
) : ViewModel() {
    private val category = MutableStateFlow<Category?>(null)
    private val currentMonth = MutableStateFlow(YearMonth.now(clock))
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving

    val state = combine(repository.observeExpenses(), category, currentMonth) { expenses, filter, month ->
        ExpenseUiState(
            expenses = expenses.filter { filter == null || it.category == filter },
            selectedCategory = filter,
            monthlyTotalMinor = expenses.asSequence()
                .filter { YearMonth.from(Instant.ofEpochMilli(it.createdAt).atZone(clock.zone)) == month }
                .fold(BigInteger.ZERO) { total, expense -> total + BigInteger.valueOf(expense.amountMinor) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExpenseUiState())

    fun selectCategory(value: Category?) { category.value = value }
    fun refreshMonth() { currentMonth.value = YearMonth.now(clock) }
    fun clearError() { _error.value = null }

    fun validate(amount: String, description: String): ExpenseValidation {
        val minor = parseAmount(amount)
        return ExpenseValidation(
            amountError = if (minor == null || minor <= 0) "Enter an amount greater than zero with up to 2 decimal places" else null,
            descriptionError = if (description.trim().isEmpty()) "Enter a description" else null,
        )
    }

    private fun parseAmount(value: String): Long? = try {
        val normalized = value.trim().replace(',', '.')
        if (!normalized.matches(Regex("[0-9]+([.][0-9]{1,2})?"))) null
        else BigDecimal(normalized).movePointRight(2).longValueExact()
    } catch (_: ArithmeticException) { null }

    fun save(amount: String, description: String, category: Category, original: Expense?, onSaved: () -> Unit): ExpenseValidation {
        val validation = validate(amount, description)
        if (!validation.isValid || _saving.value) return validation
        val expense = Expense(
            id = original?.id ?: 0,
            amountMinor = requireNotNull(parseAmount(amount)),
            currency = original?.currency ?: "UAH",
            category = category,
            description = description.trim(),
            createdAt = original?.createdAt ?: clock.millis(),
        )
        _saving.value = true
        viewModelScope.launch {
            try {
                if (original == null) repository.add(expense) else repository.update(expense)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _error.value = "Could not save the expense. Please try again."
            } finally { _saving.value = false }
        }
        return validation
    }

    fun delete(expense: Expense) {
        viewModelScope.launch {
            try { repository.delete(expense) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { _error.value = "Could not delete the expense. Please try again." }
        }
    }
}
