package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GreenIncome
import com.example.ui.theme.RedExpense
import com.example.ui.theme.BlueDebt
import com.example.ui.theme.GoldSavings
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToIncome: () -> Unit,
    onNavigateToExpense: () -> Unit,
    onNavigateToShopping: () -> Unit,
    onNavigateToDebts: () -> Unit,
    onNavigateToSavings: () -> Unit
) {
    val query by viewModel.searchQuery.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val shoppingLists by viewModel.shoppingLists.collectAsState()
    val debts by viewModel.debts.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()

    // Filter listings on the fly when query is present
    val cleanQuery = query.trim()
    val hasQuery = cleanQuery.isNotEmpty()

    val foundTransactions = if (hasQuery) {
        transactions.filter {
            it.category.contains(cleanQuery, ignoreCase = true) || 
            it.sourceOrNote.contains(cleanQuery, ignoreCase = true) ||
            it.note.contains(cleanQuery, ignoreCase = true) ||
            it.amount.toString().contains(cleanQuery)
        }
    } else emptyList()

    val foundShoppingLists = if (hasQuery) {
        shoppingLists.filter {
            it.title.contains(cleanQuery, ignoreCase = true)
        }
    } else emptyList()

    val foundDebts = if (hasQuery) {
        debts.filter {
            it.personName.contains(cleanQuery, ignoreCase = true) ||
            it.note.contains(cleanQuery, ignoreCase = true) ||
            it.phoneNumber.contains(cleanQuery)
        }
    } else emptyList()

    val foundSavings = if (hasQuery) {
        savingsGoals.filter {
            it.name.contains(cleanQuery, ignoreCase = true) ||
            it.note.contains(cleanQuery, ignoreCase = true)
        }
    } else emptyList()

    val totalMatches = foundTransactions.size + foundShoppingLists.size + foundDebts.size + foundSavings.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("গ্লোবাল সার্চ ক্যাবিনেট", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Interactive search input bar
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.updateSearchQuery(it) },
                label = { Text("যেকোনো লেনদেন, বাজার তালিকা, দেনা-পাওনা খুঁজুন...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "সার্চ") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "মুছুন")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp)
            )

            if (!hasQuery) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "খুঁজতে টাইপ করুন। দৈনিক এক্সপ্রেস আপনার সম্পূর্ণ মোবাইল হিসাব ডায়েরি থেকে নিমিষেই অনুসন্ধান ফলাফল এনে দিবে।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else if (totalMatches <= 0) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🍂", fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "দুঃখিত, \"$query\" কী-ওয়ার্ডে কোনো হিসাব পাওয়া যায়নি!",
                            fontWeight = FontWeight.Bold,
                            color = RedExpense,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Text(
                    text = "মোট $totalMatches টি ফলাফল পাওয়া গিয়েছে",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Transactions Matching
                    if (foundTransactions.isNotEmpty()) {
                        item {
                            Text("আয়-ব্যয় লেনদেন খতিয়ান (${foundTransactions.size})", fontWeight = FontWeight.Bold, color = GreenIncome)
                        }
                        items(foundTransactions) { tx ->
                            SearchItemRow(
                                title = tx.sourceOrNote.ifEmpty { tx.category },
                                subtitle = "ক্যাটাগরি: ${tx.category}",
                                value = "৳ ${tx.amount.toInt()}",
                                valueColor = if (tx.isIncome) GreenIncome else RedExpense,
                                iconText = if (tx.isIncome) "আয়" else "ব্যয়",
                                iconBg = if (tx.isIncome) GreenIncome.copy(alpha = 0.15f) else RedExpense.copy(alpha = 0.15f),
                                onClick = {
                                    if (tx.isIncome) onNavigateToIncome() else onNavigateToExpense()
                                }
                            )
                        }
                    }

                    // 2. Shopping Lists
                    if (foundShoppingLists.isNotEmpty()) {
                        item {
                            Text("বাজার তালিকা রেকর্ড (${foundShoppingLists.size})", fontWeight = FontWeight.Bold, color = GoldSavings)
                        }
                        items(foundShoppingLists) { list ->
                            SearchItemRow(
                                title = list.title,
                                subtitle = "বাজার তালিকা",
                                value = "ভিউ করুন",
                                valueColor = GoldSavings,
                                iconText = "বাজার",
                                iconBg = GoldSavings.copy(alpha = 0.15f),
                                onClick = onNavigateToShopping
                            )
                        }
                    }

                    // 3. Debts
                    if (foundDebts.isNotEmpty()) {
                        item {
                            Text("দেনা ও পাওনা খতিয়ান (${foundDebts.size})", fontWeight = FontWeight.Bold, color = BlueDebt)
                        }
                        items(foundDebts) { d ->
                            SearchItemRow(
                                title = d.personName,
                                subtitle = "বকেয়া: ৳${d.remainingAmount.toInt()} (${if (d.isOwedToMe) "আমার পাওনা" else "আমার দেনা"})",
                                value = "৳ ${d.amount.toInt()}",
                                valueColor = BlueDebt,
                                iconText = "দেনা",
                                iconBg = BlueDebt.copy(alpha = 0.15f),
                                onClick = onNavigateToDebts
                            )
                        }
                    }

                    // 4. Savings
                    if (foundSavings.isNotEmpty()) {
                        item {
                            Text("সঞ্চয় লক্ষ্যসমূহ (${foundSavings.size})", fontWeight = FontWeight.Bold, color = GoldSavings)
                        }
                        items(foundSavings) { s ->
                            val progress = if (s.targetAmount > 0) ((s.currentAmount / s.targetAmount) * 100).toInt() else 0
                            SearchItemRow(
                                title = s.name,
                                subtitle = "মেয়াদ লক্ষ্য: ৳${s.targetAmount.toInt()} ($progress% সম্পন্ন)",
                                value = "৳ ${s.currentAmount.toInt()}",
                                valueColor = GoldSavings,
                                iconText = "সঞ্চয়",
                                iconBg = GoldSavings.copy(alpha = 0.15f),
                                onClick = onNavigateToSavings
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchItemRow(
    title: String,
    subtitle: String,
    value: String,
    valueColor: Color,
    iconText: String,
    iconBg: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(iconBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(iconText, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 11.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Text(value, fontWeight = FontWeight.Bold, color = valueColor, fontSize = 14.sp)
        }
    }
}
