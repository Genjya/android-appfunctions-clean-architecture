package com.genjya.expensetracker.data

import android.content.Context
import androidx.room.Room
import com.genjya.expensetracker.domain.*
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun bindRepository(repository: RoomExpenseRepository): ExpenseRepository
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): ExpenseDatabase =
        Room.databaseBuilder(context, ExpenseDatabase::class.java, "expenses.db").build()
    @Provides fun dao(database: ExpenseDatabase): ExpenseDao = database.expenseDao()
    @Provides fun clock(): Clock = Clock.systemDefaultZone()
    @Provides fun validator() = ExpenseValidator()
    @Provides fun saveExpense(repository: ExpenseRepository, validator: ExpenseValidator, clock: Clock) = SaveExpenseUseCase(repository, validator, clock)
    @Provides fun deleteExpense(repository: ExpenseRepository) = DeleteExpenseUseCase(repository)
    @Provides fun monthlyTotal() = GetMonthlyExpenseTotalUseCase()
    @Provides fun filterExpenses() = FilterExpensesUseCase()
}
