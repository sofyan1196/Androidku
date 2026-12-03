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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.core.formatDateId
import com.example.core.safeEnumValue
import com.example.data.model.EventCategory
import com.example.data.model.Family
import com.example.data.model.PlannerEvent
import com.example.data.model.PlannerTask
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.PlannerFinanceViewModel

@Composable
fun PlannerScreen(
    family: Family,
    eventsState: UiState<List<PlannerEvent>>,
    tasksState: UiState<List<PlannerTask>>,
    viewModel: PlannerFinanceViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "My Planner",
                subtitle = "Jadwal & daftar tugas keluarga"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) showAddEventDialog = true else showAddTaskDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("planner_add_fab")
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
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Acara Keluarga") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Daftar Tugas") }
                )
            }

            if (selectedTab == 0) {
                when (eventsState) {
                    is UiState.Loading -> LoadingStateBox()
                    is UiState.Error -> BoxPadding { ErrorStateCard(eventsState.message) }
                    is UiState.Success -> {
                        val events = eventsState.data
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (events.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "Belum ada acara terjadwal",
                                        description = "Tambahkan jadwal keluarga, kontrol dokter Alshamira, atau momen spesial."
                                    )
                                }
                            } else {
                                items(events, key = { it.id }) { event ->
                                    val category = safeEnumValue(event.category, EventCategory.KELUARGA)
                                    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(label = category.labelId)
                                            IconButton(onClick = { viewModel.deleteEvent(event.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus acara")
                                            }
                                        }
                                        Text(event.title, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "${formatDateId(event.eventDateMillis)} • ${event.location ?: "Rumah"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!event.description.isNullOrBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(event.description, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                when (tasksState) {
                    is UiState.Loading -> LoadingStateBox()
                    is UiState.Error -> BoxPadding { ErrorStateCard(tasksState.message) }
                    is UiState.Success -> {
                        val tasks = tasksState.data
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (tasks.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "Daftar tugas masih kosong",
                                        description = "Catat pekerjaan rumah atau kebutuhan yang perlu diselesaikan bersama."
                                    )
                                }
                            } else {
                                items(tasks, key = { it.id }) { task ->
                                    val done = task.status == TaskStatus.SELESAI.name
                                    val priority = safeEnumValue(task.priority, TaskPriority.SEDANG)
                                    SoftBlushCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { viewModel.toggleTask(task) }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                contentDescription = if (done) "Selesai" else "Belum selesai",
                                                tint = if (done) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                                )
                                                Text(
                                                    text = "Prioritas ${priority.labelId} • ${task.assigneeName ?: "Keluarga"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus tugas")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEventDialog) {
        var title by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var daysOffsetText by remember { mutableStateOf("1") }
        var category by remember { mutableStateOf(EventCategory.KELUARGA) }

        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            title = { Text("Tambah Acara Keluarga") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Acara") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = daysOffsetText,
                        onValueChange = { daysOffsetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Berapa hari dari hari ini?") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventCategory.entries.take(2).forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.labelId) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventCategory.entries.drop(2).forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.labelId) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Lokasi (opsional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Catatan") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val days = daysOffsetText.toLongOrNull() ?: 0L
                        val targetMillis = System.currentTimeMillis() + days * 86_400_000L
                        viewModel.addEvent(
                            familyId = family.id,
                            memberUids = family.memberUids,
                            title = title,
                            eventDateMillis = targetMillis,
                            category = category,
                            location = location,
                            description = description
                        )
                        showAddEventDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddEventDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showAddTaskDialog) {
        var title by remember { mutableStateOf("") }
        var assignee by remember { mutableStateOf("Sofyan & Himmatul") }
        var notes by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf(TaskPriority.SEDANG) }

        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Tambah Tugas Keluarga") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Nama Tugas") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.labelId) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = assignee,
                        onValueChange = { assignee = it },
                        label = { Text("Penanggung Jawab") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addTask(
                            familyId = family.id,
                            memberUids = family.memberUids,
                            title = title,
                            priority = priority,
                            assigneeName = assignee,
                            notes = notes
                        )
                        showAddTaskDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun BoxPadding(content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        content()
    }
}
