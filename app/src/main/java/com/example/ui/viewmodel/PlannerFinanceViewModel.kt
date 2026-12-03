package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.currentMonthKey
import com.example.core.extractFirestoreRootError
import com.example.core.friendlyIndonesianError
import com.example.data.model.DataVisibility
import com.example.data.model.EventCategory
import com.example.data.model.FinanceBudget
import com.example.data.model.FinanceTransaction
import com.example.data.model.PlannerEvent
import com.example.data.model.PlannerTask
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TransactionType
import com.example.data.repository.PlannerFinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlannerFinanceViewModel(
    private val repository: PlannerFinanceRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val eventsState: StateFlow<UiState<List<PlannerEvent>>> =
        repository.observeEvents(currentUserId)
            .map<List<PlannerEvent>, UiState<List<PlannerEvent>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("PlannerFinanceVM", "observeEvents", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat acara keluarga")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val tasksState: StateFlow<UiState<List<PlannerTask>>> =
        repository.observeTasks(currentUserId)
            .map<List<PlannerTask>, UiState<List<PlannerTask>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("PlannerFinanceVM", "observeTasks", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat tugas keluarga")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<FinanceTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<FinanceTransaction>, UiState<List<FinanceTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("PlannerFinanceVM", "observeTransactions", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat transaksi keuangan")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val budgetsState: StateFlow<UiState<List<FinanceBudget>>> =
        repository.observeBudgets(currentUserId)
            .map<List<FinanceBudget>, UiState<List<FinanceBudget>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("PlannerFinanceVM", "observeBudgets", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat anggaran bulanan")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun clearMessage() {
        _message.value = null
    }

    fun addEvent(
        familyId: String,
        memberUids: List<String>,
        title: String,
        eventDateMillis: Long,
        category: EventCategory,
        location: String,
        description: String
    ) {
        viewModelScope.launch {
            val res = repository.addEvent(
                PlannerEvent(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = title,
                    eventDateMillis = eventDateMillis,
                    category = category.name,
                    location = location,
                    description = description,
                    reminderEnabled = true
                )
            )
            _message.value = res.fold(
                onSuccess = { "Acara berhasil ditambahkan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan acara.") }
            )
        }
    }

    fun deleteEvent(eventId: String) {
        viewModelScope.launch {
            val res = repository.deleteEvent(eventId)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal menghapus acara.")
            }
        }
    }

    fun addTask(
        familyId: String,
        memberUids: List<String>,
        title: String,
        priority: TaskPriority,
        assigneeName: String,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addTask(
                PlannerTask(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = title,
                    priority = priority.name,
                    status = TaskStatus.BELUM.name,
                    assigneeName = assigneeName,
                    notes = notes
                )
            )
            _message.value = res.fold(
                onSuccess = { "Tugas keluarga ditambahkan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan tugas.") }
            )
        }
    }

    fun toggleTask(task: PlannerTask) {
        viewModelScope.launch {
            val done = task.status == TaskStatus.SELESAI.name
            val res = repository.toggleTaskStatus(task.id, done)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal memperbarui status tugas.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repository.deleteTask(taskId)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal menghapus tugas.")
            }
        }
    }

    fun addTransaction(
        familyId: String,
        memberUids: List<String>,
        title: String,
        amount: Double,
        txType: TransactionType,
        category: String,
        visibility: DataVisibility,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addTransaction(
                FinanceTransaction(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = title,
                    amount = amount,
                    txType = txType.name,
                    category = category,
                    visibility = visibility.name,
                    dateMillis = System.currentTimeMillis(),
                    notes = notes
                )
            )
            _message.value = res.fold(
                onSuccess = { "Transaksi berhasil dicatat." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan transaksi.") }
            )
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            val res = repository.deleteTransaction(txId)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal menghapus transaksi.")
            }
        }
    }

    fun saveBudget(
        familyId: String,
        memberUids: List<String>,
        category: String,
        limitAmount: Double
    ) {
        viewModelScope.launch {
            val res = repository.addOrUpdateBudget(
                FinanceBudget(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    category = category,
                    limitAmount = limitAmount,
                    monthKey = currentMonthKey()
                )
            )
            _message.value = res.fold(
                onSuccess = { "Anggaran bulanan diperbarui." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan anggaran.") }
            )
        }
    }
}
