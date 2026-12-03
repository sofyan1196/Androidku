package com.example.data.repository

import com.example.core.OperationType
import com.example.core.extractFirestoreRootError
import com.example.core.handleFirestoreError
import com.example.data.model.DataVisibility
import com.example.data.model.FinanceBudget
import com.example.data.model.FinanceTransaction
import com.example.data.model.PlannerEvent
import com.example.data.model.PlannerTask
import com.example.data.model.TaskStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PlannerFinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun observeEvents(uid: String): Flow<List<PlannerEvent>> {
        val path = "planner_events"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PlannerEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.eventDateMillis }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addEvent(event: PlannerEvent): Result<Unit> {
        val path = "planner_events"
        return try {
            val uid = requireUserId()
            require(event.title.trim().length in 1..140) { "Judul acara wajib diisi (maksimal 140 karakter)." }
            val normalized = event.copy(
                createdBy = uid,
                memberUids = (event.memberUids + uid).distinct().take(10),
                title = event.title.trim()
            )
            db.collection(path).document().set(normalized.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(eventId: String): Result<Unit> {
        val path = "planner_events/$eventId"
        return try {
            requireUserId()
            db.collection("planner_events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeTasks(uid: String): Flow<List<PlannerTask>> {
        val path = "planner_tasks"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PlannerTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<PlannerTask> { it.status == TaskStatus.SELESAI.name }
                        .thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addTask(task: PlannerTask): Result<Unit> {
        val path = "planner_tasks"
        return try {
            val uid = requireUserId()
            require(task.title.trim().length in 1..140) { "Judul tugas wajib diisi." }
            val normalized = task.copy(
                createdBy = uid,
                memberUids = (task.memberUids + uid).distinct().take(10),
                title = task.title.trim()
            )
            db.collection(path).document().set(normalized.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskStatus(taskId: String, currentlyCompleted: Boolean): Result<Unit> {
        val path = "planner_tasks/$taskId"
        return try {
            requireUserId()
            val nextStatus = if (currentlyCompleted) TaskStatus.BELUM.name else TaskStatus.SELESAI.name
            db.collection("planner_tasks").document(taskId).update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        val path = "planner_tasks/$taskId"
        return try {
            requireUserId()
            db.collection("planner_tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Dual-scoped query matching firestore.rules: own entries + shared FAMILY entries
    fun observeTransactions(uid: String): Flow<List<FinanceTransaction>> {
        val path = "finance_transactions"
        val myFlow = db.collection(path)
            .whereEqualTo("createdBy", uid)
            .snapshots()
            .map { it.toObjects(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        val familyFlow = db.collection(path)
            .whereArrayContains("memberUids", uid)
            .whereEqualTo("visibility", DataVisibility.FAMILY.name)
            .snapshots()
            .map { it.toObjects(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        return combine(myFlow, familyFlow) { mine, shared ->
            (mine + shared)
                .distinctBy { it.id }
                .sortedByDescending { it.dateMillis }
        }.catch { error ->
            val root = extractFirestoreRootError(error)
            if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
            throw root
        }
    }

    suspend fun addTransaction(tx: FinanceTransaction): Result<Unit> {
        val path = "finance_transactions"
        return try {
            val uid = requireUserId()
            require(tx.title.trim().length in 1..120) { "Judul transaksi wajib diisi." }
            require(tx.amount > 0.0) { "Nominal transaksi harus lebih dari 0." }
            val normalized = tx.copy(
                createdBy = uid,
                memberUids = (tx.memberUids + uid).distinct().take(10),
                title = tx.title.trim(),
                category = tx.category.trim().ifBlank { "Lainnya" }.take(60)
            )
            db.collection(path).document().set(normalized.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(txId: String): Result<Unit> {
        val path = "finance_transactions/$txId"
        return try {
            requireUserId()
            db.collection("finance_transactions").document(txId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBudgets(uid: String): Flow<List<FinanceBudget>> {
        val path = "finance_budgets"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FinanceBudget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addOrUpdateBudget(budget: FinanceBudget): Result<Unit> {
        val path = "finance_budgets"
        return try {
            val uid = requireUserId()
            require(budget.category.trim().length in 1..60) { "Kategori anggaran wajib diisi." }
            require(budget.limitAmount > 0.0) { "Batas anggaran harus lebih dari 0." }
            require(budget.monthKey.length == 7) { "Format bulan harus YYYY-MM." }
            val docId = budget.id.ifBlank {
                "${budget.familyId}_${budget.monthKey}_${budget.category.trim().lowercase().replace(Regex("[^a-z0-9]"), "_")}"
            }
            val ref = db.collection(path).document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "category" to budget.category.trim(),
                        "limitAmount" to budget.limitAmount,
                        "monthKey" to budget.monthKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val normalized = budget.copy(
                    createdBy = uid,
                    memberUids = (budget.memberUids + uid).distinct().take(10),
                    category = budget.category.trim()
                )
                ref.set(normalized.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSavingsGoals(uid: String): Flow<List<com.example.data.model.FamilySavingsGoal>> {
        val path = "family_savings_goals"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    com.example.data.model.FamilySavingsGoal::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addSavingsGoal(goal: com.example.data.model.FamilySavingsGoal): Result<Unit> {
        val path = "family_savings_goals"
        return try {
            val uid = requireUserId()
            require(goal.title.trim().length in 1..120) { "Nama target tabungan wajib diisi." }
            require(goal.targetAmount > 0.0 && goal.targetAmount <= 10_000_000_000.0) { "Target dana harus lebih dari Rp 0." }
            require(goal.savedAmount >= 0.0 && goal.savedAmount <= 10_000_000_000.0) { "Saldo awal tidak valid." }
            val normalized = goal.copy(
                createdBy = uid,
                memberUids = (goal.memberUids + uid).distinct().take(10),
                title = goal.title.trim(),
                notes = goal.notes?.trim()?.take(400)
            )
            db.collection(path).document().set(normalized.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun depositToSavingsGoal(goalId: String, amount: Double): Result<Unit> {
        val path = "family_savings_goals/$goalId"
        return try {
            requireUserId()
            require(amount > 0.0) { "Nominal setoran harus lebih dari Rp 0." }
            db.collection("family_savings_goals").document(goalId).update(
                mapOf(
                    "savedAmount" to FieldValue.increment(amount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsGoal(goalId: String): Result<Unit> {
        val path = "family_savings_goals/$goalId"
        return try {
            requireUserId()
            db.collection("family_savings_goals").document(goalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
