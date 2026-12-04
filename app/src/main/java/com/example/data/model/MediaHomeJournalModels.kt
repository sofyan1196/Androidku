package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DriveFolderKey(val folderName: String, val albumLabel: String) {
    WEDDING("01 Wedding", "01 Wedding"),
    BABY_ALSHAMIRA("02 Baby Alshamira", "02 Baby Alshamira"),
    FAMILY_MEMORIES("03 Family Memories", "03 Family Memories"),
    DOCUMENTS("04 Documents", "04 Documents"),
    BACKUP("05 Backup", "05 Backup");

    val ruleKey: String
        get() = when (this) {
            WEDDING -> "01_WEDDING"
            BABY_ALSHAMIRA -> "02_BABY_ALSHAMIRA"
            FAMILY_MEMORIES -> "03_FAMILY_MEMORIES"
            DOCUMENTS -> "04_DOCUMENTS"
            BACKUP -> "05_BACKUP"
        }

    companion object {
        fun fromRuleKey(key: String?): DriveFolderKey =
            entries.firstOrNull { it.ruleKey == key } ?: FAMILY_MEMORIES
    }
}

enum class MediaType(val labelId: String) {
    IMAGE("Foto"),
    VIDEO("Video")
}

enum class ShoppingListStatus(val labelId: String) {
    AKTIF("Aktif"),
    SELESAI("Selesai")
}

@Keep
@IgnoreExtraProperties
data class FamilyAlbum(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val folderKey: String = DriveFolderKey.FAMILY_MEMORIES.ruleKey,
    val mediaCount: Long = 0L,
    val driveFolderId: String? = null,
    val description: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "name" to name,
        "folderKey" to folderKey,
        "mediaCount" to mediaCount,
        "driveFolderId" to driveFolderId?.takeIf { it.isNotBlank() },
        "description" to description?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class FamilyMedia(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val albumId: String = "",
    val folderKey: String = DriveFolderKey.FAMILY_MEMORIES.ruleKey,
    val fileName: String = "",
    val mediaType: String = MediaType.IMAGE.name,
    val driveFileId: String = "",
    val mimeType: String = "image/jpeg",
    val capturedAtMillis: Long = 0L,
    val caption: String? = null,
    val driveFolderId: String? = null,
    val thumbnailUrl: String? = null,
    val sizeBytes: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "albumId" to albumId,
        "folderKey" to folderKey,
        "fileName" to fileName,
        "mediaType" to mediaType,
        "driveFileId" to driveFileId,
        "mimeType" to mimeType,
        "capturedAtMillis" to capturedAtMillis,
        "caption" to caption?.takeIf { it.isNotBlank() },
        "driveFolderId" to driveFolderId?.takeIf { it.isNotBlank() },
        "thumbnailUrl" to thumbnailUrl?.takeIf { it.isNotBlank() },
        "sizeBytes" to sizeBytes,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ShoppingList(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val status: String = ShoppingListStatus.AKTIF.name,
    val storeName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "title" to title,
        "status" to status,
        "storeName" to storeName?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val listId: String = "",
    val name: String = "",
    val quantity: String = "1",
    val checked: Boolean = false,
    val category: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "listId" to listId,
        "name" to name,
        "quantity" to quantity,
        "checked" to checked,
        "category" to category?.takeIf { it.isNotBlank() },
        "notes" to notes?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class Recipe(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val prepMinutes: Long = 20L,
    val category: String = "",
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val favorite: Boolean = false,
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
        "prepMinutes" to prepMinutes,
        "category" to category,
        "ingredients" to ingredients,
        "steps" to steps,
        "favorite" to favorite,
        "notes" to notes?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val content: String = "",
    val mood: String = "Tenang",
    val visibility: String = DataVisibility.PRIVATE.name,
    val entryDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "title" to title,
        "content" to content,
        "mood" to mood,
        "visibility" to visibility,
        "entryDateMillis" to entryDateMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LoveMessage(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val senderName: String = "",
    val message: String = "",
    val mood: String = "Sayang",
    val pinned: Boolean = false,
    val readByPartner: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "senderName" to senderName,
        "message" to message,
        "mood" to mood,
        "pinned" to pinned,
        "readByPartner" to readByPartner,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class ChatMessageType {
    TEXT,
    LOVE_NOTE,
    PHOTO,
    VOICE,
    DATE_INVITE,
    DAILY_QUESTION,
    STICKER
}

@Keep
@IgnoreExtraProperties
data class CoupleChatMessage(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val senderName: String = "",
    val senderRoleLabel: String = "Pasangan",
    val message: String = "",
    val messageType: String = ChatMessageType.TEXT.name,
    val sentAtMillis: Long = 0L,
    val readByPartner: Boolean = false,
    val pinned: Boolean = false,
    val reaction: String? = null,
    val stickerId: String? = null,
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToPreview: String? = null,
    val mediaDriveFileId: String? = null,
    val mediaMimeType: String? = null,
    val mediaDurationSec: Int? = null,
    val inlineMediaData: String? = null,
    val inviteTitle: String? = null,
    val inviteSchedule: String? = null,
    val inviteStatus: String? = null,
    val inviteRespondedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "senderName" to senderName,
        "senderRoleLabel" to senderRoleLabel,
        "message" to message,
        "messageType" to messageType,
        "sentAtMillis" to sentAtMillis,
        "readByPartner" to readByPartner,
        "pinned" to pinned,
        "reaction" to reaction?.takeIf { it.isNotBlank() },
        "stickerId" to stickerId?.takeIf { it.isNotBlank() },
        "replyToId" to replyToId?.takeIf { it.isNotBlank() },
        "replyToSender" to replyToSender?.takeIf { it.isNotBlank() },
        "replyToPreview" to replyToPreview?.takeIf { it.isNotBlank() },
        "mediaDriveFileId" to mediaDriveFileId?.takeIf { it.isNotBlank() },
        "mediaMimeType" to mediaMimeType?.takeIf { it.isNotBlank() },
        "mediaDurationSec" to mediaDurationSec,
        "inlineMediaData" to inlineMediaData?.takeIf { it.isNotBlank() },
        "inviteTitle" to inviteTitle?.takeIf { it.isNotBlank() },
        "inviteSchedule" to inviteSchedule?.takeIf { it.isNotBlank() },
        "inviteStatus" to inviteStatus?.takeIf { it.isNotBlank() },
        "inviteRespondedBy" to inviteRespondedBy?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class CouplePresence(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val uid: String = "",
    val memberUids: List<String> = emptyList(),
    val displayName: String = "",
    val moodEmoji: String = "🥰",
    val moodLabel: String = "Kangen Kamu",
    val typingUpdatedAtMillis: Long = 0L,
    val missYouPulseAtMillis: Long = 0L,
    val missYouSenderName: String? = null,
    val lastActiveAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "uid" to uid,
        "memberUids" to memberUids,
        "displayName" to displayName,
        "moodEmoji" to moodEmoji,
        "moodLabel" to moodLabel,
        "typingUpdatedAtMillis" to typingUpdatedAtMillis,
        "missYouPulseAtMillis" to missYouPulseAtMillis,
        "missYouSenderName" to missYouSenderName?.takeIf { it.isNotBlank() },
        "lastActiveAtMillis" to lastActiveAtMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val recipientUid: String = "",
    val title: String = "",
    val body: String = "",
    val moduleKey: String = "",
    val readStatus: String = "UNREAD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "recipientUid" to recipientUid,
        "title" to title,
        "body" to body,
        "moduleKey" to moduleKey,
        "readStatus" to readStatus,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class WeeklyMealPlan(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val dayIndex: Int = 0,
    val dayLabel: String = "Senin",
    val breakfast: String = "",
    val lunchMpasi: String = "",
    val dinner: String = "",
    val ingredients: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "familyId" to familyId,
        "createdBy" to createdBy,
        "memberUids" to memberUids,
        "dayIndex" to dayIndex,
        "dayLabel" to dayLabel,
        "breakfast" to breakfast,
        "lunchMpasi" to lunchMpasi,
        "dinner" to dinner,
        "ingredients" to ingredients,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

