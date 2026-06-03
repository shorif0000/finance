package com.example.data.sync

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.example.data.model.*
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

// Custom await wrapper for safe non-blocking Firebase calls without play-services-ktx dependencies
suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitTask(): T? = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            cont.resume(task.result)
        } else {
            Log.e("FirestoreSync", "Task failed: ${task.exception?.message}")
            cont.resume(null)
        }
    }
}

class FirestoreSyncManager(private val context: Context) {
    private val TAG = "FirestoreSyncManager"
    
    val deviceId: String by lazy {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "default_device"
    }

    private var db: FirebaseFirestore? = null

    init {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            db = FirebaseFirestore.getInstance()
            Log.d(TAG, "Firebase initialized safely. Device sync collection path: user_data_$deviceId")
        } catch (e: Exception) {
            Log.w(TAG, "Firebase Firestore holds pending configuration. Running beautifully offline! ${e.message}")
            db = null
        }
    }

    fun isCloudAvailable(): Boolean = db != null

    // Backup a transaction (Income / Expense)
    suspend fun uploadTransaction(tx: Transaction) {
        val firestore = db ?: return
        try {
            val subcoll = if (tx.isIncome) "income" else "expenses"
            val map = mapOf(
                "id" to tx.id,
                "amount" to tx.amount,
                "isIncome" to tx.isIncome,
                "category" to tx.category,
                "date" to tx.date,
                "sourceOrNote" to tx.sourceOrNote,
                "note" to tx.note,
                "lastUpdated" to tx.lastUpdated
            )
            firestore.collection("user_data_$deviceId")
                .document("data")
                .collection(subcoll)
                .document(tx.id.toString())
                .set(map, SetOptions.merge())
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading transaction: ${e.message}")
        }
    }

    // Delete a transaction from firestore
    suspend fun deleteTransaction(txId: Long, isIncome: Boolean) {
        val firestore = db ?: return
        try {
            val subcoll = if (isIncome) "income" else "expenses"
            firestore.collection("user_data_$deviceId")
                .document("data")
                .collection(subcoll)
                .document(txId.toString())
                .delete()
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting transaction from cloud: ${e.message}")
        }
    }

    // Upload a shopping list + its items as a complete document structure
    suspend fun uploadShoppingList(list: ShoppingList, items: List<ShoppingItem>) {
        val firestore = db ?: return
        try {
            val itemsMapList = items.map { item ->
                mapOf(
                    "id" to item.id,
                    "name" to item.name,
                    "quantity" to item.quantity,
                    "estimatedPrice" to item.estimatedPrice,
                    "finalPrice" to item.finalPrice,
                    "isPurchased" to item.isPurchased,
                    "note" to item.note
                )
            }
            val map = mapOf(
                "id" to list.id,
                "title" to list.title,
                "createdAt" to list.createdAt,
                "isArchived" to list.isArchived,
                "lastUpdated" to list.lastUpdated,
                "items" to itemsMapList
            )
            firestore.collection("user_data_$deviceId")
                .document("data")
                .collection("shopping_lists")
                .document(list.id.toString())
                .set(map, SetOptions.merge())
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading shopping list: ${e.message}")
        }
    }

    suspend fun deleteShoppingList(listId: Long) {
        val firestore = db ?: return
        try {
            firestore.collection("user_data_$deviceId")
                .document("data")
                .collection("shopping_lists")
                .document(listId.toString())
                .delete()
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting shopping list: ${e.message}")
        }
    }

    // Upload a Debt (Owed to me or Owed to others)
    suspend fun uploadDebt(debt: Debt, payments: List<DebtPayment>) {
        val firestore = db ?: return
        try {
            val subcoll = if (debt.isOwedToMe) "debts_owe" else "debts_owed"
            val paymentsMapList = payments.map { payment ->
                mapOf(
                    "id" to payment.id,
                    "amountPaid" to payment.amountPaid,
                    "timestamp" to payment.timestamp,
                    "note" to payment.note
                )
            }
            val map = mapOf(
                "id" to debt.id,
                "personName" to debt.personName,
                "phoneNumber" to debt.phoneNumber,
                "amount" to debt.amount,
                "remainingAmount" to debt.remainingAmount,
                "isOwedToMe" to debt.isOwedToMe,
                "date" to debt.date,
                "note" to debt.note,
                "isCompleted" to debt.isCompleted,
                "lastUpdated" to debt.lastUpdated,
                "payments" to paymentsMapList
            )
            firestore.collection("user_data_$deviceId")
                .document("data")
                .collection(subcoll)
                .document(debt.id.toString())
                .set(map, SetOptions.merge())
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading debt: ${e.message}")
        }
    }

    suspend fun deleteDebt(debtId: Long, isOwedToMe: Boolean) {
        val firestore = db ?: return
        try {
            val subcoll = if (isOwedToMe) "debts_owe" else "debts_owed"
            firestore.collection("user_data_$deviceId")
                .document("data")
                .collection(subcoll)
                .document(debtId.toString())
                .delete()
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting debt from cloud: ${e.message}")
        }
    }

    // Upload a Savings Goal
    suspend fun uploadSavingsGoal(goal: SavingsGoal, logs: List<SavingsLog>) {
        val firestore = db ?: return
        try {
            val logsMapList = logs.map { log ->
                mapOf(
                    "id" to log.id,
                    "amount" to log.amount,
                    "timestamp" to log.timestamp,
                    "note" to log.note
                )
            }
            val map = mapOf(
                "id" to goal.id,
                "name" to goal.name,
                "targetAmount" to goal.targetAmount,
                "currentAmount" to goal.currentAmount,
                "deadline" to goal.deadline,
                "note" to goal.note,
                "isCompleted" to goal.isCompleted,
                "lastUpdated" to goal.lastUpdated,
                "logs" to logsMapList
            )
            firestore.collection("user_data_$deviceId")
                .document("data")
                .collection("savings_goals")
                .document(goal.id.toString())
                .set(map, SetOptions.merge())
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading savings goal: ${e.message}")
        }
    }

    suspend fun deleteSavingsGoal(goalId: Long) {
        val firestore = db ?: return
        try {
            firestore.collection("user_data_$deviceId")
                .document("data")
                .collection("savings_goals")
                .document(goalId.toString())
                .delete()
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting savings goal: ${e.message}")
        }
    }

    // Settings sync
    suspend fun uploadSettings(isDarkMode: Boolean, autoBackup: Boolean, notifyIncome: Boolean, notifyExpense: Boolean) {
        val firestore = db ?: return
        try {
            val map = mapOf(
                "isDarkMode" to isDarkMode,
                "autoBackup" to autoBackup,
                "notifyIncome" to notifyIncome,
                "notifyExpense" to notifyExpense,
                "lastSynced" to System.currentTimeMillis()
            )
            firestore.collection("user_data_$deviceId")
                .document("settings")
                .set(map)
                .awaitTask()
        } catch (e: Exception) {
            Log.e(TAG, "Error settings backup: ${e.message}")
        }
    }

    // Cloud Restore: fetches all data for this device and returns as snapshot lists
    suspend fun downloadAllData(): CloudBackupSnapshot? {
        val firestore = db ?: return null
        try {
            Log.d(TAG, "Initiating cloud restore snapshot...")
            
            // 1. Transactions
            val incomeSnap = firestore.collection("user_data_$deviceId").document("data").collection("income").get().awaitTask()
            val expenseSnap = firestore.collection("user_data_$deviceId").document("data").collection("expenses").get().awaitTask()
            
            val transactionsList = mutableListOf<Transaction>()
            incomeSnap?.documents?.forEach { doc ->
                try {
                    transactionsList.add(
                        Transaction(
                            id = doc.getLong("id") ?: doc.id.toLong(),
                            amount = doc.getDouble("amount") ?: 0.0,
                            isIncome = true,
                            category = doc.getString("category") ?: "অন্যান্য",
                            date = doc.getLong("date") ?: System.currentTimeMillis(),
                            sourceOrNote = doc.getString("sourceOrNote") ?: "",
                            note = doc.getString("note") ?: ""
                        )
                    )
                } catch (e: Exception) {}
            }
            expenseSnap?.documents?.forEach { doc ->
                try {
                    transactionsList.add(
                        Transaction(
                            id = doc.getLong("id") ?: doc.id.toLong(),
                            amount = doc.getDouble("amount") ?: 0.0,
                            isIncome = false,
                            category = doc.getString("category") ?: "অন্যান্য",
                            date = doc.getLong("date") ?: System.currentTimeMillis(),
                            sourceOrNote = doc.getString("sourceOrNote") ?: "",
                            note = doc.getString("note") ?: ""
                        )
                    )
                } catch (e: Exception) {}
            }

            // 2. Shopping Lists
            val shoppingSnap = firestore.collection("user_data_$deviceId").document("data").collection("shopping_lists").get().awaitTask()
            val shoppingLists = mutableListOf<Pair<ShoppingList, List<ShoppingItem>>>()
            shoppingSnap?.documents?.forEach { doc ->
                try {
                    val id = doc.getLong("id") ?: doc.id.toLong()
                    val sList = ShoppingList(
                        id = id,
                        title = doc.getString("title") ?: "",
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                        isArchived = doc.getBoolean("isArchived") ?: false
                    )
                    val rawItems = doc.get("items") as? List<Map<String, Any>> ?: emptyList()
                    val listItems = rawItems.map { map ->
                        ShoppingItem(
                            id = (map["id"] as? Number)?.toLong() ?: 0L,
                            listId = id,
                            name = map["name"] as? String ?: "",
                            quantity = map["quantity"] as? String ?: "",
                            estimatedPrice = (map["estimatedPrice"] as? Number)?.toDouble() ?: 0.0,
                            finalPrice = (map["finalPrice"] as? Number)?.toDouble() ?: 0.0,
                            isPurchased = map["isPurchased"] as? Boolean ?: false,
                            note = map["note"] as? String ?: ""
                        )
                    }
                    shoppingLists.add(Pair(sList, listItems))
                } catch (e: Exception) {}
            }

            // 3. Debts (Owed to me)
            val debtsOweSnap = firestore.collection("user_data_$deviceId").document("data").collection("debts_owe").get().awaitTask()
            val debtsLists = mutableListOf<Pair<Debt, List<DebtPayment>>>()
            debtsOweSnap?.documents?.forEach { doc ->
                try {
                    val id = doc.getLong("id") ?: doc.id.toLong()
                    val debtObj = Debt(
                        id = id,
                        personName = doc.getString("personName") ?: "",
                        phoneNumber = doc.getString("phoneNumber") ?: "",
                        amount = doc.getDouble("amount") ?: 0.0,
                        remainingAmount = doc.getDouble("remainingAmount") ?: 0.0,
                        isOwedToMe = true,
                        date = doc.getLong("date") ?: System.currentTimeMillis(),
                        note = doc.getString("note") ?: "",
                        isCompleted = doc.getBoolean("isCompleted") ?: false
                    )
                    val rawPayments = doc.get("payments") as? List<Map<String, Any>> ?: emptyList()
                    val payList = rawPayments.map { map ->
                        DebtPayment(
                            id = (map["id"] as? Number)?.toLong() ?: 0L,
                            debtId = id,
                            amountPaid = (map["amountPaid"] as? Number)?.toDouble() ?: 0.0,
                            timestamp = (map["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            note = map["note"] as? String ?: ""
                        )
                    }
                    debtsLists.add(Pair(debtObj, payList))
                } catch (e: Exception) {}
            }

            // 4. Debts (Owed to others)
            val debtsOwedSnap = firestore.collection("user_data_$deviceId").document("data").collection("debts_owed").get().awaitTask()
            debtsOwedSnap?.documents?.forEach { doc ->
                try {
                    val id = doc.getLong("id") ?: doc.id.toLong()
                    val debtObj = Debt(
                        id = id,
                        personName = doc.getString("personName") ?: "",
                        phoneNumber = doc.getString("phoneNumber") ?: "",
                        amount = doc.getDouble("amount") ?: 0.0,
                        remainingAmount = doc.getDouble("remainingAmount") ?: 0.0,
                        isOwedToMe = false,
                        date = doc.getLong("date") ?: System.currentTimeMillis(),
                        note = doc.getString("note") ?: "",
                        isCompleted = doc.getBoolean("isCompleted") ?: false
                    )
                    val rawPayments = doc.get("payments") as? List<Map<String, Any>> ?: emptyList()
                    val payList = rawPayments.map { map ->
                        DebtPayment(
                            id = (map["id"] as? Number)?.toLong() ?: 0L,
                            debtId = id,
                            amountPaid = (map["amountPaid"] as? Number)?.toDouble() ?: 0.0,
                            timestamp = (map["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            note = map["note"] as? String ?: ""
                        )
                    }
                    debtsLists.add(Pair(debtObj, payList))
                } catch (e: Exception) {}
            }

            // 5. Savings Goals
            val savingsSnap = firestore.collection("user_data_$deviceId").document("data").collection("savings_goals").get().awaitTask()
            val savingsLists = mutableListOf<Pair<SavingsGoal, List<SavingsLog>>>()
            savingsSnap?.documents?.forEach { doc ->
                try {
                    val id = doc.getLong("id") ?: doc.id.toLong()
                    val goalObj = SavingsGoal(
                        id = id,
                        name = doc.getString("name") ?: "",
                        targetAmount = doc.getDouble("targetAmount") ?: 0.0,
                        currentAmount = doc.getDouble("currentAmount") ?: 0.0,
                        deadline = doc.getLong("deadline") ?: System.currentTimeMillis(),
                        note = doc.getString("note") ?: "",
                        isCompleted = doc.getBoolean("isCompleted") ?: false
                    )
                    val rawLogs = doc.get("logs") as? List<Map<String, Any>> ?: emptyList()
                    val logList = rawLogs.map { map ->
                        SavingsLog(
                            id = (map["id"] as? Number)?.toLong() ?: 0L,
                            goalId = id,
                            amount = (map["amount"] as? Number)?.toDouble() ?: 0.0,
                            timestamp = (map["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            note = map["note"] as? String ?: ""
                        )
                    }
                    savingsLists.add(Pair(goalObj, logList))
                } catch (e: Exception) {}
            }

            return CloudBackupSnapshot(
                transactions = transactionsList,
                shoppingLists = shoppingLists,
                debts = debtsLists,
                savingsGoals = savingsLists
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring from firestore cloud backup: ${e.message}")
            return null
        }
    }
}

data class CloudBackupSnapshot(
    val transactions: List<Transaction>,
    val shoppingLists: List<Pair<ShoppingList, List<ShoppingItem>>>,
    val debts: List<Pair<Debt, List<DebtPayment>>>,
    val savingsGoals: List<Pair<SavingsGoal, List<SavingsLog>>>
)
