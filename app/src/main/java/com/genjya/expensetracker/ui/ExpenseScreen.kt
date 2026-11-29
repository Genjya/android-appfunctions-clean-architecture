package com.genjya.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.genjya.expensetracker.domain.Category
import com.genjya.expensetracker.domain.Expense
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseScreen(viewModel: ExpenseViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Expense?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Expense?>(null) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel) {
        while (isActive) {
            viewModel.refreshMonth()
            delay(60_000)
        }
    }
    DisposableEffect(owner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshMonth()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    MaterialTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Expenses", fontWeight = FontWeight.Bold) }) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        editing = null
                        showEditor = true
                    }
                ) {
                    Text("Add expense")
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(24.dp)) {
                        Text("THIS MONTH", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(formatAmount(state.monthlyTotalMinor), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("All categories", style = MaterialTheme.typography.bodySmall)
                    }
                }
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = state.selectedCategory == null, onClick = { viewModel.selectCategory(null) }, label = { Text("All") }) }
                    items(Category.entries) { category ->
                        FilterChip(selected = state.selectedCategory == category, onClick = { viewModel.selectCategory(category) }, label = { Text(category.name) })
                    }
                }
                if (state.expenses.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(if (state.selectedCategory == null) "No expenses yet. Add your first expense." else "No expenses in this category.", style = MaterialTheme.typography.bodyLarge)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.expenses, key = { it.id }) { expense ->
                            ElevatedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(expense.description, style = MaterialTheme.typography.titleMedium)
                                            val date = Instant.ofEpochMilli(expense.createdAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                                            Text("${expense.category.name} · $date", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(formatAmount(BigInteger.valueOf(expense.amountMinor)), fontWeight = FontWeight.SemiBold)
                                    }
                                    Row(Modifier.align(Alignment.End)) {
                                        TextButton(onClick = { editing = expense; showEditor = true }) { Text("Edit") }
                                        TextButton(onClick = { deleting = expense }) { Text("Delete") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showEditor) {
            ExpenseEditor(editing, saving, onDismiss = { showEditor = false }, onSave = { amount, description, category ->
                viewModel.save(amount, description, category, editing) { showEditor = false }
            })
        }
        deleting?.let { expense ->
            AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete expense?") }, text = { Text("Delete ${expense.description}?") },
                confirmButton = { TextButton(onClick = { viewModel.delete(expense); deleting = null }) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
        }
        error?.let { message ->
            AlertDialog(onDismissRequest = viewModel::clearError, title = { Text("Something went wrong") }, text = { Text(message) }, confirmButton = { TextButton(onClick = viewModel::clearError) { Text("OK") } })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseEditor(original: Expense?, saving: Boolean, onDismiss: () -> Unit, onSave: (String, String, Category) -> ExpenseValidation) {
    var amount by rememberSaveable(original?.id) { mutableStateOf(original?.let { BigDecimal.valueOf(it.amountMinor, 2).toPlainString() } ?: "") }
    var description by rememberSaveable(original?.id) { mutableStateOf(original?.description ?: "") }
    var category by rememberSaveable(original?.id) { mutableStateOf(original?.category ?: Category.Food) }
    var validation by remember { mutableStateOf(ExpenseValidation()) }
    var expanded by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = { if (!saving) onDismiss() }) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (original == null) "Add expense" else "Edit expense", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (UAH)") }, singleLine = true, isError = validation.amountError != null, supportingText = { validation.amountError?.let { Text(it) } }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, singleLine = true, isError = validation.descriptionError != null, supportingText = { validation.descriptionError?.let { Text(it) } }, modifier = Modifier.fillMaxWidth())
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(value = category.name, onValueChange = {}, readOnly = true, label = { Text("Category") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    Category.entries.forEach { option -> DropdownMenuItem(text = { Text(option.name) }, onClick = { category = option; expanded = false }) }
                }
            }
            Button(onClick = { validation = onSave(amount, description, category) }, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text(if (saving) "Saving…" else "Save expense") }
        }
    }
}

private fun formatAmount(amount: BigInteger): String = "${BigDecimal(amount, 2).toPlainString()} UAH"
