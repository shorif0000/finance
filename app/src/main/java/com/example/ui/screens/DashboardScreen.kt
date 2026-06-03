package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Transaction
import com.example.ui.theme.GreenIncome
import com.example.ui.theme.RedExpense
import com.example.ui.theme.BlueDebt
import com.example.ui.theme.GoldSavings
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onNavigateToIncome: () -> Unit,
    onNavigateToExpense: () -> Unit,
    onNavigateToShopping: () -> Unit,
    onNavigateToDebts: () -> Unit,
    onNavigateToSavings: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToSearch: () -> Unit
) {
    val transactions by viewModel.transactions.collectAsState()
    val debts by viewModel.debts.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()

    // 1. Calculations
    val calendar = Calendar.getInstance()
    val todayStart = calendar.apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val monthStart = calendar.apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }.timeInMillis

    // Metrics
    var todayIncome = 0.0
    var todayExpense = 0.0
    var monthlyIncome = 0.0
    var monthlyExpense = 0.0
    var totalIncome = 0.0
    var totalExpense = 0.0

    transactions.forEach { tx ->
        val amt = tx.amount
        if (tx.isIncome) {
            totalIncome += amt
            if (tx.date >= todayStart) todayIncome += amt
            if (tx.date >= monthStart) monthlyIncome += amt
        } else {
            totalExpense += amt
            if (tx.date >= todayStart) todayExpense += amt
            if (tx.date >= monthStart) monthlyExpense += amt
        }
    }

    val totalBalance = totalIncome - totalExpense
    val totalReceivables = debts.filter { it.isOwedToMe && !it.isCompleted }.sumOf { it.remainingAmount }
    val totalPayables = debts.filter { !it.isOwedToMe && !it.isCompleted }.sumOf { it.remainingAmount }
    val totalSavings = savingsGoals.sumOf { it.currentAmount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "দ",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "দৈনিক এক্সপ্রেস",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "সার্চ", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "সেটিংস", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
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
            // Main balance banner card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "মোট ব্যালেন্স",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "৳ ${totalBalance.toInt()}",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("আজকের আয়", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                                Text("৳ ${todayIncome.toInt()}", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                            }
                            Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.White.copy(alpha = 0.3f)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("আজকের খরচ", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                                Text("৳ ${todayExpense.toInt()}", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            // Quick navigation panel grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricButtonCard(
                        title = "আয় ক্যাবিনেট",
                        value = "৳ ${monthlyIncome.toInt()}",
                        subText = "এই মাসের মোট আয়",
                        color = GreenIncome,
                        iconLabel = "▲",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToIncome
                    )
                    MetricButtonCard(
                        title = "খরচ ক্যাবিনেট",
                        value = "৳ ${monthlyExpense.toInt()}",
                        subText = "এই মাসের মোট খরচ",
                        color = RedExpense,
                        iconLabel = "▼",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToExpense
                    )
                }
            }

            // Secondary metrics panel
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryMetricMiniCard(
                        title = "পাওনা আদায়যোগ্য",
                        value = "৳ ${totalReceivables.toInt()}",
                        color = BlueDebt,
                        iconLabel = "৳",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToDebts
                    )
                    SecondaryMetricMiniCard(
                        title = "দেনা পরিশোধযোগ্য",
                        value = "৳ ${totalPayables.toInt()}",
                        color = RedExpense,
                        iconLabel = "৳",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToDebts
                    )
                    SecondaryMetricMiniCard(
                        title = "সঞ্চয় লক্ষ্য",
                        value = "৳ ${totalSavings.toInt()}",
                        color = GoldSavings,
                        iconLabel = "★",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToSavings
                    )
                }
            }

            // Floating analytical reports card trigger
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onNavigateToReports() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📊", fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("আউটলাইন ও রিপোর্টস", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("প্রতিনিয়ত আয়-ব্যয় এবং সঞ্চয়ের সুন্দর ইন্টারেক্টিভ চার্টস দেখুন", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    Text("ভিউ ➔", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            // Quick Shopping Lists
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onNavigateToShopping() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(GoldSavings.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🛒", fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("বাজার তালিকা", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("ঘর সংসার বা যেকোনো কেনাকাটার বাজার পরিকল্পনা পরিচালনা করুন", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    Text("পরিচালনা ➔", color = GoldSavings, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            // Recent Transactions (সাম্প্রতিক লেনদেন)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "সাম্প্রতিক লেনদেন",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "সব দেখুন ➔",
                        modifier = Modifier.clickable { onNavigateToIncome() },
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (transactions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🍂", fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "এখনো কোনো লেনদেন হিসাব যোগ করা হয়নি।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(transactions.take(5)) { tx ->
                    TransactionRow(tx = tx)
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

// Custom reusable helper cards
@Composable
fun MetricButtonCard(
    title: String,
    value: String,
    subText: String,
    color: Color,
    iconLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(color.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(iconLabel, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(subText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun SecondaryMetricMiniCard(
    title: String,
    value: String,
    color: Color,
    iconLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TransactionRow(tx: Transaction) {
    val dateStr = DateUtils.getRelativeTimeSpanString(tx.date, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString()
    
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
                .size(40.dp)
                .background(
                    if (tx.isIncome) GreenIncome.copy(alpha = 0.1f) else RedExpense.copy(alpha = 0.1f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (tx.isIncome) "▲" else "▼",
                color = if (tx.isIncome) GreenIncome else RedExpense,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.sourceOrNote.ifEmpty { tx.category },
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${tx.category} • $dateStr",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        Text(
            text = "${if (tx.isIncome) "+" else "-"}৳${tx.amount.toInt()}",
            fontWeight = FontWeight.Bold,
            color = if (tx.isIncome) GreenIncome else RedExpense,
            fontSize = 15.sp
        )
    }
}
