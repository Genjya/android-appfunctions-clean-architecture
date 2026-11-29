package com.genjya.expensetracker.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Insert suspend fun insert(expense: ExpenseEntity)
    @Update suspend fun update(expense: ExpenseEntity): Int
    @Delete suspend fun delete(expense: ExpenseEntity): Int
}

@Database(entities = [ExpenseEntity::class], version = 1, exportSchema = false)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
}
