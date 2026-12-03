package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EventCategory(val labelId: String) {
    KELUARGA("Keluarga"),
    ANAK("Alshamira"),
    KESEHATAN("Kesehatan"),
    SPESIAL("Momen Spesial")
}

enum class TaskPriority(val labelId: String) {
    RENDAH("Rendah"),
    SEDANG("Sedang"),
    TINGGI("Tinggi")
}

enum class TaskStatus(val labelId: String) {
    BELUM("Belum Selesai"),
    SELESAI("Selesai")
}

enum class TransactionType(val labelId: String) {
    PEMASUKAN("Pemasukan"),
    PENGELUARAN("Pengeluaran")
}

enum class DataVisibility(val labelId: String) {
    FAMILY("Keluarga"),
    PRIVATE("Pribadi")
}

@Keep
@IgnoreExtraProperties
data class PlannerEvent(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val eventDateMillis: Long = 0L,
    val category: String = EventCategory.KELUARGA.name,
    val description: String? = null,
    val location: String? = null,
    val reminderEnabled: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "title" to title,
        "eventDateMillis" to eventDateMillis,
        "category" to category,
        "description" to description?.takeIf { it.isNotBlank() },
        "location" to location?.takeIf { it.isNotBlank() },
        "reminderEnabled" to reminderEnabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class PlannerTask(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val priority: String = TaskPriority.SEDANG.name,
    val status: String = TaskStatus.BELUM.name,
    val assigneeName: String? = null,
    val dueDateMillis: Long? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "title" to title,
        "priority" to priority,
        "status" to status,
        "assigneeName" to assigneeName?.takeIf { it.isNotBlank() },
        "dueDateMillis" to dueDateMillis,
        "notes" to notes?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val amount: Double = 0.0,
    val txType: String = TransactionType.PENGELUARAN.name,
    val category: String = "",
    val visibility: String = DataVisibility.FAMILY.name,
    val dateMillis: Long = 0L,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "title" to title,
        "amount" to amount,
        "txType" to txType,
        "category" to category,
        "visibility" to visibility,
        "dateMillis" to dateMillis,
        "notes" to notes?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class FinanceBudget(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val category: String = "",
    val limitAmount: Double = 0.0,
    val monthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "category" to category,
        "limitAmount" to limitAmount,
        "monthKey" to monthKey,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class SavingsGoalCategory(val labelId: String) {
    PENDIDIKAN("Pendidikan Alshamira"),
    DARURAT("Dana Darurat"),
    RUMAH("Rumah & Perabot"),
    LIBURAN("Liburan Keluarga"),
    LAINNYA("Impian Lainnya")
}

@Keep
@IgnoreExtraProperties
data class FamilySavingsGoal(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val category: String = SavingsGoalCategory.PENDIDIKAN.name,
    val targetAmount: Double = 0.0,
    val savedAmount: Double = 0.0,
    val targetDateMillis: Long? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "title" to title,
        "category" to category,
        "targetAmount" to targetAmount,
        "savedAmount" to savedAmount,
        "targetDateMillis" to targetDateMillis,
        "notes" to notes?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}
