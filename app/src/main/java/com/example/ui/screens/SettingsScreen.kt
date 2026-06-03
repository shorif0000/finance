package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GreenIncome
import com.example.ui.theme.RedExpense
import com.example.ui.theme.GoldSavings
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    // Observe streams from Settings Datastore
    val themeMode by viewModel.themeMode.collectAsState()
    val autoBackup by viewModel.autoBackup.collectAsState()
    val notifyExpense by viewModel.notifyExpense.collectAsState()
    val notifySavings by viewModel.notifySavings.collectAsState()
    val notifyDebt by viewModel.notifyDebt.collectAsState()
    val lastSyncTime by viewModel.lastSyncTime.collectAsState()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsState()

    // SAF Import file launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.triggerJsonRestore(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("সেটিংস ও কুঠুরি", fontWeight = FontWeight.Bold) },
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
            // Theme selection block
            item {
                Text("থিম কন্ট্রোল (Visual Theme)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ডেকোরেশন বাছাই করুন:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeChipButton(
                                text = "সিস্টেম থিম",
                                active = themeMode == "SYSTEM",
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.changeThemeMode("SYSTEM") }
                            )
                            ThemeChipButton(
                                text = "লাইট মোড",
                                active = themeMode == "LIGHT",
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.changeThemeMode("LIGHT") }
                            )
                            ThemeChipButton(
                                text = "ডার্ক মোড",
                                active = themeMode == "DARK",
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.changeThemeMode("DARK") }
                            )
                        }
                    }
                }
            }

            // Notification Reminders Active block
            item {
                Text("রিমাইন্ডার ও অ্যাসিস্ট্যান্ট নোটিফিকেশন", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Daily Expense Reminder Switch
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("খরচ যোগ করার রিমাইন্ডার (8 PM)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("প্রতিদিন রাত ৮ টায় আজকের হওয়া আয়-ব্যয় লেখার জন্য এলার্ট পান", fontSize = 11.sp, color = Color.Gray)
                            }
                            Switch(
                                checked = notifyExpense,
                                onCheckedChange = { viewModel.toggleNotifyExpense(it) }
                            )
                        }

                        Divider(modifier = Modifier.padding(vertical = 4.dp))

                        // Weekly savings goal reminder
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("সঞ্চয় রিমাইন্ডার (সাপ্তাহিক)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("আপনার তৈরি করা সঞ্চয় লক্ষ্য অর্জনে কিস্তি জমার নোটিফিকেশন", fontSize = 11.sp, color = Color.Gray)
                            }
                            Switch(
                                checked = notifySavings,
                                onCheckedChange = { viewModel.toggleNotifySavings(it) }
                            )
                        }

                        Divider(modifier = Modifier.padding(vertical = 4.dp))

                        // Debt Receivables pending reminder
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("দেনা-পাওনা আদায়ের তাগিদ", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("অমীমাংসিত ঋণ বা বকেয়া দেনা পরিশোধের জন্য ৩ দিন অন্তর রিমাইন্ডার", fontSize = 11.sp, color = Color.Gray)
                            }
                            Switch(
                                checked = notifyDebt,
                                onCheckedChange = { viewModel.toggleNotifyDebt(it) }
                            )
                        }
                    }
                }
            }

            // Cloud Sync status & Manual control
            item {
                Text("ক্লাউড ব্যাকআপ ও পুনরুদ্ধার (Google Firestore)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("ক্লাউড স্ট্যাটাস", fontSize = 11.sp, color = Color.Gray)
                                Text(
                                    if (viewModel.isCloudAvailable()) "সংযুক্ত (সুরক্ষিত ক্লাউড)" else "অফলাইন মোড (লোকাল ব্যাকআপ)", 
                                    fontWeight = FontWeight.Bold, 
                                    color = if (viewModel.isCloudAvailable()) GreenIncome else RedExpense,
                                    fontSize = 15.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f))
                                    .padding(vertical = 4.dp, horizontal = 10.dp)
                            ) {
                                Text(
                                    text = "ডিভাইস ID: ${viewModel.getDeviceCloudId().take(8)}", 
                                    fontSize = 10.sp, 
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (lastSyncTime > 0) {
                            val sdf = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault())
                            Text("সর্বশেষ মিলন সময়: ${sdf.format(Date(lastSyncTime))}", fontSize = 11.sp, color = Color.Gray)
                        }

                        if (isCloudSyncing) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.triggerManualCloudSync() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = GreenIncome),
                                enabled = viewModel.isCloudAvailable() && !isCloudSyncing
                            ) {
                                Text("ম্যানুয়াল সিন্ক", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            
                            Button(
                                onClick = { viewModel.triggerCloudRestore() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                enabled = viewModel.isCloudAvailable() && !isCloudSyncing
                            ) {
                                Text("ক্লাউড রিস্টোর", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Local Backups and File Picker import
            item {
                Text("লোকাল স্টোরেজ ব্যাকআপ ও পুনরুদ্ধার", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("লোকাল মেমরি ফাইল রিকভারি:", fontSize = 12.sp, color = Color.Gray)
                        
                        Button(
                            onClick = { filePickerLauncher.launch("application/json") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldSavings),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Share, contentDescription = "ফাইল আমদানি", tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ব্যাকআপ ফাইল (.json) থেকে পুনরুদ্ধার", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Technical system reset / Clear local cache only
            item {
                Text("সিস্টেম ডেঞ্জর জোন (Caution)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = RedExpense)
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RedExpense.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("শুধুমাত্র লোকাল ক্যাশ সাফ করুন", fontWeight = FontWeight.Bold, color = RedExpense)
                        Text("মোবাইল মেমরি থেকে সমস্ত লেনদেন মুছবে কিন্তু ক্লাউডের তথ্য সুরক্ষিত থাকবে যেন পুনরায় উদ্ধার করা যায়।", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        
                        Button(
                            onClick = { viewModel.clearLocalCacheOnly() },
                            colors = ButtonDefaults.buttonColors(containerColor = RedExpense),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("লোকাল মেমরি মুছুন (Clear Local DB)", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // About Application details in Bangla
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("দৈনিক এক্সপ্রেস", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("ভার্সন ১.০.০ • বাংলাদেশ সংস্করণ", fontSize = 12.sp, color = Color.Gray)
                        Text("ডিজাইন এবং তৈরি: গুগল এআই স্টুডিও কারিগর", fontSize = 11.sp, color = Color.Gray)
                        Text("সব অধিকার ২০২৬ সংরক্ষিত। দৈনিক এক্সপ্রেস একটি অফলাইন-ফার্স্ট সম্পূর্ণ সুরক্ষিত বাংলাদেশি ব্যক্তিগত অ্যাপ।", fontSize = 10.sp, color = Color.Gray, textAlign = TextAlign.Center)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun ThemeChipButton(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}
