package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ChartSlice
import com.example.ui.components.CategoryExpensePieChart
import com.example.ui.components.IncomeExpenseComparisonChart
import com.example.ui.components.SavingsMilestonesChart
import com.example.ui.theme.GreenIncome
import com.example.ui.theme.RedExpense
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val transactions by viewModel.transactions.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()

    // 1. Calculations
    val totalIncome = transactions.filter { it.isIncome }.sumOf { it.amount }
    val totalExpense = transactions.filter { !it.isIncome }.sumOf { it.amount }
    
    // Group Expense by Category
    val expenseCategories = transactions.filter { !it.isIncome }
        .groupBy { it.category }
        .mapValues { entry -> entry.value.sumOf { it.amount } }

    val colors = listOf(
        Color(0xFFE53935), Color(0xFFD81B60), Color(0xFF8E24AA), 
        Color(0xFF5E35B1), Color(0xFF3949AB), Color(0xFF1E88E5), 
        Color(0xFF039BE5), Color(0xFF00ACC1), Color(0xFF00897B), 
        Color(0xFF43A047), Color(0xFF7CB342), Color(0xFFC0CA33), 
        Color(0xFFFDD835), Color(0xFFFFB300), Color(0xFFF4511E)
    )

    val expenseSlices = expenseCategories.entries.mapIndexed { index, entry ->
        ChartSlice(
            name = entry.key,
            amount = entry.value,
            color = colors[index % colors.size]
        )
    }.sortedByDescending { it.amount }

    // Aggregate savings goals totals
    val savingsTarget = savingsGoals.sumOf { it.targetAmount }
    val savingsSaved = savingsGoals.sumOf { it.currentAmount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("আর্থিক আউটলাইন ও রিপোর্টস", fontWeight = FontWeight.Bold) },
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
            // Stats balance box
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("মোট সঞ্চয় সঞ্চিতি (ব্যালেন্স)", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = "৳ ${(totalIncome - totalExpense).toInt()}",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("সর্বমোট আয়", fontSize = 11.sp, color = Color.Gray)
                                Text("৳ ${totalIncome.toInt()}", fontWeight = FontWeight.Bold, color = GreenIncome)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("সর্বমোট খরচ", fontSize = 11.sp, color = Color.Gray)
                                Text("৳ ${totalExpense.toInt()}", fontWeight = FontWeight.Bold, color = RedExpense)
                            }
                        }
                    }
                }
            }

            // Custom Charts rendering
            item {
                IncomeExpenseComparisonChart(
                    incomeAmount = totalIncome,
                    expenseAmount = totalExpense
                )
            }

            item {
                CategoryExpensePieChart(slices = expenseSlices)
            }

            if (savingsTarget > 0) {
                item {
                    SavingsMilestonesChart(
                        targetAmount = savingsTarget,
                        savedAmount = savingsSaved
                    )
                }
            }

            // Document Export trigger panel
            item {
                Text("রিপোর্ট ডাউনলোড ও শেয়ার করুন", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Export Excel CSV
                        Button(
                            onClick = { viewModel.triggerExcelCSVExport() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = GreenIncome),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Share, contentDescription = "এক্সেল ডাউনলোড", tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("গুগল শিট / এক্সেল ফাইল (.csv) সংরক্ষণ", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Export HTML Report
                        Button(
                            onClick = { viewModel.triggerHTMLReportExport() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Share, contentDescription = "এইচটিএমএল রিপোর্ট", tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("এইচটিএমএল ডেক্সটপ রিপোর্ট (.html) শেয়ার করুন", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Export JSON Backup
                        Button(
                            onClick = { viewModel.triggerJsonBackup() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Share, contentDescription = "ব্যাকআপ", tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("সম্পূর্ণ ডেটাবেস ব্যাকআপ (.json) রপ্তানি", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
