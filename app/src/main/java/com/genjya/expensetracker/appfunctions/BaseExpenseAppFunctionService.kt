package com.genjya.expensetracker.appfunctions

import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.genjya.expensetracker.domain.Category
import com.genjya.expensetracker.domain.SaveExpenseResult
import com.genjya.expensetracker.domain.SaveExpenseUseCase
import com.genjya.expensetracker.domain.ValidationError
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Details of a new expense in Ukrainian hryvnias.
 *
 * @property amount Amount in hryvnias as decimal text, for example "120.50".
 * @property description Short description of the purchase.
 * @property category One of Food, Transport, Shopping, Entertainment, Health, or Other.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class AddExpenseParams(val amount: String, val description: String, val category: String)

@AndroidEntryPoint
@AppFunctionServiceEntryPoint(
    serviceName = "ExpenseAppFunctionService",
    appFunctionXmlFileName = "expense_app_function_service",
)
abstract class BaseExpenseAppFunctionService : AppFunctionService() {
    @Inject internal lateinit var saveExpense: SaveExpenseUseCase

    /**
     * Records one new expense locally when the user asks to log a purchase in UAH.
     *
     * @param params Amount, description, and category for the new expense.
     * @return A confirmation that the expense was saved.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addExpense(params: AddExpenseParams): String {
        val category = Category.entries.firstOrNull {
            it.name.equals(params.category.trim(), ignoreCase = true)
        } ?: throw AppFunctionInvalidArgumentException(
            "Choose a supported category: ${Category.entries.joinToString { it.name }}.",
        )

        val result = try {
            withContext(Dispatchers.IO) {
                saveExpense(params.amount, params.description, category, original = null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            throw AppFunctionAppUnknownException("Could not save the expense.")
        }

        return when (result) {
            SaveExpenseResult.Saved -> "Expense saved."
            SaveExpenseResult.NotFound -> throw AppFunctionAppUnknownException("Could not save the expense.")
            is SaveExpenseResult.Invalid -> {
                val message = result.errors.joinToString(" ") {
                    when (it) {
                        ValidationError.InvalidAmount -> "Enter a positive UAH amount with at most two decimal places."
                        ValidationError.EmptyDescription -> "Enter a description."
                    }
                }
                throw AppFunctionInvalidArgumentException(message)
            }
        }
    }
}
