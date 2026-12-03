package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.core.currentMonthKey
import com.example.core.formatDateId
import com.example.core.formatRupiah
import com.example.core.monthLabelId
import com.example.data.model.DataVisibility
import com.example.data.model.Family
import com.example.data.model.FinanceBudget
import com.example.data.model.FinanceTransaction
import com.example.data.model.TransactionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SoftSageContainer
import com.example.ui.viewmodel.PlannerFinanceViewModel

@Composable
fun FinanceScreen(
    family: Family,
    currentUserId: String,
    transactionsState: UiState<List<FinanceTransaction>>,
    budgetsState: UiState<List<FinanceBudget>>,
    viewModel: PlannerFinanceViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddBudgetDialog by remember { mutableStateOf(false) }

    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val budgets = (budgetsState as? UiState.Success)?.data.orEmpty()
    val totalIncome = transactions.filter { it.txType == TransactionType.PEMASUKAN.name }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.txType == TransactionType.PENGELUARAN.name }.sumOf { it.amount }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "My Finance",
                subtitle = "Keuangan keluarga & privasi pribadi"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) showAddTxDialog = true else showAddBudgetDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("finance_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Balance Summary
            SoftBlushCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Text(
                    text = "Saldo Tercatat (${monthLabelId(currentMonthKey())})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatRupiah(totalIncome - totalExpense),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Pemasukan", style = MaterialTheme.typography.labelSmall)
                        Text(
                            formatRupiah(totalIncome),
                            style = MaterialTheme.typography.titleSmall,
                            color = SageSuccess
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Pengeluaran", style = MaterialTheme.typography.labelSmall)
                        Text(
                            formatRupiah(totalExpense),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Transaksi") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Anggaran") }
                )
            }

            if (selectedTab == 0) {
                when (transactionsState) {
                    is UiState.Loading -> LoadingStateBox()
                    is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(transactionsState.message) }
                    is UiState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (transactions.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "Belum ada catatan transaksi",
                                        description = "Catat pemasukan atau pengeluaran keluarga, atau tandai Pribadi untuk transaksi rahasia Anda."
                                    )
                                }
                            } else {
                                items(transactions, key = { it.id }) { tx ->
                                    val isIncome = tx.txType == TransactionType.PEMASUKAN.name
                                    val isPrivate = tx.visibility == DataVisibility.PRIVATE.name
                                    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatusPill(
                                                    label = tx.category,
                                                    containerColor = if (isIncome) SoftSageContainer else MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = if (isIncome) SageSuccess else MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                if (isPrivate) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Lock,
                                                        contentDescription = "Transaksi Pribadi",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            if (tx.createdBy == currentUserId) {
                                                IconButton(onClick = { viewModel.deleteTransaction(tx.id) }) {
                                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus transaksi")
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tx.title, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "${formatDateId(tx.dateMillis)} • ${if (isPrivate) "Pribadi" else "Keluarga"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = (if (isIncome) "+ " else "- ") + formatRupiah(tx.amount),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isIncome) SageSuccess else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                when (budgetsState) {
                    is UiState.Loading -> LoadingStateBox()
                    is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(budgetsState.message) }
                    is UiState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (budgets.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "Belum ada target anggaran",
                                        description = "Tetapkan batas anggaran bulanan untuk kebutuhan rumah tangga, Alshamira, dan tabungan."
                                    )
                                }
                            } else {
                                items(budgets, key = { it.id }) { budget ->
                                    val spent = transactions
                                        .filter {
                                            it.txType == TransactionType.PENGELUARAN.name &&
                                                it.category.equals(budget.category, ignoreCase = true)
                                        }
                                        .sumOf { it.amount }
                                    val progress = (spent / budget.limitAmount).toFloat().coerceIn(0f, 1f)
                                    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(budget.category, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${formatRupiah(spent)} / ${formatRupiah(budget.limitAmount)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp),
                                            color = if (spent > budget.limitAmount) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTxDialog) {
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Kebutuhan Rumah") }
        var notes by remember { mutableStateOf("") }
        var txType by remember { mutableStateOf(TransactionType.PENGELUARAN) }
        var visibility by remember { mutableStateOf(DataVisibility.FAMILY) }

        AlertDialog(
            onDismissRequest = { showAddTxDialog = false },
            title = { Text("Catat Transaksi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransactionType.entries.forEach { t ->
                            FilterChip(
                                selected = txType == t,
                                onClick = { txType = t },
                                label = { Text(t.labelId) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Keterangan") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Kategori") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DataVisibility.entries.forEach { vis ->
                            FilterChip(
                                selected = visibility == vis,
                                onClick = { visibility = vis },
                                label = { Text(if (vis == DataVisibility.PRIVATE) "Pribadi (Terkunci)" else "Keluarga") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan (opsional)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0 && title.isNotBlank()) {
                            viewModel.addTransaction(
                                familyId = family.id,
                                memberUids = family.memberUids,
                                title = title,
                                amount = amt,
                                txType = txType,
                                category = category,
                                visibility = visibility,
                                notes = notes
                            )
                            showAddTxDialog = false
                        }
                    },
                    enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTxDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showAddBudgetDialog) {
        var category by remember { mutableStateOf("Kebutuhan Alshamira") }
        var limitText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddBudgetDialog = false },
            title = { Text("Atur Anggaran Bulanan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Kategori") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Batas Anggaran (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val limit = limitText.toDoubleOrNull() ?: 0.0
                        if (category.isNotBlank() && limit > 0.0) {
                            viewModel.saveBudget(
                                familyId = family.id,
                                memberUids = family.memberUids,
                                category = category,
                                limitAmount = limit
                            )
                            showAddBudgetDialog = false
                        }
                    },
                    enabled = category.isNotBlank() && (limitText.toDoubleOrNull() ?: 0.0) > 0.0
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBudgetDialog = false }) { Text("Batal") }
            }
        )
    }
}
