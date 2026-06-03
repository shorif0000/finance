package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Debt
import com.example.data.model.DebtPayment
import com.example.ui.theme.GreenIncome
import com.example.ui.theme.RedExpense
import com.example.ui.theme.BlueDebt
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val debts by viewModel.debts.collectAsState()
    val activePayments by viewModel.currentDebtPayments.collectAsState()

    // Screen tab selection (0 = "আমার পাওনা / Others Owe Me", 1 = "আমার দেনা / I Owe Others")
    var selectedTab by remember { mutableStateOf(0) }
    var viewingDebtDetails by remember { mutableStateOf<Debt?>(null) }

    // Dialog state for new Debt creation
    var showCreateDebtDialog by remember { mutableStateOf(false) }
    var personName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var debtAmount by remember { mutableStateOf("") }
    var debtNote by remember { mutableStateOf("") }
    
    // Date picker
    val calendar = Calendar.getInstance()
    var selectedDateInMillis by remember { mutableStateOf(calendar.timeInMillis) }
    val formatter = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
    var dateString by remember { mutableStateOf(formatter.format(calendar.time)) }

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

    // Dialog state for recording a payment
    var showPayDialog by remember { mutableStateOf(false) }
    var paymentAmountInput by remember { mutableStateOf("") }
    var paymentNoteInput by remember { mutableStateOf("") }

    // Watch payments when inspecting details
    LaunchedEffect(viewingDebtDetails) {
        viewingDebtDetails?.let {
            viewModel.loadDebtPayments(it.id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = viewingDebtDetails?.let { "হিসাব বিবরনী" } ?: "দেনা-পাওনা বিবরণী", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (viewingDebtDetails != null) {
                            viewingDebtDetails = null
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            )
        },
        floatingActionButton = {
            if (viewingDebtDetails == null) {
                FloatingActionButton(
                    onClick = { showCreateDebtDialog = true },
                    containerColor = BlueDebt,
                    contentColor = Color.White
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "যোগ করুন")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (viewingDebtDetails == null) {
                // Display Owe / Owed tabs selection
                TabRow(
                    selectedTabIndex = selectedTab,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).padding(bottom = 12.dp),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("আমার পাওনা 📈", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("আমার দেনা 📉", fontWeight = FontWeight.Bold) }
                    )
                }

                val currentOwedList = debts.filter {
                    val isOwedMe = (selectedTab == 0)
                    it.isOwedToMe == isOwedMe
                }

                // Splitting into Active and Completed
                val activeDebts = currentOwedList.filter { !it.isCompleted }
                val completedDebts = currentOwedList.filter { it.isCompleted }

                if (currentOwedList.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("💸", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                if (selectedTab == 0) "অন্য কেউ আপনার কাছে টাকা পাবে কি? পাওনার তালিকা যোগ করতে নীচের বোতামটি চাপুন।"
                                else "আপনি কারো কাছ থেকে কর্য বা দেনা নিয়েছিলেন কি? পরিশোধ পরিকল্পনা যোগ করুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeDebts.isNotEmpty()) {
                            item {
                                Text("চলতি লেনদেন তালিকা (${activeDebts.size})", fontWeight = FontWeight.Bold, color = BlueDebt, style = MaterialTheme.typography.titleMedium)
                            }
                            items(activeDebts) { d ->
                                DebtRowCard(debt = d, onClick = { viewingDebtDetails = d })
                            }
                        }

                        if (completedDebts.isNotEmpty()) {
                            item {
                                Text("পরিশোধ আর্কাভ (${completedDebts.size})", fontWeight = FontWeight.Bold, color = Color.Gray, style = MaterialTheme.typography.titleMedium)
                            }
                            items(completedDebts) { d ->
                                DebtRowCard(debt = d, onClick = { viewingDebtDetails = d })
                            }
                        }
                    }
                }
            } else {
                // Viewing Detail payment timelines
                val activeDebt = viewingDebtDetails!!
                // Reload live stats dynamically in case payment added
                val liveDebt = debts.firstOrNull { it.id == activeDebt.id } ?: activeDebt

                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(liveDebt.personName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = BlueDebt)
                        if (liveDebt.phoneNumber.isNotEmpty()) {
                            Text("ফোন নম্বর: ${liveDebt.phoneNumber}", fontSize = 13.sp)
                        }
                        Text("মোট গৃহীত মূল টাকা: ৳ ${liveDebt.amount.toInt()}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("তারিখ: ${formatter.format(Date(liveDebt.date))}", fontSize = 12.sp)
                        if (liveDebt.note.isNotEmpty()) {
                            Text("নোট: ${liveDebt.note}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        }

                        Divider(modifier = Modifier.padding(vertical = 8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("বাকি বকেয়া বকেয়া", fontSize = 11.sp, color = Color.Gray)
                                Text("৳ ${liveDebt.remainingAmount.toInt()}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = if (liveDebt.isCompleted) GreenIncome else RedExpense)
                            }

                            if (!liveDebt.isCompleted) {
                                Button(
                                    onClick = { showPayDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = BlueDebt)
                                ) {
                                    Text(if (liveDebt.isOwedToMe) "আদায় নথিভুক্ত" else "পরিশোধ করুন", color = Color.White)
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .background(GreenIncome.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                        .padding(vertical = 4.dp, horizontal = 12.dp)
                                ) {
                                    Text("সম্পূর্ণ পরিশোধিত", color = GreenIncome, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("লেনদেন বা পরিশোধ ইতিহাস", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = {
                        viewModel.removeDebt(liveDebt)
                        viewingDebtDetails = null
                    }) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "তথ্য মুছে ফেলুন", tint = RedExpense)
                    }
                }

                if (activePayments.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("পরিশোধের কোনো ডায়েরি পাওয়া যায়নি।", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activePayments) { p ->
                            PaymentRowItem(payment = p)
                        }
                    }
                }
            }
        }
    }

    // CREATE NEW DEBT DIALOG
    if (showCreateDebtDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDebtDialog = false },
            title = { Text(if (selectedTab == 0) "নতুন পাওনার খতিয়ান" else "নতুন দেনা পরিশোধ বিবরণী") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = personName,
                        onValueChange = { personName = it },
                        label = { Text("ব্যক্তির নাম *") },
                        modifier = Modifier.fillMaxWidth().testTag("debt_name_input")
                    )
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("ফোন নম্বর (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = debtAmount,
                        onValueChange = { debtAmount = it },
                        label = { Text("টাকার পরিমাণ (Taka) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("debt_amount_input")
                    )
                    OutlinedTextField(
                        value = dateString,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("তারিখ") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { datePickerDialog.show() }) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = "তারিখ বাছবিচার")
                            }
                        }
                    )
                    OutlinedTextField(
                        value = debtNote,
                        onValueChange = { debtNote = it },
                        label = { Text("নোট") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amtVal = debtAmount.toDoubleOrNull()
                        if (personName.trim().isNotEmpty() && amtVal != null && amtVal > 0) {
                            viewModel.addDebt(
                                name = personName.trim(),
                                phone = phoneNumber.trim(),
                                amount = amtVal,
                                isOwedToMe = selectedTab == 0,
                                date = selectedDateInMillis,
                                note = debtNote.trim()
                            )
                            personName = ""
                            phoneNumber = ""
                            debtAmount = ""
                            debtNote = ""
                            showCreateDebtDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_debt_button")
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDebtDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // RECORD A PAYMENT DIALOG
    if (showPayDialog) {
        val detailDebt = viewingDebtDetails!!
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text(if (detailDebt.isOwedToMe) "আদায় যোগ করুন" else "পরিশোধ লিখুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paymentAmountInput,
                        onValueChange = { paymentAmountInput = it },
                        label = { Text("পরিশোধের টাকার পরিমাণ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paymentNoteInput,
                        onValueChange = { paymentNoteInput = it },
                        label = { Text("পরিশোধের নোট (যেমন: ব্র্যাক ব্যাংক, নগদ)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val payAmt = paymentAmountInput.toDoubleOrNull()
                        if (payAmt != null && payAmt > 0) {
                            viewModel.recordDebtPayment(
                                debtId = detailDebt.id,
                                amount = payAmt,
                                note = paymentNoteInput.trim()
                            )
                            paymentAmountInput = ""
                            paymentNoteInput = ""
                            showPayDialog = false
                        }
                    }
                ) {
                    Text("নিশ্চিত করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
fun DebtRowCard(debt: Debt, onClick: () -> Unit) {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    val diff = debt.amount - debt.remainingAmount

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (debt.isCompleted) Color.Gray.copy(alpha = 0.15f)
                        else if (debt.isOwedToMe) GreenIncome.copy(alpha = 0.15f)
                        else RedExpense.copy(alpha = 0.15f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (debt.isCompleted) "✓" else if (debt.isOwedToMe) "▲" else "▼",
                    color = if (debt.isCompleted) Color.Gray else if (debt.isOwedToMe) GreenIncome else RedExpense,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(debt.personName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("তারিখ: ${formatter.format(Date(debt.date))} • মূল: ৳${debt.amount.toInt()}", fontSize = 11.sp, color = Color.Gray)
                if (diff > 0 && !debt.isCompleted) {
                    Text("পরিশোধিত: ৳${diff.toInt()}", fontSize = 11.sp, color = GreenIncome)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "৳ ${debt.remainingAmount.toInt()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (debt.isCompleted) Color.Gray else if (debt.isOwedToMe) GreenIncome else RedExpense
                )
                Text(
                    text = if (debt.isCompleted) "মিলিত" else "বকেয়া",
                    fontSize = 10.sp,
                    color = if (debt.isCompleted) Color.Gray else RedExpense
                )
            }
        }
    }
}

@Composable
fun PaymentRowItem(payment: DebtPayment) {
    val formatter = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault())
    val dateStr = formatter.format(Date(payment.timestamp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (payment.note.isNotEmpty()) payment.note else "আংশিক ক্লিয়ারেন্স",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(dateStr, fontSize = 11.sp, color = Color.Gray)
        }
        Text(
            text = "৳ ${payment.amountPaid.toInt()}",
            fontWeight = FontWeight.Bold,
            color = GreenIncome,
            fontSize = 15.sp
        )
    }
}
