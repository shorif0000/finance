package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.*
import com.example.data.sync.CloudBackupSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupExporter {
    private const val TAG = "BackupExporter"

    // Helper to format date
    private fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    // =========================================================================
    // EXPORT TO EXCEL COMPATIBLE CSV
    // =========================================================================
    fun exportToExcelCSV(
        context: Context,
        transactions: List<Transaction>,
        debts: List<Debt>,
        goals: List<SavingsGoal>,
        shoppingLists: List<Pair<ShoppingList, List<ShoppingItem>>>
    ): Uri? {
        val sb = StringBuilder()
        
        // Add Byte Order Mark (BOM) for Excel Bengali character rendering support!
        sb.append('\ufeff')

        // 1. Transactions Sheet
        sb.append("--- দৈনিক লেনদেন বিবরণী (আয় ও খরচ) ---\n")
        sb.append("ক্রমিক,তারিখ,ধরণ,ক্যাটাগরি,উৎস/খাত,টাকার পরিমাণ,নোট\n")
        transactions.forEachIndexed { index, tx ->
            val type = if (tx.isIncome) "আয়" else "খরচ"
            val dateStr = formatDate(tx.date)
            val note = tx.note.replace(",", " ")
            val source = tx.sourceOrNote.replace(",", " ")
            sb.append("${index + 1},$dateStr,$type,${tx.category},$source,${tx.amount},$note\n")
        }
        sb.append("\n\n")

        // 2. Debts Owed & Owe
        sb.append("--- দেনা ও পাওনা বিবরণী ---\n")
        sb.append("ক্রমিক,ব্যক্তির নাম,তারিখ,বিবরণী,মোট টাকা,পরিশোধিত/বাকি,অবশিষ্ট টাকা,স্ট্যাটাস\n")
        debts.forEachIndexed { index, debt ->
            val type = if (debt.isOwedToMe) "পাওনা (Others Owe Me)" else "দেনা (I Owe Others)"
            val dateStr = formatDate(debt.date)
            val remaining = debt.remainingAmount
            val paid = debt.amount - remaining
            val status = if (debt.isCompleted) "পরিশোধিত" else "চলতি"
            sb.append("${index + 1},${debt.personName},$dateStr,$type,${debt.amount},$paid,$remaining,$status\n")
        }
        sb.append("\n\n")

        // 3. Savings Goals
        sb.append("--- সঞ্চয় লক্ষ্য বিবরণী ---\n")
        sb.append("ক্রমিক,লক্ষ্যের নাম,টার্গেট পরিমাণ,বর্তমান জমানো,বাকি পরিমাণ,সময়সীমা,স্ট্যাটাস\n")
        goals.forEachIndexed { index, goal ->
            val deadlineStr = formatDate(goal.deadline)
            val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0)
            val status = if (goal.isCompleted) "অর্জিত" else "চলতি"
            sb.append("${index + 1},${goal.name},${goal.targetAmount},${goal.currentAmount},$remaining,$deadlineStr,$status\n")
        }
        sb.append("\n\n")

        // 4. Shopping Lists
        sb.append("--- বাজার তালিকা বিবরণী ---\n")
        shoppingLists.forEach { pair ->
            sb.append("তালিকা নাম: ,${pair.first.title}, তৈরি হয়েছে: ,${formatDate(pair.first.createdAt)}\n")
            sb.append("ক্রমিক,পণ্যের নাম,পরিমাণ,আনুমানিক মূল্য,চূড়ান্ত মূল্য,অবস্থা,নোট\n")
            pair.second.forEachIndexed { index, item ->
                val status = if (item.isPurchased) "ক্রয়কৃত" else "বাকি"
                sb.append("${index + 1},${item.name},${item.quantity},${item.estimatedPrice},${item.finalPrice},$status,${item.note}\n")
            }
            sb.append("\n")
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "DainikExpress_Excel_$timestamp.csv"
        return saveFileToDownloads(context, fileName, "text/csv", sb.toString().toByteArray())
    }

    // =========================================================================
    // EXPORT TO PDF COMPATIBLE BEAUTIFUL HTML REPORT
    // =========================================================================
    fun exportToBeautifulHTMLReport(
        context: Context,
        transactions: List<Transaction>,
        debts: List<Debt>,
        goals: List<SavingsGoal>,
        totalInc: Double,
        totalExp: Double,
        balance: Double
    ): Uri? {
        val timestamp = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <title>দৈনিক এক্সপ্রেস - আর্থিক রিপোর্ট</title>
                <style>
                    body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f6f8; color: #333; margin: 0; padding: 20px; }
                    .container { max-width: 900px; margin: 0 auto; background: #fff; padding: 30px; border-radius: 12px; box-shadow: 0 4px 12px rgba(0,0,0,0.05); }
                    .header { text-align: center; border-bottom: 2px solid #006A4E; padding-bottom: 20px; margin-bottom: 30px; }
                    .header h1 { color: #006A4E; margin: 0; font-size: 28px; }
                    .header p { color: #666; margin: 5px 0 0 0; }
                    .summary-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 15px; margin-bottom: 30px; }
                    .summary-card { padding: 15px; border-radius: 8px; text-align: center; color: #fff; font-weight: bold; }
                    .income-card { background-color: #2e7d32; }
                    .expense-card { background-color: #c62828; }
                    .balance-card { background-color: #006A4E; }
                    .card-val { font-size: 20px; margin-top: 5px; }
                    h2 { color: #006A4E; border-left: 4px solid #006A4E; padding-left: 10px; margin-top: 30px; font-size: 20px; }
                    table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 14px; }
                    th, td { padding: 10px; border-bottom: 1px solid #ddd; text-align: left; }
                    th { background-color: #f0f4f1; color: #006A4E; }
                    tr:hover { background-color: #f9f9f9; }
                    .badge { padding: 3px 8px; border-radius: 4px; font-size: 11px; font-weight: bold; color: white; display: inline-block; }
                    .badge-income { background-color: #2e7d32; }
                    .badge-expense { background-color: #c62828; }
                    .badge-paid { background-color: #1976d2; }
                    .badge-pending { background-color: #ed6c02; }
                    .footer { text-align: center; margin-top: 40px; border-top: 1px solid #eee; padding-top: 15px; color: #888; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>দৈনিক এক্সপ্রেস (Dainik Express)</h1>
                        <p>ব্যক্তিগত আর্থিক বিশ্লেষণ ও হিসাব রিপোর্ট</p>
                        <p style="font-size: 12px; margin-top: 8px;">রিপোর্ট তৈরি হয়েছে: $timestamp</p>
                    </div>
                    
                    <div class="summary-grid">
                        <div class="summary-card income-card">
                            <div>মোট আয়</div>
                            <div class="card-val">৳ $totalInc</div>
                        </div>
                        <div class="summary-card expense-card">
                            <div>মোট খরচ</div>
                            <div class="card-val">৳ $totalExp</div>
                        </div>
                        <div class="summary-card balance-card">
                            <div>বর্তমান ব্যালেন্স</div>
                            <div class="card-val">৳ $balance</div>
                        </div>
                    </div>
                    
                    <h2>সাম্প্রতিক লেনদেন বিবরণী</h2>
                    <table>
                        <thead>
                            <tr>
                                <th>তারিখ</th>
                                <th>ধরণ</th>
                                <th>ক্যাটাগরি</th>
                                <th>উৎস/খাত</th>
                                <th>টাকার পরিমাণ</th>
                                <th>নোট</th>
                            </tr>
                        </thead>
                        <tbody>
                            ${transactions.joinToString("") { tx ->
                                "<tr>" +
                                "<td>${formatDate(tx.date)}</td>" +
                                "<td><span class=\"badge ${if (tx.isIncome) "badge-income" else "badge-expense"}\">${if (tx.isIncome) "আয়" else "খরচ"}</span></td>" +
                                "<td>${tx.category}</td>" +
                                "<td>${tx.sourceOrNote}</td>" +
                                "<td>৳ ${tx.amount}</td>" +
                                "<td>${tx.note}</td>" +
                                "</tr>"
                            }}
                        </tbody>
                    </table>

                    <h2>দেনা ও পাওনা আর্থিক তথ্য</h2>
                    <table>
                        <thead>
                            <tr>
                                <th>ব্যক্তির নাম</th>
                                <th>তারিখ</th>
                                <th>ধরণ</th>
                                <th>মূল টাকা</th>
                                <th>অবশিষ্ট বকেয়া</th>
                                <th>অবস্থা</th>
                            </tr>
                        </thead>
                        <tbody>
                            ${debts.joinToString("") { debt ->
                                "<tr>" +
                                "<td>${debt.personName}</td>" +
                                "<td>${formatDate(debt.date)}</td>" +
                                "<td>${if (debt.isOwedToMe) "পাওনা আদায়যোগ্য" else "দেনা পরিশোধযোগ্য"}</td>" +
                                "<td>৳ ${debt.amount}</td>" +
                                "<td>৳ ${debt.remainingAmount}</td>" +
                                "<td><span class=\"badge ${if (debt.isCompleted) "badge-paid" else "badge-pending"}\">${if (debt.isCompleted) "পরিশোধিত" else "বকেয়া বাকি"}</span></td>" +
                                "</tr>"
                            }}
                        </tbody>
                    </table>

                    <h2>সঞ্চয় লক্ষ্যমাত্রা অগ্রগতি</h2>
                    <table>
                        <thead>
                            <tr>
                                <th>সঞ্চয় লক্ষ্য</th>
                                <th>টার্গেট টাকা</th>
                                <th>বর্তমান জমার পরিমাণ</th>
                                <th>অবশিষ্ট বকেয়া</th>
                                <th>অবস্থা</th>
                            </tr>
                        </thead>
                        <tbody>
                            ${goals.joinToString("") { goal ->
                                val rem = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0)
                                "<tr>" +
                                "<td>${goal.name}</td>" +
                                "<td>৳ ${goal.targetAmount}</td>" +
                                "<td>৳ ${goal.currentAmount}</td>" +
                                "<td>৳ $rem</td>" +
                                "<td><span class=\"badge ${if (goal.isCompleted) "badge-paid" else "badge-pending"}\">${if (goal.isCompleted) "অর্জিত" else "চলতি"}</span></td>" +
                                "</tr>"
                            }}
                        </tbody>
                    </table>

                    <div class="footer">
                        <p>© দৈনিক এক্সপ্রেস - ডিজিটাল পার্সোনাল ফাইন্যান্স অ্যাসিস্ট্যান্ট, বাংলাদেশ।</p>
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()
        
        val fName = "DainikExpress_Report_${System.currentTimeMillis()}.html"
        return saveFileToDownloads(context, fName, "text/html", html.toByteArray())
    }

    // =========================================================================
    // SAVE FILE NATIVELY TO DOWNLOADS DIRECTORY
    // =========================================================================
    private fun saveFileToDownloads(context: Context, fileName: String, mimeType: String, data: ByteArray): Uri? {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Modern Android uses MediaStore.Downloads - needs NO storage permissions!
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    val outStream: OutputStream? = resolver.openOutputStream(uri)
                    outStream?.use {
                        it.write(data)
                    }
                    Log.d(TAG, "File saved beautifully via MediaStore: $fileName")
                    Toast.makeText(context, "ডাউনলোড সম্পন্ন হয়েছে!\nফাইলটি Downloads ফোল্ডারে সংরক্ষিত হয়েছে।", Toast.LENGTH_LONG).show()
                    return uri
                }
            } else {
                // Legacy Android fallback - saves to standard external files
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) {
                    downloadsDir.mkdirs()
                }
                val file = File(downloadsDir, fileName)
                FileOutputStream(file).use {
                    it.write(data)
                }
                Log.d(TAG, "File saved nicely in Legacy Downloads: ${file.absolutePath}")
                Toast.makeText(context, "ডাউনলোড সম্পন্ন হয়েছে!\nDownloads ফোল্ডারে সংরক্ষিত হয়েছে।", Toast.LENGTH_LONG).show()
                return Uri.fromFile(file)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving file to local downloads: ${e.message}")
            Toast.makeText(context, "ডাউনলোড ব্যর্থ হয়েছে! অনুগ্রহ করে আবার চেষ্টা করুন।", Toast.LENGTH_SHORT).show()
        }
        return null
    }

    // =========================================================================
    // EXPORT COMPLETE DATABASE TO JSON FILE
    // =========================================================================
    fun exportDatabaseToJson(
        context: Context,
        transactions: List<Transaction>,
        shoppingLists: List<Pair<ShoppingList, List<ShoppingItem>>>,
        debts: List<Pair<Debt, List<DebtPayment>>>,
        goals: List<Pair<SavingsGoal, List<SavingsLog>>>
    ): Uri? {
        try {
            val rootObj = JSONObject()
            
            // 1. Transactions
            val txArray = JSONArray()
            transactions.forEach { tx ->
                val obj = JSONObject().apply {
                    put("id", tx.id)
                    put("amount", tx.amount)
                    put("isIncome", tx.isIncome)
                    put("category", tx.category)
                    put("date", tx.date)
                    put("sourceOrNote", tx.sourceOrNote)
                    put("note", tx.note)
                }
                txArray.put(obj)
            }
            rootObj.put("transactions", txArray)

            // 2. Shopping Lists
            val listingsArray = JSONArray()
            shoppingLists.forEach { pair ->
                val listObj = JSONObject().apply {
                    put("id", pair.first.id)
                    put("title", pair.first.title)
                    put("createdAt", pair.first.createdAt)
                    put("isArchived", pair.first.isArchived)
                    
                    val itemsArray = JSONArray()
                    pair.second.forEach { item ->
                        val itemObj = JSONObject().apply {
                            put("id", item.id)
                            put("name", item.name)
                            put("quantity", item.quantity)
                            put("estimatedPrice", item.estimatedPrice)
                            put("finalPrice", item.finalPrice)
                            put("isPurchased", item.isPurchased)
                            put("note", item.note)
                        }
                        itemsArray.put(itemObj)
                    }
                    put("items", itemsArray)
                }
                listingsArray.put(listObj)
            }
            rootObj.put("shopping_lists", listingsArray)

            // 3. Debts & Payments
            val debtsArray = JSONArray()
            debts.forEach { pair ->
                val debtObj = JSONObject().apply {
                    put("id", pair.first.id)
                    put("personName", pair.first.personName)
                    put("phoneNumber", pair.first.phoneNumber)
                    put("amount", pair.first.amount)
                    put("remainingAmount", pair.first.remainingAmount)
                    put("isOwedToMe", pair.first.isOwedToMe)
                    put("date", pair.first.date)
                    put("note", pair.first.note)
                    put("isCompleted", pair.first.isCompleted)
                    
                    val paymentsArray = JSONArray()
                    pair.second.forEach { payment ->
                        val payObj = JSONObject().apply {
                            put("id", payment.id)
                            put("amountPaid", payment.amountPaid)
                            put("timestamp", payment.timestamp)
                            put("note", payment.note)
                        }
                        paymentsArray.put(payObj)
                    }
                    put("payments", paymentsArray)
                }
                debtsArray.put(debtObj)
            }
            rootObj.put("debts", debtsArray)

            // 4. Savings
            val savingsArray = JSONArray()
            goals.forEach { pair ->
                val goalObj = JSONObject().apply {
                    put("id", pair.first.id)
                    put("name", pair.first.name)
                    put("targetAmount", pair.first.targetAmount)
                    put("currentAmount", pair.first.currentAmount)
                    put("deadline", pair.first.deadline)
                    put("note", pair.first.note)
                    put("isCompleted", pair.first.isCompleted)
                    
                    val logsArray = JSONArray()
                    pair.second.forEach { log ->
                        val logObj = JSONObject().apply {
                            put("id", log.id)
                            put("amount", log.amount)
                            put("timestamp", log.timestamp)
                            put("note", log.note)
                        }
                        logsArray.put(logObj)
                    }
                    put("logs", logsArray)
                }
                savingsArray.put(goalObj)
            }
            rootObj.put("savings_goals", savingsArray)

            val jsonString = rootObj.toString(4)
            val fileName = "DainikExpress_Backup_${System.currentTimeMillis()}.json"
            return saveFileToDownloads(context, fileName, "application/json", jsonString.toByteArray())
        } catch (e: Exception) {
            Log.e(TAG, "Error compiling Database JSON: ${e.message}")
            Toast.makeText(context, "ব্যাকআপ ফাইল তৈরিতে ত্রুটি দেখা দিয়েছে!", Toast.LENGTH_SHORT).show()
            return null
        }
    }

    // =========================================================================
    // RESTORE DATABASE FROM IMPORTED BINDING JSON STRING
    // =========================================================================
    fun parseJsonBackup(jsonStr: String): CloudBackupSnapshot? {
        try {
            val root = JSONObject(jsonStr)
            
            // 1. Transactions
            val transactionsList = mutableListOf<Transaction>()
            if (root.has("transactions")) {
                val array = root.getJSONArray("transactions")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    transactionsList.add(
                        Transaction(
                            amount = obj.optDouble("amount", 0.0),
                            isIncome = obj.optBoolean("isIncome", false),
                            category = obj.optString("category", "অন্যান্য"),
                            date = obj.optLong("date", System.currentTimeMillis()),
                            sourceOrNote = obj.optString("sourceOrNote", ""),
                            note = obj.optString("note", "")
                        )
                    )
                }
            }

            // 2. Shopping Lists
            val shoppingList = mutableListOf<Pair<ShoppingList, List<ShoppingItem>>>()
            if (root.has("shopping_lists")) {
                val array = root.getJSONArray("shopping_lists")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val sList = ShoppingList(
                        title = obj.optString("title", "বাজার তালিকা"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        isArchived = obj.optBoolean("isArchived", false)
                    )
                    
                    val itemsList = mutableListOf<ShoppingItem>()
                    if (obj.has("items")) {
                        val itemsArray = obj.getJSONArray("items")
                        for (j in 0 until itemsArray.length()) {
                            val itemObj = itemsArray.getJSONObject(j)
                            itemsList.add(
                                ShoppingItem(
                                    listId = 0L, // will be mapped when saving
                                    name = itemObj.optString("name", ""),
                                    quantity = itemObj.optString("quantity", ""),
                                    estimatedPrice = itemObj.optDouble("estimatedPrice", 0.0),
                                    finalPrice = itemObj.optDouble("finalPrice", 0.0),
                                    isPurchased = itemObj.optBoolean("isPurchased", false),
                                    note = itemObj.optString("note", "")
                                )
                            )
                        }
                    }
                    shoppingList.add(Pair(sList, itemsList))
                }
            }

            // 3. Debts & Payments
            val debtsList = mutableListOf<Pair<Debt, List<DebtPayment>>>()
            if (root.has("debts")) {
                val array = root.getJSONArray("debts")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val debtObj = Debt(
                        personName = obj.optString("personName", "অজ্ঞাতনামা"),
                        phoneNumber = obj.optString("phoneNumber", ""),
                        amount = obj.optDouble("amount", 0.0),
                        remainingAmount = obj.optDouble("remainingAmount", 0.0),
                        isOwedToMe = obj.optBoolean("isOwedToMe", false),
                        date = obj.optLong("date", System.currentTimeMillis()),
                        note = obj.optString("note", ""),
                        isCompleted = obj.optBoolean("isCompleted", false)
                    )
                    
                    val paymentsList = mutableListOf<DebtPayment>()
                    if (obj.has("payments")) {
                        val payArray = obj.getJSONArray("payments")
                        for (j in 0 until payArray.length()) {
                            val payObj = payArray.getJSONObject(j)
                            paymentsList.add(
                                DebtPayment(
                                    debtId = 0L,
                                    amountPaid = payObj.optDouble("amountPaid", 0.0),
                                    timestamp = payObj.optLong("timestamp", System.currentTimeMillis()),
                                    note = payObj.optString("note", "")
                                )
                            )
                        }
                    }
                    debtsList.add(Pair(debtObj, paymentsList))
                }
            }

            // 4. Savings Goals
            val savingsList = mutableListOf<Pair<SavingsGoal, List<SavingsLog>>>()
            if (root.has("savings_goals")) {
                val array = root.getJSONArray("savings_goals")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val goalObj = SavingsGoal(
                        name = obj.optString("name", "নতুন লক্ষ্য"),
                        targetAmount = obj.optDouble("targetAmount", 0.0),
                        currentAmount = obj.optDouble("currentAmount", 0.0),
                        deadline = obj.optLong("deadline", System.currentTimeMillis()),
                        note = obj.optString("note", ""),
                        isCompleted = obj.optBoolean("isCompleted", false)
                    )
                    
                    val logsList = mutableListOf<SavingsLog>()
                    if (obj.has("logs")) {
                        val logArray = obj.getJSONArray("logs")
                        for (j in 0 until logArray.length()) {
                            val logObj = logArray.getJSONObject(j)
                            logsList.add(
                                SavingsLog(
                                    goalId = 0L,
                                    amount = logObj.optDouble("amount", 0.0),
                                    timestamp = logObj.optLong("timestamp", System.currentTimeMillis()),
                                    note = logObj.optString("note", "")
                                )
                            )
                        }
                    }
                    savingsList.add(Pair(goalObj, logsList))
                }
            }

            return CloudBackupSnapshot(
                transactions = transactionsList,
                shoppingLists = shoppingList,
                debts = debtsList,
                savingsGoals = savingsList
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing json backup file: ${e.message}")
            return null
        }
    }

    // =========================================================================
    // INTENT SHARE SHEET INTEGRATION
    // =========================================================================
    fun shareFileViaSystem(context: Context, fileUri: Uri) {
        try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = context.contentResolver.getType(fileUri) ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "দৈনিক এক্সপ্রেস ফাইল শেয়ার করুন:"))
        } catch (e: Exception) {
            Log.e(TAG, "Error initiating system share: ${e.message}")
            Toast.makeText(context, "শেয়ার প্রসেস চালাতে সমস্যা হয়েছে!", Toast.LENGTH_SHORT).show()
        }
    }
}
