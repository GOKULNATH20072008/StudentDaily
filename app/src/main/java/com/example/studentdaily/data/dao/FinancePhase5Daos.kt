package com.example.studentdaily.data.dao

import androidx.room.*
import com.example.studentdaily.data.model.CategoryBudgetEntity
import com.example.studentdaily.data.model.PersonEntity
import com.example.studentdaily.data.model.PersonEntryEntity
import com.example.studentdaily.data.model.RecurringTransactionEntity
import com.example.studentdaily.data.model.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryBudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: CategoryBudgetEntity): Long
    @Update suspend fun update(budget: CategoryBudgetEntity)
    @Delete suspend fun delete(budget: CategoryBudgetEntity)
    @Query("SELECT * FROM category_budgets WHERE isEnabled = 1 ORDER BY category ASC")
    fun getEnabledBudgets(): Flow<List<CategoryBudgetEntity>>
    @Query("SELECT * FROM category_budgets ORDER BY category ASC")
    fun getAllBudgets(): Flow<List<CategoryBudgetEntity>>
    @Query("DELETE FROM category_budgets")
    suspend fun deleteAll()
}

@Dao
interface RecurringTransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: RecurringTransactionEntity): Long
    @Update suspend fun update(rule: RecurringTransactionEntity)
    @Delete suspend fun delete(rule: RecurringTransactionEntity)
    @Query("SELECT * FROM recurring_transactions ORDER BY nextDueDate ASC")
    fun getAllRules(): Flow<List<RecurringTransactionEntity>>
    @Query("SELECT * FROM recurring_transactions WHERE isEnabled = 1 AND nextDueDate <= :today ORDER BY nextDueDate ASC")
    fun getDueRules(today: String): Flow<List<RecurringTransactionEntity>>
    @Query("DELETE FROM recurring_transactions")
    suspend fun deleteAll()
}

@Dao
interface PersonDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(person: PersonEntity): Long
    @Update suspend fun update(person: PersonEntity)
    @Delete suspend fun delete(person: PersonEntity)
    @Query("SELECT * FROM persons WHERE isArchived = 0 ORDER BY name ASC")
    fun getActivePersons(): Flow<List<PersonEntity>>
    @Query("DELETE FROM persons")
    suspend fun deleteAll()
}

@Dao
interface PersonEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PersonEntryEntity): Long
    @Update suspend fun update(entry: PersonEntryEntity)
    @Delete suspend fun delete(entry: PersonEntryEntity)
    @Query("SELECT * FROM person_entries ORDER BY date DESC, id DESC")
    fun getAllEntries(): Flow<List<PersonEntryEntity>>
    @Query("SELECT * FROM person_entries WHERE personId = :personId ORDER BY date DESC, id DESC")
    fun getEntriesForPerson(personId: Long): Flow<List<PersonEntryEntity>>
    @Query("DELETE FROM person_entries")
    suspend fun deleteAll()
}

@Dao
interface SavingsGoalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingsGoalEntity): Long
    @Update suspend fun update(goal: SavingsGoalEntity)
    @Delete suspend fun delete(goal: SavingsGoalEntity)
    @Query("SELECT * FROM savings_goals WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getActiveGoals(): Flow<List<SavingsGoalEntity>>
    @Query("DELETE FROM savings_goals")
    suspend fun deleteAll()
}
