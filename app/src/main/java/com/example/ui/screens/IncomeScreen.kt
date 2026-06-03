package com.example.ui.screens

import android.widget.Toast
import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Transaction
import com.example.ui.theme.GreenIncome
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val transactions by viewModel.transactions.collectAsState()
    val customCategories by viewModel.customCategories.collectAsState()

    // Filter income transactions
    val incomeList = transactions.filter { it.isIncome }

    // Preset categories
    val presetCategories = listOf("বেতন", "ফ্রিল্যান্সিং", "এয়ারড্রপ", "টেস্টনেট", "ব্যবসা", "উপহার", "বিনিয়োগ", "অন্যান্য")
    val allCategories = presetCategories + customCategories.filter { it.isIncome }.map { it.name }

    // Form parameters
    var amount by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(presetCategories.first()) }
    var source by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    
    // Date picker state
    val calendar = Calendar.getInstance()
    var selectedDateInMillis by remember { mutableStateOf(calendar.timeInMillis) }
    val formatter = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
    var dateString by remember { mutableStateOf(formatter.format(calendar.time)) }

    // Dialog state for adding custom category
    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var customCategoryName by remember { mutableStateOf("") }

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val selectCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
            }
            selectedDateInMillis = selectCal.timeInMillis
            dateString = formatter.format(selectCal.time)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("আয় বা ইনকাম ক্যাবিনেট", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Stats summary card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GreenIncome.copy(alpha = 0.12f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("মোট অর্জিত আয়", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GreenIncome)
                        Text(
                            text = "৳ ${incomeList.sumOf { it.amount }.toInt()}",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = GreenIncome
                        )
                    }
                }
            }

            // Record input Form
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("নতুন আয় যোগ করুন", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = GreenIncome)
                        
                        // Amount input (টাকার পরিমাণ)
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            label = { Text("টাকার পরিমাণ (Taka) *") },
                            modifier = Modifier.fillMaxWidth().testTag("income_amount_input"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenIncome, focusedLabelColor = GreenIncome)
                        )

                        // Source of income (উৎস)
                        OutlinedTextField(
                            value = source,
                            onValueChange = { source = it },
                            label = { Text("আয়ের উৎস (Source) *") },
                            modifier = Modifier.fillMaxWidth().testTag("income_source_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenIncome, focusedLabelColor = GreenIncome)
                        )

                        // Category Dropdown Selection
                        Column {
                            Text("আয়ের ক্যাটাগরি সিলেক্ট করুন", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            // Horizontal wrapping list of categories for ease
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                var expandedCat by remember { mutableStateOf(false) }
                                Box(modifier = Modifier.weight(1f)) {
                                    Button(
                                        onClick = { expandedCat = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), contentColor = MaterialTheme.colorScheme.onSurface)
                                    ) {
                                        Text("$selectedCategory ▼", fontWeight = FontWeight.Bold)
                                    }
                                    DropdownMenu(
                                        expanded = expandedCat,
                                        onDismissRequest = { expandedCat = false }
                                    ) {
                                        allCategories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat) },
                                                onClick = {
                                                    selectedCategory = cat
                                                    expandedCat = false
                                                }
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { showCustomCategoryDialog = true },
                                    modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = "ক্যাটাগরি যোগ করুন", tint = Color.White)
                                }
                            }
                        }

                        // Date of income (তারিখ)
                        OutlinedTextField(
                            value = dateString,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("তারিখ (Date)") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { datePickerDialog.show() }) {
                                    Icon(imageVector = Icons.Default.Edit, contentDescription = "তারিখ বাছাই করুন")
                                }
                            }
                        )

                        // Optional Note (নোট)
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("নোট (ঐচ্ছিক)") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Submit Button
                        Button(
                            onClick = {
                                val amtValue = amount.toDoubleOrNull()
                                if (amtValue == null || amtValue <= 0) {
                                    Toast.makeText(context, "অনুগ্রহ করে সঠিক টাকার পরিমাণ দিন", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (source.trim().isEmpty()) {
                                    Toast.makeText(context, "আয়ের উৎস পূরণ করা আবশ্যক!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.addTransaction(
                                    amount = amtValue,
                                    isIncome = true,
                                    category = selectedCategory,
                                    date = selectedDateInMillis,
                                    source = source.trim(),
                                    note = note.trim()
                                )
                                // Clear Form
                                amount = ""
                                source = ""
                                note = ""
                                Toast.makeText(context, "নতুন আয়ের তথ্য যোগ হয়েছে!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_income_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = GreenIncome)
                        ) {
                            Text("আয় যুক্ত করুন", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            // Historic Income Entries List block
            item {
                Text("আয় বিবরণী তালিকা", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }

            if (incomeList.isEmpty()) {
                item {
                    Text(
                        "এখনো কোনো আয়ের তথ্য সংরক্ষণ করা হয়নি।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                items(incomeList) { tx ->
                    IncomeRowItem(tx = tx, onDelete = { viewModel.removeTransaction(tx) })
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Modal dialog to add custom category
    if (showCustomCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCustomCategoryDialog = false },
            title = { Text("নতুন কাস্টম আয়ের ক্যাটাগরি") },
            text = {
                OutlinedTextField(
                    value = customCategoryName,
                    onValueChange = { customCategoryName = it },
                    label = { Text("ক্যাটাগরির নাম") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customCategoryName.trim().isNotEmpty()) {
                            viewModel.addCustomCategory(
                                name = customCategoryName.trim(),
                                isIncome = true,
                                iconName = "money"
                            )
                            selectedCategory = customCategoryName.trim()
                            customCategoryName = ""
                            showCustomCategoryDialog = false
                            Toast.makeText(context, "কাস্টম ক্যাটাগরি যোগ করা হয়েছে!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomCategoryDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
fun IncomeRowItem(tx: Transaction, onDelete: () -> Unit) {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    val dateStr = formatter.format(Date(tx.date))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(GreenIncome.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("▲", color = GreenIncome, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(tx.sourceOrNote, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("${tx.category} • $dateStr", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            if (tx.note.isNotEmpty()) {
                Text(tx.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }

        Text("+৳${tx.amount.toInt()}", fontWeight = FontWeight.Bold, color = GreenIncome, fontSize = 15.sp)
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(onClick = onDelete) {
            Icon(imageVector = Icons.Default.Delete, contentDescription = "মুছে ফেলুন", tint = Color.Gray)
        }
    }
}
