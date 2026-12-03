package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.currentMonthKey
import com.example.core.extractFirestoreRootError
import com.example.core.friendlyIndonesianError
import com.example.data.local.AlarmToneMode
import com.example.data.model.DataVisibility
import com.example.data.model.EventCategory
import com.example.data.model.FamilySavingsGoal
import com.example.data.model.FinanceBudget
import com.example.data.model.FinanceTransaction
import com.example.data.model.PlannerEvent
import com.example.data.model.PlannerTask
import com.example.data.model.SavingsGoalCategory
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TransactionType
import com.example.data.repository.PlannerFinanceRepository
import com.example.notifications.FamilyAlarmManager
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

    val savingsGoalsState: StateFlow<UiState<List<FamilySavingsGoal>>> =
        repository.observeSavingsGoals(currentUserId)
            .map<List<FamilySavingsGoal>, UiState<List<FamilySavingsGoal>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("PlannerFinanceVM", "observeSavingsGoals", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat target tabungan impian")))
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
        description: String,
        reminderEnabled: Boolean = true,
        context: Context? = null,
        toneMode: AlarmToneMode = AlarmToneMode.MUSICAL_ALARM,
        reminderDelaySeconds: Long? = null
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
                    reminderEnabled = reminderEnabled
                )
            )
            if (res.isSuccess && reminderEnabled && context != null) {
                val triggerAt = if (reminderDelaySeconds != null && reminderDelaySeconds > 0L) {
                    System.currentTimeMillis() + reminderDelaySeconds * 1000L
                } else {
                    (eventDateMillis - 3_600_000L).coerceAtLeast(System.currentTimeMillis() + 15_000L)
                }
                FamilyAlarmManager.scheduleAlarmAt(
                    context = context,
                    alarmId = ("ev_${title}_$eventDateMillis").hashCode(),
                    triggerAtMillis = triggerAt,
                    title = "Pengingat: $title",
                    body = "${location.ifBlank { "Rumah Kecil Kita" }} • ${description.ifBlank { "Saatnya bersiap bersama keluarga." }}",
                    toneMode = toneMode
                )
            }
            _message.value = res.fold(
                onSuccess = {
                    if (reminderEnabled && context != null) "Acara & alarm pengingat disimpan."
                    else "Acara berhasil ditambahkan."
                },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan acara.") }
            )
        }
    }

    fun applyDailyTaskTemplates(
        familyId: String,
        memberUids: List<String>,
        existingTasks: List<PlannerTask>
    ) {
        viewModelScope.launch {
            val existing = existingTasks.map { it.title.lowercase() }.toSet()
            val templates = listOf(
                Triple("Steril botol & alat makan Alshamira", TaskPriority.TINGGI, "Bunda Himmatul"),
                Triple("Cek stok popok, tisu basah & minyak telon", TaskPriority.TINGGI, "Sofyan & Himmatul"),
                Triple("Jemur pagi & stimulasi Alshamira", TaskPriority.SEDANG, "Bunda Himmatul"),
                Triple("Siapkan menu masakan & MPASI besok", TaskPriority.SEDANG, "Bunda Himmatul"),
                Triple("Catat pengeluaran harian rumah tangga", TaskPriority.RENDAH, "Sofyan & Himmatul")
            )
            var added = 0
            for ((title, priority, assignee) in templates) {
                if (title.lowercase() in existing) continue
                val res = repository.addTask(
                    PlannerTask(
                        familyId = familyId,
                        createdBy = currentUserId,
                        memberUids = memberUids,
                        title = title,
                        priority = priority.name,
                        status = TaskStatus.BELUM.name,
                        assigneeName = assignee
                    )
                )
                if (res.isSuccess) added++
            }
            _message.value = if (added > 0) {
                "$added template tugas harian ditambahkan."
            } else {
                "Semua template tugas harian sudah ada."
            }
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

    fun addSavingsGoal(
        familyId: String,
        memberUids: List<String>,
        title: String,
        category: SavingsGoalCategory,
        targetAmount: Double,
        initialSavedAmount: Double,
        targetDateMillis: Long?,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addSavingsGoal(
                FamilySavingsGoal(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = title,
                    category = category.name,
                    targetAmount = targetAmount,
                    savedAmount = initialSavedAmount.coerceAtLeast(0.0),
                    targetDateMillis = targetDateMillis,
                    notes = notes
                )
            )
            _message.value = res.fold(
                onSuccess = { "Target tabungan impian berhasil dibuat." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan target tabungan.") }
            )
        }
    }

    fun depositToSavingsGoal(goalId: String, amount: Double, goalTitle: String) {
        viewModelScope.launch {
            val res = repository.depositToSavingsGoal(goalId, amount)
            _message.value = res.fold(
                onSuccess = { "Alhamdulillah! Setoran untuk \"$goalTitle\" berhasil dicatat." },
                onFailure = { friendlyIndonesianError(it, "Gagal mencatat setoran tabungan.") }
            )
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        viewModelScope.launch {
            val res = repository.deleteSavingsGoal(goalId)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal menghapus target tabungan.")
            }
        }
    }

    fun applySavingsGoalTemplates(
        familyId: String,
        memberUids: List<String>,
        existingGoals: List<FamilySavingsGoal>
    ) {
        viewModelScope.launch {
            val existingTitles = existingGoals.map { it.title.lowercase() }.toSet()
            val oneYearMs = 365L * 86_400_000L
            val templates = listOf(
                Triple("Dana Pendidikan Alshamira", SavingsGoalCategory.PENDIDIKAN, 25_000_000.0),
                Triple("Dana Darurat Keluarga", SavingsGoalCategory.DARURAT, 15_000_000.0),
                Triple("Tabungan Perlengkapan & Tumbuh Kembang", SavingsGoalCategory.RUMAH, 5_000_000.0),
                Triple("Liburan & Silaturahmi Keluarga", SavingsGoalCategory.LIBURAN, 7_500_000.0)
            )
            var added = 0
            for ((title, cat, target) in templates) {
                if (title.lowercase() in existingTitles) continue
                val res = repository.addSavingsGoal(
                    FamilySavingsGoal(
                        familyId = familyId,
                        createdBy = currentUserId,
                        memberUids = memberUids,
                        title = title,
                        category = cat.name,
                        targetAmount = target,
                        savedAmount = 0.0,
                        targetDateMillis = System.currentTimeMillis() + oneYearMs,
                        notes = "Target bersama Sofyan & Himmatul"
                    )
                )
                if (res.isSuccess) added++
            }
            _message.value = if (added > 0) {
                "$added template tabungan impian keluarga ditambahkan."
            } else {
                "Semua template tabungan impian sudah ada."
            }
        }
    }
}
