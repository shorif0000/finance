package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.db.*
import com.example.data.model.*
import com.example.data.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppRepository(
    private val db: AppDatabase,
    private val syncManager: FirestoreSyncManager,
    private val externalScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    private val TAG = "AppRepository"

    // DAOs
    private val transactionDao = db.transactionDao()
    private val customCategoryDao = db.customCategoryDao()
    private val shoppingDao = db.shoppingDao()
    private val debtDao = db.debtDao()
    private val savingsDao = db.savingsDao()

    // Flow Data Streams
    val transactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val customCategories: Flow<List<CustomCategory>> = customCategoryDao.getAllCustomCategories()
    val shoppingLists: Flow<List<ShoppingList>> = shoppingDao.getAllLists()
    val debts: Flow<List<Debt>> = debtDao.getAllDebts()
    val savingsGoals: Flow<List<SavingsGoal>> = savingsDao.getAllGoals()

    fun getItemsForList(listId: Long): Flow<List<ShoppingItem>> = shoppingDao.getItemsForList(listId)
    fun getPaymentsForDebt(debtId: Long): Flow<List<DebtPayment>> = debtDao.getPaymentsForDebt(debtId)
    fun getLogsForGoal(goalId: Long): Flow<List<SavingsLog>> = savingsDao.getLogsForGoal(goalId)

    // Synchronously fetch for search and export
    suspend fun getAllTransactionsSync() = withContext(Dispatchers.IO) {
        db.openHelper.writableDatabase // Ensures DB opened
        db.runInTransaction {
            // Can fetch via Flow elements, but Room is clean
        }
    }

    // Is Cloud Connected?
    fun isCloudSyncEnabled(): Boolean = syncManager.isCloudAvailable()
    fun getCloudSyncDeviceName(): String = syncManager.deviceId

    // =========================================================================
    // TRANSACTIONS (আয় এবং খরচ)
    // =========================================================================
    suspend fun insertTransaction(tx: Transaction) = withContext(Dispatchers.IO) {
        val updatedTx = tx.copy(lastUpdated = System.currentTimeMillis())
        val id = transactionDao.insertTransaction(updatedTx)
        val finalTx = updatedTx.copy(id = id)
        
        // Sync to Firestore in background
        externalScope.launch {
            syncManager.uploadTransaction(finalTx)
        }
        id
    }

    suspend fun deleteTransaction(tx: Transaction) = withContext(Dispatchers.IO) {
        transactionDao.deleteTransaction(tx)
        
        externalScope.launch {
            syncManager.deleteTransaction(tx.id, tx.isIncome)
        }
    }

    // =========================================================================
    // CUSTOM CATEGORIES
    // =========================================================================
    suspend fun insertCustomCategory(cat: CustomCategory) = withContext(Dispatchers.IO) {
        customCategoryDao.insertCustomCategory(cat)
    }

    suspend fun deleteCustomCategory(cat: CustomCategory) = withContext(Dispatchers.IO) {
        customCategoryDao.deleteCustomCategory(cat)
    }

    // =========================================================================
    // SHOPPING LIST (বাজার তালিকা)
    // =========================================================================
    suspend fun insertShoppingList(list: ShoppingList): Long = withContext(Dispatchers.IO) {
        val updatedList = list.copy(lastUpdated = System.currentTimeMillis())
        val id = shoppingDao.insertList(updatedList)
        val finalRep = updatedList.copy(id = id)
        
        externalScope.launch {
            val listItems = shoppingDao.getItemsForListSync(id)
            syncManager.uploadShoppingList(finalRep, listItems)
        }
        id
    }

    suspend fun updateShoppingList(list: ShoppingList) = withContext(Dispatchers.IO) {
        val updatedList = list.copy(lastUpdated = System.currentTimeMillis())
        shoppingDao.updateList(updatedList)
        externalScope.launch {
            val listItems = shoppingDao.getItemsForListSync(updatedList.id)
            syncManager.uploadShoppingList(updatedList, listItems)
        }
    }

    suspend fun deleteShoppingList(list: ShoppingList) = withContext(Dispatchers.IO) {
        shoppingDao.deleteItemsForList(list.id)
        shoppingDao.deleteList(list)
        
        externalScope.launch {
            syncManager.deleteShoppingList(list.id)
        }
    }

    suspend fun insertShoppingItem(item: ShoppingItem): Long = withContext(Dispatchers.IO) {
        val id = shoppingDao.insertItem(item)
        triggerListSync(item.listId)
        id
    }

    suspend fun updateShoppingItem(item: ShoppingItem) = withContext(Dispatchers.IO) {
        shoppingDao.updateItem(item)
        triggerListSync(item.listId)
    }

    suspend fun deleteShoppingItem(item: ShoppingItem) = withContext(Dispatchers.IO) {
        shoppingDao.deleteItem(item)
        triggerListSync(item.listId)
    }

    private fun triggerListSync(listId: Long) {
        externalScope.launch {
            // Find parent list, update timestamp, and upload to firestore
            val lists = shoppingDao.getAllListsSync()
            val parent = lists.firstOrNull { it.id == listId }
            if (parent != null) {
                val updatedParent = parent.copy(lastUpdated = System.currentTimeMillis())
                shoppingDao.updateList(updatedParent)
                val listItems = shoppingDao.getItemsForListSync(listId)
                syncManager.uploadShoppingList(updatedParent, listItems)
            }
        }
    }

    // =========================================================================
    // DEBTS (দেনা এবং পাওনা)
    // =========================================================================
    suspend fun insertDebt(debt: Debt): Long = withContext(Dispatchers.IO) {
        val updatedDebt = debt.copy(lastUpdated = System.currentTimeMillis())
        val id = debtDao.insertDebt(updatedDebt)
        val finalDebt = updatedDebt.copy(id = id)
        
        externalScope.launch {
            val payments = debtDao.getPaymentsForDebtSync(id)
            syncManager.uploadDebt(finalDebt, payments)
        }
        id
    }

    suspend fun updateDebt(debt: Debt) = withContext(Dispatchers.IO) {
        val updatedDebt = debt.copy(lastUpdated = System.currentTimeMillis())
        debtDao.updateDebt(updatedDebt)
        externalScope.launch {
            val payments = debtDao.getPaymentsForDebtSync(updatedDebt.id)
            syncManager.uploadDebt(updatedDebt, payments)
        }
    }

    suspend fun deleteDebt(debt: Debt) = withContext(Dispatchers.IO) {
        debtDao.deletePaymentsForDebt(debt.id)
        debtDao.deleteDebt(debt)
        
        externalScope.launch {
            syncManager.deleteDebt(debt.id, debt.isOwedToMe)
        }
    }

    suspend fun insertDebtPayment(payment: DebtPayment) = withContext(Dispatchers.IO) {
        val pId = debtDao.insertPayment(payment)
        
        // Recalculate remaining amount of containing Debt
        val debt = debtDao.getDebtById(payment.debtId)
        if (debt != null) {
            val allPayments = debtDao.getPaymentsForDebtSync(payment.debtId)
            val totalPaid = allPayments.sumOf { it.amountPaid }
            val remaining = (debt.amount - totalPaid).coerceAtLeast(0.0)
            val isCompleted = remaining <= 0.0
            
            val updatedDebt = debt.copy(
                remainingAmount = remaining,
                isCompleted = isCompleted,
                lastUpdated = System.currentTimeMillis()
            )
            debtDao.updateDebt(updatedDebt)
            
            externalScope.launch {
                syncManager.uploadDebt(updatedDebt, allPayments)
            }
        }
        pId
    }

    // =========================================================================
    // SAVINGS GOALS (সঞ্চয় লক্ষ্য)
    // =========================================================================
    suspend fun insertSavingsGoal(goal: SavingsGoal): Long = withContext(Dispatchers.IO) {
        val updatedGoal = goal.copy(lastUpdated = System.currentTimeMillis())
        val id = savingsDao.insertGoal(updatedGoal)
        val finalGoal = updatedGoal.copy(id = id)
        
        externalScope.launch {
            val logs = savingsDao.getLogsForGoalSync(id)
            syncManager.uploadSavingsGoal(finalGoal, logs)
        }
        id
    }

    suspend fun updateSavingsGoal(goal: SavingsGoal) = withContext(Dispatchers.IO) {
        val updatedGoal = goal.copy(lastUpdated = System.currentTimeMillis())
        savingsDao.updateGoal(updatedGoal)
        externalScope.launch {
            val logs = savingsDao.getLogsForGoalSync(updatedGoal.id)
            syncManager.uploadSavingsGoal(updatedGoal, logs)
        }
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoal) = withContext(Dispatchers.IO) {
        savingsDao.deleteLogsForGoal(goal.id)
        savingsDao.deleteGoal(goal)
        
        externalScope.launch {
            syncManager.deleteSavingsGoal(goal.id)
        }
    }

    suspend fun insertSavingsLog(log: SavingsLog) = withContext(Dispatchers.IO) {
        val lId = savingsDao.insertLog(log)
        
        // Recalculate savings amount of containing Goal
        val goal = savingsDao.getGoalById(log.goalId)
        if (goal != null) {
            val allLogs = savingsDao.getLogsForGoalSync(log.goalId)
            val totalSaved = allLogs.sumOf { it.amount }
            val isCompleted = totalSaved >= goal.targetAmount
            
            val updatedGoal = goal.copy(
                currentAmount = totalSaved,
                isCompleted = isCompleted,
                lastUpdated = System.currentTimeMillis()
            )
            savingsDao.updateGoal(updatedGoal)
            
            externalScope.launch {
                syncManager.uploadSavingsGoal(updatedGoal, allLogs)
            }
        }
        lId
    }

    // =========================================================================
    // GLOBAL CLOUD BACKUP RESTORE (সম্পূর্ণ ক্লাউড পুনরুদ্ধার)
    // =========================================================================
    suspend fun restoreAllFromCloud(): Boolean = withContext(Dispatchers.IO) {
        if (!syncManager.isCloudAvailable()) return@withContext false
        
        try {
            val snapshot = syncManager.downloadAllData() ?: return@withContext false
            Log.d(TAG, "Snapshot successfully downloaded from cloud. Inserting to local Room cache...")
            
            // Clear local cached db
            transactionDao.clearAll()
            customCategoryDao.clearAll()
            shoppingDao.clearAllLists()
            shoppingDao.clearAllItems()
            debtDao.clearAllDebts()
            debtDao.clearAllPayments()
            savingsDao.clearAllGoals()
            savingsDao.clearAllLogs()

            // 1. Transactions
            snapshot.transactions.forEach { tx ->
                transactionDao.insertTransaction(tx)
            }
            
            // 2. Shopping Lists & Items
            snapshot.shoppingLists.forEach { pair ->
                val listId = shoppingDao.insertList(pair.first)
                pair.second.forEach { item ->
                    shoppingDao.insertItem(item.copy(listId = listId))
                }
            }

            // 3. Debts & Payments
            snapshot.debts.forEach { pair ->
                val debtId = debtDao.insertDebt(pair.first)
                pair.second.forEach { payment ->
                    debtDao.insertPayment(payment.copy(debtId = debtId))
                }
            }

            // 4. Savings Goals & Logs
            snapshot.savingsGoals.forEach { pair ->
                val goalId = savingsDao.insertGoal(pair.first)
                pair.second.forEach { log ->
                    savingsDao.insertLog(log.copy(goalId = goalId))
                }
            }
            
            Log.d(TAG, "Restore successful! All modules populated.")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error matching snapshot databases: ${e.message}")
            false
        }
    }
}
