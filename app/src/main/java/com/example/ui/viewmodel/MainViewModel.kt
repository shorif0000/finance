package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.data.pref.SettingsManager
import com.example.data.repository.AppRepository
import com.example.data.sync.*
import com.example.util.BackupExporter
import com.example.util.ReminderReceiver
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "MainViewModel"

    // Context & Helpers
    private val context = application.applicationContext
    private val settingsManager = SettingsManager(context)
    private val database = androidx.room.Room.databaseBuilder(
        context,
        AppDatabase::class.java,
        "dainik_express_db"
    ).fallbackToDestructiveMigration().build()
    
    private val syncManager = FirestoreSyncManager(context)
    private val repository = AppRepository(database, syncManager)

    // Flow states from DB
    val transactions: StateFlow<List<Transaction>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customCategories: StateFlow<List<CustomCategory>> = repository.customCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shoppingLists: StateFlow<List<ShoppingList>> = repository.shoppingLists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debts: StateFlow<List<Debt>> = repository.debts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoal>> = repository.savingsGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Settings Datastore Flows
    val themeMode: StateFlow<String> = settingsManager.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "SYSTEM")

    val autoBackup: StateFlow<Boolean> = settingsManager.autoBackup
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notifyExpense: StateFlow<Boolean> = settingsManager.notifyExpense
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notifySavings: StateFlow<Boolean> = settingsManager.notifySavings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notifyDebt: StateFlow<Boolean> = settingsManager.notifyDebt
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val lastSyncTime: StateFlow<Long> = settingsManager.lastSyncTime
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    // Selected Shopping items and details in active screen
    private val _currentListItems = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val currentListItems: StateFlow<List<ShoppingItem>> = _currentListItems.asStateFlow()

    private val _currentDebtPayments = MutableStateFlow<List<DebtPayment>>(emptyList())
    val currentDebtPayments: StateFlow<List<DebtPayment>> = _currentDebtPayments.asStateFlow()

    private val _currentSavingsLogs = MutableStateFlow<List<SavingsLog>>(emptyList())
    val currentSavingsLogs: StateFlow<List<SavingsLog>> = _currentSavingsLogs.asStateFlow()

    // Global Search State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    init {
        // Schedule local alarms as soon as app launches
        try {
            ReminderReceiver.scheduleDailyReminder(context)
            ReminderReceiver.scheduleWeeklyReminder(context)
            ReminderReceiver.schedulePendingDebtsReminder(context)
        } catch (e: Exception) {
            Log.e(TAG, "Alarms setup warning: ${e.message}")
        }
        
        // Auto restore on first install if database is completely empty and firestore is active
        viewModelScope.launch {
            try {
                // If transactions is empty, check first launch restore
                transactions.filter { it.isEmpty() }.take(1).collect {
                    if (repository.isCloudSyncEnabled()) {
                        triggerCloudRestore(silent = true)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Auto-restore logic bypass: ${e.message}")
            }
        }
    }

    // =========================================================================
    // THEME & SETTINGS MUTATIONS
    // =========================================================================
    fun changeThemeMode(mode: String) {
        viewModelScope.launch {
            settingsManager.setThemeMode(mode)
        }
    }

    fun toggleAutoBackup(enabled: Boolean) {
        viewModelScope.launch {
            settingsManager.setAutoBackup(enabled)
        }
    }

    fun toggleNotifyExpense(enabled: Boolean) {
        viewModelScope.launch {
            settingsManager.setNotifyExpense(enabled)
            // Re-eval receiver schedules
            if (enabled) {
                ReminderReceiver.scheduleDailyReminder(context)
            }
        }
    }

    fun toggleNotifySavings(enabled: Boolean) {
        viewModelScope.launch {
            settingsManager.setNotifySavings(enabled)
            if (enabled) {
                ReminderReceiver.scheduleWeeklyReminder(context)
            }
        }
    }

    fun toggleNotifyDebt(enabled: Boolean) {
        viewModelScope.launch {
            settingsManager.setNotifyDebt(enabled)
            if (enabled) {
                ReminderReceiver.schedulePendingDebtsReminder(context)
            }
        }
    }

    // =========================================================================
    // TRANSACTIONS HANDLING (আয় ও খরচ)
    // =========================================================================
    fun addTransaction(amount: Double, isIncome: Boolean, category: String, date: Long, source: String, note: String) {
        viewModelScope.launch {
            val tx = Transaction(
                amount = amount,
                isIncome = isIncome,
                category = category,
                date = date,
                sourceOrNote = source,
                note = note
            )
            repository.insertTransaction(tx)
        }
    }

    fun removeTransaction(tx: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
        }
    }

    fun addCustomCategory(name: String, isIncome: Boolean, iconName: String) {
        viewModelScope.launch {
            val cat = CustomCategory(name = name, isIncome = isIncome, iconName = iconName)
            repository.insertCustomCategory(cat)
        }
    }

    fun removeCustomCategory(cat: CustomCategory) {
        viewModelScope.launch {
            repository.deleteCustomCategory(cat)
        }
    }

    // =========================================================================
    // SHOPPING (বাজার তালিকা)
    // =========================================================================
    fun loadShoppingItems(listId: Long) {
        viewModelScope.launch {
            repository.getItemsForList(listId).collect {
                _currentListItems.value = it
            }
        }
    }

    fun createShoppingList(title: String) {
        viewModelScope.launch {
            val sList = ShoppingList(title = title)
            repository.insertShoppingList(sList)
        }
    }

    fun removeShoppingList(list: ShoppingList) {
        viewModelScope.launch {
            repository.deleteShoppingList(list)
        }
    }

    fun addShoppingItem(listId: Long, name: String, quantity: String, estPrice: Double, note: String) {
        viewModelScope.launch {
            val item = ShoppingItem(
                listId = listId,
                name = name,
                quantity = quantity,
                estimatedPrice = estPrice,
                finalPrice = estPrice, // Default final same as estimated
                note = note
            )
            repository.insertShoppingItem(item)
        }
    }

    fun updateShoppingItemBoughtState(item: ShoppingItem, isBought: Boolean) {
        viewModelScope.launch {
            repository.updateShoppingItem(item.copy(isPurchased = isBought))
        }
    }

    fun updateShoppingItemFinalPrice(item: ShoppingItem, price: Double) {
        viewModelScope.launch {
            repository.updateShoppingItem(item.copy(finalPrice = price))
        }
    }

    fun removeShoppingItem(item: ShoppingItem) {
        viewModelScope.launch {
            repository.deleteShoppingItem(item)
        }
    }

    fun duplicateShoppingList(originalList: ShoppingList, items: List<ShoppingItem>, newTitle: String) {
        viewModelScope.launch {
            val newListId = repository.insertShoppingList(ShoppingList(title = newTitle))
            items.forEach { item ->
                repository.insertShoppingItem(
                    item.copy(id = 0L, listId = newListId, isPurchased = false)
                )
            }
        }
    }

    // =========================================================================
    // DEBTS (দেনা ও পাওনা)
    // =========================================================================
    fun addDebt(name: String, phone: String, amount: Double, isOwedToMe: Boolean, date: Long, note: String) {
        viewModelScope.launch {
            val debt = Debt(
                personName = name,
                phoneNumber = phone,
                amount = amount,
                remainingAmount = amount,
                isOwedToMe = isOwedToMe,
                date = date,
                note = note
            )
            repository.insertDebt(debt)
        }
    }

    fun loadDebtPayments(debtId: Long) {
        viewModelScope.launch {
            repository.getPaymentsForDebt(debtId).collect {
                _currentDebtPayments.value = it
            }
        }
    }

    fun recordDebtPayment(debtId: Long, amount: Double, note: String) {
        viewModelScope.launch {
            val payment = DebtPayment(
                debtId = debtId,
                amountPaid = amount,
                note = note
            )
            repository.insertDebtPayment(payment)
        }
    }

    fun removeDebt(debt: Debt) {
        viewModelScope.launch {
            repository.deleteDebt(debt)
        }
    }

    // =========================================================================
    // SAVINGS GOAL (সঞ্চয় লক্ষ্য)
    // =========================================================================
    fun addSavingsGoal(name: String, targetAmount: Double, deadline: Long, note: String) {
        viewModelScope.launch {
            val goal = SavingsGoal(
                name = name,
                targetAmount = targetAmount,
                currentAmount = 0.0,
                deadline = deadline,
                note = note
            )
            repository.insertSavingsGoal(goal)
        }
    }

    fun loadSavingsLogs(goalId: Long) {
        viewModelScope.launch {
            repository.getLogsForGoal(goalId).collect {
                _currentSavingsLogs.value = it
            }
        }
    }

    fun recordSavingsInstallment(goalId: Long, amount: Double, note: String, linkToIncome: Boolean, incomeSource: String) {
        viewModelScope.launch {
            // Save Savings Log
            val log = SavingsLog(
                goalId = goalId,
                amount = amount,
                note = note
            )
            repository.insertSavingsLog(log)

            // If user checked "link to income", write an automated Income entry!
            if (linkToIncome) {
                val tx = Transaction(
                    amount = amount,
                    isIncome = true,
                    category = "বিনিয়োগ",
                    date = System.currentTimeMillis(),
                    sourceOrNote = incomeSource,
                    note = "সঞ্চয় লক্ষ্য থেকে স্বয়ংক্রিয় উৎস লিঙ্ক ($note)"
                )
                repository.insertTransaction(tx)
            }
        }
    }

    fun removeSavingsGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
        }
    }

    // =========================================================================
    // SEARCH & FILTERING (সার্চ)
    // =========================================================================
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // =========================================================================
    // EXPORTS & BACKUP TRIGGERS
    // =========================================================================
    fun triggerExcelCSVExport() {
        viewModelScope.launch {
            try {
                // Compile full dataset
                val txs = transactions.value
                val dbts = debts.value
                val goals = savingsGoals.value
                
                // Fetch each list's items synchronously for CSV representation
                val compileShopping = mutableListOf<Pair<ShoppingList, List<ShoppingItem>>>()
                shoppingLists.value.forEach { list ->
                    val itms = database.shoppingDao().getItemsForListSync(list.id)
                    compileShopping.add(Pair(list, itms))
                }

                BackupExporter.exportToExcelCSV(context, txs, dbts, goals, compileShopping)
            } catch (e: Exception) {
                Log.e(TAG, "Export Excel Error: ${e.message}")
            }
        }
    }

    fun triggerHTMLReportExport() {
        val txs = transactions.value
        val dbts = debts.value
        val goals = savingsGoals.value

        val totalInc = txs.filter { it.isIncome }.sumOf { it.amount }
        val totalExp = txs.filter { !it.isIncome }.sumOf { it.amount }
        val balance = totalInc - totalExp

        BackupExporter.exportToBeautifulHTMLReport(
            context = context,
            transactions = txs,
            debts = dbts,
            goals = goals,
            totalInc = totalInc,
            totalExp = totalExp,
            balance = balance
        )
    }

    fun triggerJsonBackup() {
        viewModelScope.launch {
            try {
                val txs = transactions.value
                val dbts = mutableListOf<Pair<Debt, List<DebtPayment>>>()
                debts.value.forEach { debt ->
                    val pays = database.debtDao().getPaymentsForDebtSync(debt.id)
                    dbts.add(Pair(debt, pays))
                }
                
                val shopping = mutableListOf<Pair<ShoppingList, List<ShoppingItem>>>()
                shoppingLists.value.forEach { list ->
                    val itms = database.shoppingDao().getItemsForListSync(list.id)
                    shopping.add(Pair(list, itms))
                }

                val goals = mutableListOf<Pair<SavingsGoal, List<SavingsLog>>>()
                savingsGoals.value.forEach { goal ->
                    val logs = database.savingsDao().getLogsForGoalSync(goal.id)
                    goals.add(Pair(goal, logs))
                }

                BackupExporter.exportDatabaseToJson(context, txs, shopping, dbts, goals)
            } catch (e: Exception) {
                Log.e(TAG, "Json backup compilation error: ${e.message}")
            }
        }
    }

    // JSON Import/Restore from local downloaded file URI
    fun triggerJsonRestore(uri: Uri) {
        viewModelScope.launch {
            try {
                val resolver = context.contentResolver
                resolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream)).use { reader ->
                        val jsonStr = reader.readText()
                        val snapshot = BackupExporter.parseJsonBackup(jsonStr)
                        if (snapshot != null) {
                            // Erase database Tables and Insert imported data!
                            database.transactionDao().clearAll()
                            database.shoppingDao().clearAllLists()
                            database.shoppingDao().clearAllItems()
                            database.debtDao().clearAllDebts()
                            database.debtDao().clearAllPayments()
                            database.savingsDao().clearAllGoals()
                            database.savingsDao().clearAllLogs()

                            for (tx in snapshot.transactions) {
                                database.transactionDao().insertTransaction(tx)
                            }
                            
                            for (pair in snapshot.shoppingLists) {
                                val listId = database.shoppingDao().insertList(pair.first)
                                for (item in pair.second) {
                                    database.shoppingDao().insertItem(item.copy(listId = listId))
                                }
                            }

                            for (pair in snapshot.debts) {
                                val debtId = database.debtDao().insertDebt(pair.first)
                                for (payment in pair.second) {
                                    database.debtDao().insertPayment(payment.copy(debtId = debtId))
                                }
                            }

                            for (pair in snapshot.savingsGoals) {
                                val goalId = database.savingsDao().insertGoal(pair.first)
                                for (log in pair.second) {
                                    database.savingsDao().insertLog(log.copy(goalId = goalId))
                                }
                            }

                            Toast.makeText(context, "সফলভাবে ব্যাকআপ ফাইল থেকে সকল তথ্য পুনরুদ্ধার করা হয়েছে!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "ভুল বা ত্রুটিযুক্ত ব্যাকআপ ফাইল ফরম্যাট!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Local file parsing crash: ${e.message}")
                Toast.makeText(context, "ফাইল আমদানি ব্যর্থ হয়েছে!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // =========================================================================
    // CLOUD BACKUP & SYNC TRIGGERS
    // =========================================================================
    fun isCloudAvailable(): Boolean = repository.isCloudSyncEnabled()
    fun getDeviceCloudId(): String = repository.getCloudSyncDeviceName()

    fun triggerManualCloudSync() {
        if (!isCloudAvailable()) {
            Toast.makeText(context, "ক্লাউড কানেকশন নিষ্ক্রিয় রয়েছে। local.properties/google-services.json ফাইলটি সেটআপ করা প্রয়োজন।", Toast.LENGTH_LONG).show()
            return
        }

        viewModelScope.launch {
            _isCloudSyncing.value = true
            try {
                // Upload local settings and state
                settingsManager.setLastSyncTime(System.currentTimeMillis())
                
                // Read and sync all transactions to cloud
                transactions.value.forEach { syncManager.uploadTransaction(it) }

                // Sync Shopping Lists
                shoppingLists.value.forEach { list ->
                    val itms = database.shoppingDao().getItemsForListSync(list.id)
                    syncManager.uploadShoppingList(list, itms)
                }

                // Sync Debts
                debts.value.forEach { debt ->
                    val pays = database.debtDao().getPaymentsForDebtSync(debt.id)
                    syncManager.uploadDebt(debt, pays)
                }

                // Sync Savings
                savingsGoals.value.forEach { goal ->
                    val logs = database.savingsDao().getLogsForGoalSync(goal.id)
                    syncManager.uploadSavingsGoal(goal, logs)
                }

                Toast.makeText(context, "ক্লাউড ডেটা সিনক্রোনাইজেশন সম্পন্ন হয়েছে!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e(TAG, "Auto-sync sync error: ${e.message}")
            } finally {
                _isCloudSyncing.value = false
            }
        }
    }

    fun triggerCloudRestore(silent: Boolean = false) {
        if (!isCloudAvailable()) {
            if (!silent) {
                Toast.makeText(context, "ক্লাউড সংযোগ উপলব্ধ নেই।", Toast.LENGTH_SHORT).show()
            }
            return
        }

        viewModelScope.launch {
            _isCloudSyncing.value = true
            try {
                val success = repository.restoreAllFromCloud()
                if (success) {
                    settingsManager.setLastSyncTime(System.currentTimeMillis())
                    if (!silent) {
                        Toast.makeText(context, "ক্লাউড ব্যাকআপ থেকে সমস্ত ডেটা সফলভাবে পুনরুদ্ধার করা হয়েছে!", Toast.LENGTH_LONG).show()
                    }
                } else {
                    if (!silent) {
                        Toast.makeText(context, "ক্লাউডে কোনো ব্যাকআপ ডেটা পাওয়া যায়নি অথবা কানেকশন ফেইলড!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Restore execute: ${e.message}")
            } finally {
                _isCloudSyncing.value = false
            }
        }
    }

    // Safe Clear cache without removing Firestore records
    fun clearLocalCacheOnly() {
        viewModelScope.launch {
            try {
                database.transactionDao().clearAll()
                database.shoppingDao().clearAllLists()
                database.shoppingDao().clearAllItems()
                database.debtDao().clearAllDebts()
                database.debtDao().clearAllPayments()
                database.savingsDao().clearAllGoals()
                database.savingsDao().clearAllLogs()
                Toast.makeText(context, "শুধুমাত্র লোকাল ক্যাশ সাফ করা হয়েছে (ক্লাউড ব্যাকআপ নিরাপদে রয়েছে)!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Log.e(TAG, "Clear cache error: ${e.message}")
            }
        }
    }
}
