package com.example.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.CustomCategory
import com.example.data.model.Debt
import com.example.data.model.DebtPayment
import com.example.data.model.SavingsGoal
import com.example.data.model.SavingsLog
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.model.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}

@Dao
interface CustomCategoryDao {
    @Query("SELECT * FROM custom_categories")
    fun getAllCustomCategories(): Flow<List<CustomCategory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCategory(category: CustomCategory): Long

    @Delete
    suspend fun deleteCustomCategory(category: CustomCategory)
    
    @Query("DELETE FROM custom_categories")
    suspend fun clearAll()
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_lists ORDER BY createdAt DESC")
    fun getAllLists(): Flow<List<ShoppingList>>

    @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY id ASC")
    fun getItemsForList(listId: Long): Flow<List<ShoppingItem>>

    @Query("SELECT * FROM shopping_items WHERE listId = :listId")
    suspend fun getItemsForListSync(listId: Long): List<ShoppingItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(shoppingList: ShoppingList): Long

    @Update
    suspend fun updateList(shoppingList: ShoppingList)

    @Delete
    suspend fun deleteList(shoppingList: ShoppingList)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ShoppingItem): Long

    @Update
    suspend fun updateItem(item: ShoppingItem)

    @Delete
    suspend fun deleteItem(item: ShoppingItem)

    @Query("DELETE FROM shopping_items WHERE listId = :listId")
    suspend fun deleteItemsForList(listId: Long)
    
    @Query("SELECT * FROM shopping_lists")
    suspend fun getAllListsSync(): List<ShoppingList>

    @Query("DELETE FROM shopping_lists")
    suspend fun clearAllLists()

    @Query("DELETE FROM shopping_items")
    suspend fun clearAllItems()
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY date DESC")
    fun getAllDebts(): Flow<List<Debt>>

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun getDebtById(id: Long): Debt?

    @Query("SELECT * FROM debt_payments WHERE debtId = :debtId ORDER BY timestamp DESC")
    fun getPaymentsForDebt(debtId: Long): Flow<List<DebtPayment>>

    @Query("SELECT * FROM debt_payments WHERE debtId = :debtId")
    suspend fun getPaymentsForDebtSync(debtId: Long): List<DebtPayment>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: Debt): Long

    @Update
    suspend fun updateDebt(debt: Debt)

    @Delete
    suspend fun deleteDebt(debt: Debt)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: DebtPayment): Long

    @Delete
    suspend fun deletePayment(payment: DebtPayment)

    @Query("DELETE FROM debt_payments WHERE debtId = :debtId")
    suspend fun deletePaymentsForDebt(debtId: Long)
    
    @Query("SELECT * FROM debts")
    suspend fun getAllDebtsSync(): List<Debt>

    @Query("DELETE FROM debts")
    suspend fun clearAllDebts()

    @Query("DELETE FROM debt_payments")
    suspend fun clearAllPayments()
}

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings_goals ORDER BY deadline ASC")
    fun getAllGoals(): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getGoalById(id: Long): SavingsGoal?

    @Query("SELECT * FROM savings_logs WHERE goalId = :goalId ORDER BY timestamp DESC")
    fun getLogsForGoal(goalId: Long): Flow<List<SavingsLog>>

    @Query("SELECT * FROM savings_logs WHERE goalId = :goalId")
    suspend fun getLogsForGoalSync(goalId: Long): List<SavingsLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoal): Long

    @Update
    suspend fun updateGoal(goal: SavingsGoal)

    @Delete
    suspend fun deleteGoal(goal: SavingsGoal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SavingsLog): Long

    @Delete
    suspend fun deleteLog(log: SavingsLog)

    @Query("DELETE FROM savings_logs WHERE goalId = :goalId")
    suspend fun deleteLogsForGoal(goalId: Long)
    
    @Query("SELECT * FROM savings_goals")
    suspend fun getAllGoalsSync(): List<SavingsGoal>

    @Query("DELETE FROM savings_goals")
    suspend fun clearAllGoals()

    @Query("DELETE FROM savings_logs")
    suspend fun clearAllLogs()
}

@Database(
    entities = [
        Transaction::class,
        CustomCategory::class,
        ShoppingList::class,
        ShoppingItem::class,
        Debt::class,
        DebtPayment::class,
        SavingsGoal::class,
        SavingsLog::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun customCategoryDao(): CustomCategoryDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun debtDao(): DebtDao
    abstract fun savingsDao(): SavingsDao
}
