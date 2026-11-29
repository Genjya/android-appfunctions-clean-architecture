package com.genjya.expensetracker.domain

import java.math.BigDecimal

enum class ValidationError { InvalidAmount, EmptyDescription }

data class ValidationResult(val amountMinor: Long?, val errors: Set<ValidationError>) {
    val isValid: Boolean get() = errors.isEmpty()
}

class ExpenseValidator {
    fun validate(amount: String, description: String): ValidationResult {
        val normalized = amount.trim().replace(',', '.')
        val minor = if (normalized.matches(Regex("[0-9]+([.][0-9]{1,2})?"))) {
            try { BigDecimal(normalized).movePointRight(2).longValueExact() }
            catch (_: ArithmeticException) { null }
        } else null
        val errors = buildSet {
            if (minor == null || minor <= 0) add(ValidationError.InvalidAmount)
            if (description.trim().isEmpty()) add(ValidationError.EmptyDescription)
        }
        return ValidationResult(minor, errors)
    }
}
