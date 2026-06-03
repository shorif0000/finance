package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.ui.theme.GreenIncome
import com.example.ui.theme.GoldSavings
import com.example.ui.theme.RedExpense
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val shoppingLists by viewModel.shoppingLists.collectAsState()
    val listItems by viewModel.currentListItems.collectAsState()

    // Screen states
    var selectedList by remember { mutableStateOf<ShoppingList?>(null) }
    var searchListQuery by remember { mutableStateOf("") }

    // Dialog flags
    var showCreateListDialog by remember { mutableStateOf(false) }
    var newListTitle by remember { mutableStateOf("") }

    var showAddItemDialog by remember { mutableStateOf(false) }
    var itemName by remember { mutableStateOf("") }
    var itemQty by remember { mutableStateOf("") }
    var itemEstPrice by remember { mutableStateOf("") }
    var itemNote by remember { mutableStateOf("") }

    var showDuplicateListDialog by remember { mutableStateOf(false) }
    var duplicateTitleName by remember { mutableStateOf("") }

    // Load items when a list is picked
    LaunchedEffect(selectedList) {
        selectedList?.let {
            viewModel.loadShoppingItems(it.id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = selectedList?.title ?: "বাজার তালিকা ব্যাবস্থাপনা", 
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedList != null) {
                            selectedList = null
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (selectedList != null) {
                        IconButton(onClick = {
                            selectedList?.let { list ->
                                duplicateTitleName = "${list.title} - কপি"
                                showDuplicateListDialog = true
                            }
                        }) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "ডুপ্লিকেট করুন", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            selectedList?.let { 
                                viewModel.removeShoppingList(it)
                                selectedList = null
                            }
                        }) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "তালিকা মুছে ফেলুন", tint = RedExpense)
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedList != null) {
                FloatingActionButton(
                    onClick = { showAddItemDialog = true },
                    containerColor = GoldSavings,
                    contentColor = Color.White
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "আইটেম যোগ")
                }
            } else {
                FloatingActionButton(
                    onClick = { showCreateListDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "নতুন বাজার তালিকা")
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
            if (selectedList == null) {
                // Display Lists overview
                OutlinedTextField(
                    value = searchListQuery,
                    onValueChange = { searchListQuery = it },
                    label = { Text("বাজার তালিকা খুঁজুন...") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "খুঁজুন") }
                )

                val filteredLists = shoppingLists.filter {
                    it.title.contains(searchListQuery, ignoreCase = true)
                }

                if (filteredLists.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🛒", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "কোনো বাজার তালিকা পাওয়া যায়নি। নতুন একটি তালিকা তৈরি করতে নীচের বোতামটি চাপুন।",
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
                        items(filteredLists) { list ->
                            ShoppingListCard(list = list, onClick = { selectedList = list })
                        }
                    }
                }
            } else {
                // Display Active Items List
                val totalEst = listItems.sumOf { it.estimatedPrice }
                val totalAct = listItems.sumOf { if (it.isPurchased) it.finalPrice else 0.0 }

                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("আনুমানিক বাজেট", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            Text("৳ ${totalEst.toInt()}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Box(modifier = Modifier.width(1.dp).height(36.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)))
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ক্রয়কৃত চূড়ান্ত মূল্য", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            Text("৳ ${totalAct.toInt()}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = GreenIncome)
                        }
                    }
                }

                if (listItems.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📝", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "তালিকায় এখনো কোনো পণ্য যুক্ত করা হয়নি।"+
                                "\nসহজেই পণ্য রেকর্ড করতে নীচের বোতামটি চাপুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(listItems) { item ->
                            ShoppingItemRow(
                                item = item,
                                onCheckToggle = { bought ->
                                    viewModel.updateShoppingItemBoughtState(item, bought)
                                },
                                onPriceChange = { finalPrice ->
                                    viewModel.updateShoppingItemFinalPrice(item, finalPrice)
                                },
                                onDelete = {
                                    viewModel.removeShoppingItem(item)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // CREATE NEW SHOPPING LIST DIALOG
    if (showCreateListDialog) {
        AlertDialog(
            onDismissRequest = { showCreateListDialog = false },
            title = { Text("নতুন বাজার তালিকা") },
            text = {
                OutlinedTextField(
                    value = newListTitle,
                    onValueChange = { newListTitle = it },
                    label = { Text("তালিকার নাম (যেমন: সাপ্তাহিক বাজার, ঈদ বা উৎসব)") },
                    modifier = Modifier.fillMaxWidth().testTag("shopping_list_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newListTitle.trim().isNotEmpty()) {
                            viewModel.createShoppingList(newListTitle.trim())
                            newListTitle = ""
                            showCreateListDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_shopping_list_button")
                ) {
                    Text("তৈরি করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateListDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // DUPLICATE LIST DIALOG
    if (showDuplicateListDialog) {
        AlertDialog(
            onDismissRequest = { showDuplicateListDialog = false },
            title = { Text("বাজার তালিকা ডুপ্লিকেট/কপি করুন") },
            text = {
                OutlinedTextField(
                    value = duplicateTitleName,
                    onValueChange = { duplicateTitleName = it },
                    label = { Text("কপির নাম") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (duplicateTitleName.trim().isNotEmpty() && selectedList != null) {
                            viewModel.duplicateShoppingList(selectedList!!, listItems, duplicateTitleName.trim())
                            showDuplicateListDialog = false
                            selectedList = null // reset view
                        }
                    }
                ) {
                    Text("ডুপ্লিকেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateListDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // ADD NEW PRODUCT ITEM DIALOG
    if (showAddItemDialog) {
        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = { Text("আইটেম যোগ করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("পণ্যের নাম *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = itemQty,
                        onValueChange = { itemQty = it },
                        label = { Text("পরিমাণ (যেমন: ২ কেজি, ১ হালি, ১ প্যাকেট)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = itemEstPrice,
                        onValueChange = { itemEstPrice = it },
                        label = { Text("আনুমানিক মূল্য (Taka) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = itemNote,
                        onValueChange = { itemNote = it },
                        label = { Text("পণ্য নোট (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val estPVal = itemEstPrice.toDoubleOrNull() ?: 0.0
                        if (itemName.trim().isNotEmpty() && estPVal >= 0) {
                            selectedList?.let {
                                viewModel.addShoppingItem(
                                    listId = it.id,
                                    name = itemName.trim(),
                                    quantity = itemQty.trim(),
                                    estPrice = estPVal,
                                    note = itemNote.trim()
                                )
                            }
                            // Clear form
                            itemName = ""
                            itemQty = ""
                            itemEstPrice = ""
                            itemNote = ""
                            showAddItemDialog = false
                        }
                    }
                ) {
                    Text("যুক্ত করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddItemDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
fun ShoppingListCard(list: ShoppingList, onClick: () -> Unit) {
    val formatter = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
    val dateStr = formatter.format(Date(list.createdAt))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(GoldSavings.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("📋", fontSize = 18.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(list.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("তৈরি: $dateStr", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }

            Text("হিসাব দেখুন ➔", color = GoldSavings, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
fun ShoppingItemRow(
    item: ShoppingItem,
    onCheckToggle: (Boolean) -> Unit,
    onPriceChange: (Double) -> Unit,
    onDelete: () -> Unit
) {
    var expandedPriceForm by remember { mutableStateOf(false) }
    var editPrice by remember { mutableStateOf(item.finalPrice.toInt().toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox markup
            Checkbox(
                checked = item.isPurchased,
                onCheckedChange = { onCheckToggle(it) }
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textDecoration = if (item.isPurchased) TextDecoration.LineThrough else null,
                    color = if (item.isPurchased) Color.Gray else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.quantity.isNotEmpty()) {
                        Text(text = "পরিমাণ: ${item.quantity}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    Text(text = "বাজেট: ৳${item.estimatedPrice.toInt()}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
                if (item.note.isNotEmpty()) {
                    Text(text = item.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "৳ ${item.finalPrice.toInt()}",
                    fontWeight = FontWeight.Bold,
                    color = if (item.isPurchased) GreenIncome else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { expandedPriceForm = !expandedPriceForm }
                )
                Text("চূড়ান্ত ✎", fontSize = 9.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
            }

            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "মুছে ফেলুন", tint = Color.Gray)
            }
        }

        // Expanded editor for actual final price modification after purchase
        if (expandedPriceForm) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = editPrice,
                    onValueChange = { editPrice = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("চূড়ান্ত ক্রয় মূল্য") },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val pr = editPrice.toDoubleOrNull() ?: item.estimatedPrice
                        if (pr >= 0) {
                            onPriceChange(pr)
                            expandedPriceForm = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenIncome)
                ) {
                    Text("ওকে", color = Color.White)
                }
            }
        }
    }
}
