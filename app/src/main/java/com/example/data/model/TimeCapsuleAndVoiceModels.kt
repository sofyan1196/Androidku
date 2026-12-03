package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CapsuleSealMode(val labelId: String, val subtitleId: String) {
    TERSEGEL_KETAT(
        labelId = "Tersegel Ketat",
        subtitleId = "Hanya bisa dibuka setelah tanggal tujuan tiba"
    ),
    PRATINJAU_ORTU(
        labelId = "Boleh Dipratinjau",
        subtitleId = "Orang tua bisa melihat kapan saja sambil tetap tersimpan untuk Alshamira"
    )
}

enum class CapsuleSlideKind(val labelId: String) {
    TEXT("Kata-Kata"),
    PHOTO("Foto"),
    VIDEO("Video"),
    VOICE("Suara"),
    DOCUMENT("Dokumen")
}

enum class BabyVoiceCategory(val labelId: String, val emoji: String) {
    TAWA("Tawa Lucu", "😂"),
    OCEH("Ocehan Bayi", "👶"),
    NYANYI("Nyanyian", "🎵"),
    CERITA("Cerita Manis", "💬")
}

@Keep
@IgnoreExtraProperties
data class AlshamiraTimeCapsule(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val authorName: String = "",
    val authorRole: String = "",
    val title: String = "",
    val openingMessage: String = "",
    val closingPrayer: String? = null,
    val unlockAtMillis: Long = 0L,
    val targetAgeLabel: String = "",
    val sealMode: String = CapsuleSealMode.TERSEGEL_KETAT.name,
    val openedByParents: Boolean = false,
    val openedAtMillis: Long? = null,
    val slideCount: Int = 0,
    val bgmDriveFileId: String? = null,
    val bgmInlineMediaData: String? = null,
    val bgmMimeType: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "authorName" to authorName,
        "authorRole" to authorRole,
        "title" to title,
        "openingMessage" to openingMessage,
        "closingPrayer" to closingPrayer?.takeIf { it.isNotBlank() },
        "unlockAtMillis" to unlockAtMillis,
        "targetAgeLabel" to targetAgeLabel,
        "sealMode" to sealMode,
        "openedByParents" to openedByParents,
        "openedAtMillis" to openedAtMillis,
        "slideCount" to slideCount,
        "bgmDriveFileId" to bgmDriveFileId?.takeIf { it.isNotBlank() },
        "bgmInlineMediaData" to bgmInlineMediaData?.takeIf { it.isNotBlank() },
        "bgmMimeType" to bgmMimeType?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class TimeCapsuleSlide(
    @DocumentId val id: String = "",
    val capsuleId: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val slideIndex: Int = 0,
    val mediaKind: String = CapsuleSlideKind.PHOTO.name,
    val captionText: String = "",
    val fileName: String? = null,
    val mimeType: String? = null,
    val durationSec: Int? = null,
    val mediaDriveFileId: String? = null,
    val inlineMediaData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "capsuleId" to capsuleId,
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "slideIndex" to slideIndex,
        "mediaKind" to mediaKind,
        "captionText" to captionText,
        "fileName" to fileName?.takeIf { it.isNotBlank() },
        "mimeType" to mimeType?.takeIf { it.isNotBlank() },
        "durationSec" to durationSec,
        "mediaDriveFileId" to mediaDriveFileId?.takeIf { it.isNotBlank() },
        "inlineMediaData" to inlineMediaData?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class BabyVoiceMemory(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val babyId: String = "",
    val recordedByName: String = "",
    val title: String = "",
    val category: String = BabyVoiceCategory.TAWA.name,
    val durationSec: Int = 1,
    val mediaDriveFileId: String? = null,
    val inlineMediaData: String? = null,
    val mimeType: String? = null,
    val favorite: Boolean = false,
    val recordedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "babyId" to babyId,
        "recordedByName" to recordedByName,
        "title" to title,
        "category" to category,
        "durationSec" to durationSec,
        "mediaDriveFileId" to mediaDriveFileId?.takeIf { it.isNotBlank() },
        "inlineMediaData" to inlineMediaData?.takeIf { it.isNotBlank() },
        "mimeType" to mimeType?.takeIf { it.isNotBlank() },
        "favorite" to favorite,
        "recordedAtMillis" to recordedAtMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}
