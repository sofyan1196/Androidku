package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BabyGender(val labelId: String) {
    PEREMPUAN("Perempuan"),
    LAKI_LAKI("Laki-laki")
}

enum class VaccineStatus(val labelId: String) {
    TERJADWAL("Terjadwal"),
    SELESAI("Sudah Diberikan")
}

enum class MilestoneCategory(val labelId: String) {
    MOTORIK("Motorik"),
    BAHASA("Bahasa"),
    SOSIAL("Sosial"),
    KOGNITIF("Kognitif")
}

@Keep
@IgnoreExtraProperties
data class BabyProfile(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val fullName: String = "",
    val nickname: String = "",
    val birthDateMillis: Long = 0L,
    val gender: String = BabyGender.PEREMPUAN.name,
    val bloodType: String? = null,
    val birthWeightKg: Double? = null,
    val birthHeightCm: Double? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "fullName" to fullName,
        "nickname" to nickname,
        "birthDateMillis" to birthDateMillis,
        "gender" to gender,
        "bloodType" to bloodType?.takeIf { it.isNotBlank() },
        "birthWeightKg" to birthWeightKg,
        "birthHeightCm" to birthHeightCm,
        "notes" to notes?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class BabyGrowth(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val babyId: String = "",
    val measuredAtMillis: Long = 0L,
    val weightKg: Double = 0.0,
    val heightCm: Double = 0.0,
    val headCircumferenceCm: Double = 0.0,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "babyId" to babyId,
        "measuredAtMillis" to measuredAtMillis,
        "weightKg" to weightKg,
        "heightCm" to heightCm,
        "headCircumferenceCm" to headCircumferenceCm,
        "notes" to notes?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class BabyVaccination(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val babyId: String = "",
    val vaccineName: String = "",
    val doseLabel: String = "",
    val status: String = VaccineStatus.TERJADWAL.name,
    val scheduledAtMillis: Long = 0L,
    val administeredAtMillis: Long? = null,
    val clinicName: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "babyId" to babyId,
        "vaccineName" to vaccineName,
        "doseLabel" to doseLabel,
        "status" to status,
        "scheduledAtMillis" to scheduledAtMillis,
        "administeredAtMillis" to administeredAtMillis,
        "clinicName" to clinicName?.takeIf { it.isNotBlank() },
        "notes" to notes?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class BabyMilestone(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val babyId: String = "",
    val title: String = "",
    val category: String = MilestoneCategory.MOTORIK.name,
    val achievedAtMillis: Long = 0L,
    val story: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "babyId" to babyId,
        "title" to title,
        "category" to category,
        "achievedAtMillis" to achievedAtMillis,
        "story" to story?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}
