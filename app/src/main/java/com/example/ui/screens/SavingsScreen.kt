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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SavingsGoal
import com.example.data.model.SavingsLog
import com.example.ui.theme.GreenIncome
import com.example.ui.theme.RedExpense
import com.example.ui.theme.GoldSavings
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val activeLogs by viewModel.currentSavingsLogs.collectAsState()

    var viewingGoalDetails by remember { mutableStateOf<SavingsGoal?>(null) }

    // Dialog state for new Goal
    var showCreateGoalDialog by remember { mutableStateOf(false) }
    var goalName by remember { mutableStateOf("") }
    var goalTarget by remember { mutableStateOf("") }
    var goalNote by remember { mutableStateOf("") }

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

    // Dialog state for adding money
    var showAddMoneyDialog by remember { mutableStateOf(false) }
    var installmentAmountInput by remember { mutableStateOf("") }
    var installmentNoteInput by remember { mutableStateOf("") }
    var linkIncomeChecked by remember { mutableStateOf(true) }

    // Observe logs when inspecting
    LaunchedEffect(viewingGoalDetails) {
        viewingGoalDetails?.let {
            viewModel.loadSavingsLogs(it.id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = viewingGoalDetails?.let { "সঞ্চয়ের হিসাব বিবরণী" } ?: "লক্ষ্যভিত্তিক সঞ্চয় ক্যাবিনেট", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (viewingGoalDetails != null) {
                            viewingGoalDetails = null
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
            if (viewingGoalDetails == null) {
                FloatingActionButton(
                    onClick = { showCreateGoalDialog = true },
                    containerColor = GoldSavings,
                    contentColor = Color.White
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "নতুন লক্ষ্য তৈরি")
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
            if (viewingGoalDetails == null) {
                if (savingsGoals.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🎯", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "আপনার কোনো সঞ্চয় লক্ষ্য খোলা নেই। ল্যাপটপ, ফোন বা জরুরি ফান্ড কিনতে একটি লক্ষ্য তৈরি করতে নীচের বোতামটি চাপুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(savingsGoals) { goal ->
                            SavingsGoalRowCard(goal = goal, onClick = { viewingGoalDetails = goal })
                        }
                    }
                }
            } else {
                val activeGoal = viewingGoalDetails!!
                // Sync dynamic changes in case money added
                val liveGoal = savingsGoals.firstOrNull { it.id == activeGoal.id } ?: activeGoal

                val isCompleted = liveGoal.currentAmount >= liveGoal.targetAmount
                val progressRatio = if (liveGoal.targetAmount > 0) (liveGoal.currentAmount / liveGoal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f

                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(liveGoal.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = GoldSavings)
                            
                            if (isCompleted) {
                                Box(
                                    modifier = Modifier
                                        .background(GreenIncome.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                        .padding(vertical = 4.dp, horizontal = 12.dp)
                                ) {
                                    Text("🎉 লক্ষ্য পূরণ!", color = GreenIncome, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }

                        if (isCompleted) {
                            Text(
                                "অভিনন্দন! আপনি সফলভাবে আপনার সঞ্চয় লক্ষ্যমাত্রা পূরণ করেছেন! 🌟", 
                                fontWeight = FontWeight.Bold, 
                                fontSize = 13.sp, 
                                color = GreenIncome,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        Text("লক্ষ্যমাত্রা বাজেট: ৳ ${liveGoal.targetAmount.toInt()}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("সময়সীমা: ${formatter.format(Date(liveGoal.deadline))}", fontSize = 12.sp, color = Color.Gray)
                        if (liveGoal.note.isNotEmpty()) {
                            Text("নোট: ${liveGoal.note}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }

                        Divider(modifier = Modifier.padding(vertical = 4.dp))

                        Text("সংগৃহীত সঞ্চয়: ৳ ${liveGoal.currentAmount.toInt()}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GreenIncome)
                        
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(8.dp)),
                            color = GoldSavings,
                            trackColor = GoldSavings.copy(alpha = 0.2f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { showAddMoneyDialog = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = GoldSavings)
                            ) {
                                Text("টাকা জমা করুন ＋", color = Color.White)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("সঞ্চয় ডায়েরি ও কিস্তি সমূহ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = {
                        viewModel.removeSavingsGoal(liveGoal)
                        viewingGoalDetails = null
                    }) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "লক্ষ্য মুছে ফেলুন", tint = RedExpense)
                    }
                }

                if (activeLogs.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("কোনো সঞ্চয় লেনদেন রেকর্ড করা হয়নি।", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activeLogs) { log ->
                            SavingsLogRow(log = log)
                        }
                    }
                }
            }
        }
    }

    // CREATE SAVINGS GOAL DIALOG
    if (showCreateGoalDialog) {
        AlertDialog(
            onDismissRequest = { showCreateGoalDialog = false },
            title = { Text("নতুন লক্ষ্য স্থাপন করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goalName,
                        onValueChange = { goalName = it },
                        label = { Text("লক্ষ্যের নাম (যেমন: ল্যাপটপ কেনা, ইমার্জেন্সি ফান্ড) *") },
                        modifier = Modifier.fillMaxWidth().testTag("savings_goal_name_input")
                    )
                    OutlinedTextField(
                        value = goalTarget,
                        onValueChange = { goalTarget = it },
                        label = { Text("লক্ষ্যমাত্রা বাজেট (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("savings_target_input")
                    )
                    OutlinedTextField(
                        value = dateString,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("পূরণের লক্ষ্যমাত্রা শেষ তারিখ") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { datePickerDialog.show() }) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = "তারিখ বাছাই")
                            }
                        }
                    )
                    OutlinedTextField(
                        value = goalNote,
                        onValueChange = { goalNote = it },
                        label = { Text("সংক্ষিপ্ত নোট ও ডেসক্রিপশন") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trg = goalTarget.toDoubleOrNull()
                        if (goalName.trim().isNotEmpty() && trg != null && trg > 0) {
                            viewModel.addSavingsGoal(
                                name = goalName.trim(),
                                targetAmount = trg,
                                deadline = selectedDateInMillis,
                                note = goalNote.trim()
                            )
                            goalName = ""
                            goalTarget = ""
                            goalNote = ""
                            showCreateGoalDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_savings_goal_button")
                ) {
                    Text("সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGoalDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // ADD SAVINGS TRANSACTION DIALOG
    if (showAddMoneyDialog) {
        val detailGoal = viewingGoalDetails!!
        AlertDialog(
            onDismissRequest = { showAddMoneyDialog = false },
            title = { Text("সঞ্চয় ফান্ডে টাকা জমা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = installmentAmountInput,
                        onValueChange = { installmentAmountInput = it },
                        label = { Text("টাকার পরিমাণ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = installmentNoteInput,
                        onValueChange = { installmentNoteInput = it },
                        label = { Text("উৎস বা নোট (যেমন: ঈদ বোনাস, স্যালারি পকেট)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { linkIncomeChecked = !linkIncomeChecked }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = linkIncomeChecked,
                            onCheckedChange = { linkIncomeChecked = it }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "আয় ক্যাবিনেটে স্বয়ংক্রিয়ভাবে 'বিনিয়োগ' ক্যাটাগরিতে যোগ করুন",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val inst = installmentAmountInput.toDoubleOrNull()
                        if (inst != null && inst > 0) {
                            viewModel.recordSavingsInstallment(
                                goalId = detailGoal.id,
                                amount = inst,
                                note = installmentNoteInput.trim(),
                                linkToIncome = linkIncomeChecked,
                                incomeSource = "সঞ্চয় কিস্তি (${detailGoal.name})"
                            )
                            installmentAmountInput = ""
                            installmentNoteInput = ""
                            showAddMoneyDialog = false
                        }
                    }
                ) {
                    Text("জমা দিন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMoneyDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
fun SavingsGoalRowCard(goal: SavingsGoal, onClick: () -> Unit) {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    val progressRatio = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val percent = (progressRatio * 100).toInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(GoldSavings.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🎯", fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(goal.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                Text(
                    text = "$percent%",
                    fontWeight = FontWeight.Bold,
                    color = GoldSavings,
                    fontSize = 14.sp
                )
            }

            LinearProgressIndicator(
                progress = { progressRatio },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = GoldSavings,
                trackColor = GoldSavings.copy(alpha = 0.2f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("তারিখ: ${formatter.format(Date(goal.deadline))}", fontSize = 10.sp, color = Color.Gray)
                Text(
                    text = "৳ ${goal.currentAmount.toInt()} / ৳ ${goal.targetAmount.toInt()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SavingsLogRow(log: SavingsLog) {
    val formatter = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault())
    val dateStr = formatter.format(Date(log.timestamp))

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
                text = if (log.note.isNotEmpty()) log.note else "সঞ্চয় ডিপোজিট",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(dateStr, fontSize = 11.sp, color = Color.Gray)
        }
        Text(
            text = "৳ ${log.amount.toInt()}",
            fontWeight = FontWeight.Bold,
            color = GreenIncome,
            fontSize = 15.sp
        )
    }
}
