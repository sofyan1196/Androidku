package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MemberRole(val labelId: String) {
    ADMIN("Administrator"),
    FAMILY_MEMBER("Anggota Keluarga")
}

enum class MemberStatus {
    ACTIVE,
    INVITED
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val familyId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Family(
    @DocumentId val id: String = "",
    val name: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val driveConnected: Boolean = false,
    val driveEmail: String? = null,
    val driveRootFolderId: String? = null,
    val driveFolderIds: Map<String, String>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val familyId: String = "",
    val displayName: String = "",
    val role: String = MemberRole.FAMILY_MEMBER.name,
    val status: String = MemberStatus.ACTIVE.name,
    val memberUids: List<String> = emptyList(),
    val photoUrl: String? = null,
    val inviteCode: String? = null,
    val relationLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAdmin: Boolean
        get() = role == MemberRole.ADMIN.name && status == MemberStatus.ACTIVE.name
}

@Keep
@IgnoreExtraProperties
data class FamilyInvite(
    @DocumentId val id: String = "",
    val code: String = "",
    val familyId: String = "",
    val familyName: String = "",
    val createdBy: String = "",
    val targetRole: String = MemberRole.FAMILY_MEMBER.name,
    val active: Boolean = true,
    val usedBy: String? = null,
    val usedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        return mapOf(
            "code" to code,
            "familyId" to familyId,
            "familyName" to familyName,
            "createdBy" to createdBy,
            "targetRole" to MemberRole.FAMILY_MEMBER.name,
            "active" to active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}
