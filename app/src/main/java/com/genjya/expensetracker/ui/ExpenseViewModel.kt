package com.genjya.expensetracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genjya.expensetracker.domain.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigInteger
import java.time.Clock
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
    private val validator: ExpenseValidator,
    private val saveExpense: SaveExpenseUseCase,
    private val deleteExpense: DeleteExpenseUseCase,
    private val monthlyTotal: GetMonthlyExpenseTotalUseCase,
    private val filterExpenses: FilterExpensesUseCase,
) : ViewModel() {
    private val category = MutableStateFlow<Category?>(null)
    private val currentMonth = MutableStateFlow(YearMonth.now(clock))
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving

    val state = combine(repository.observeExpenses(), category, currentMonth) { expenses, filter, month ->
        ExpenseUiState(
            expenses = filterExpenses(expenses, filter),
            selectedCategory = filter,
            monthlyTotalMinor = monthlyTotal(expenses, month, clock.zone),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExpenseUiState())

    fun selectCategory(value: Category?) { category.value = value }
    fun refreshMonth() { currentMonth.value = YearMonth.now(clock) }
    fun clearError() { _error.value = null }

    fun validate(amount: String, description: String): ExpenseValidation =
        validationMessages(validator.validate(amount, description).errors)

    private fun validationMessages(errors: Set<ValidationError>) = ExpenseValidation(
        amountError = if (ValidationError.InvalidAmount in errors) "Enter an amount greater than zero with up to 2 decimal places" else null,
        descriptionError = if (ValidationError.EmptyDescription in errors) "Enter a description" else null,
    )

    fun save(amount: String, description: String, category: Category, original: Expense?, onSaved: () -> Unit): ExpenseValidation {
        val validation = validate(amount, description)
        if (!validation.isValid || _saving.value) return validation
        _saving.value = true
        viewModelScope.launch {
            try {
                when (saveExpense(amount, description, category, original)) {
                    SaveExpenseResult.Saved -> onSaved()
                    SaveExpenseResult.NotFound -> _error.value = "This expense no longer exists."
                    is SaveExpenseResult.Invalid -> _error.value = "Could not save the expense. Please check the input."
                }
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
            try {
                if (deleteExpense(expense) == WriteOutcome.NotFound) _error.value = "This expense no longer exists."
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _error.value = "Could not delete the expense. Please try again."
            }
        }
    }
}
