package com.example.data.repository

import com.example.core.OperationType
import com.example.core.extractFirestoreRootError
import com.example.core.handleFirestoreError
import com.example.data.model.DriveFolderKey
import com.example.data.model.Family
import com.example.data.model.FamilyAlbum
import com.example.data.model.FamilyInvite
import com.example.data.model.FamilyMember
import com.example.data.model.MemberRole
import com.example.data.model.MemberStatus
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AuthFamilyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    suspend fun syncSignedInUserProfile(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Identitas pengguna tidak sesuai." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Anggota Keluarga" }.take(80)
            val safeEmail = email.trim().ifBlank { "no-email@ourlittlehome.app" }.take(120)
            if (!snap.exists()) {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to photoUrl?.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) {
                    updates["photoUrl"] = photoUrl.take(500)
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun registerFcmToken(uid: String, token: String): Result<Unit> {
        val cleanToken = token.trim()
        if (cleanToken.length !in 10..300) {
            return Result.failure(IllegalArgumentException("Format token FCM tidak valid."))
        }
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Identitas pengguna tidak sesuai." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val user = auth.currentUser
                val safeName = user?.displayName?.trim()?.ifBlank { "Anggota Keluarga" }?.take(80)
                    ?: "Anggota Keluarga"
                val safeEmail = user?.email?.trim()?.ifBlank { "no-email@ourlittlehome.app" }?.take(120)
                    ?: "no-email@ourlittlehome.app"
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to user?.photoUrl?.toString()?.take(500),
                    "fcmTokens" to listOf(cleanToken),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val existingTokens = (snap.get("fcmTokens") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it.length in 10..300 }
                    ?: emptyList()
                val merged = (listOf(cleanToken) + existingTokens).distinct().take(10)
                if (merged != existingTokens) {
                    docRef.update(
                        mapOf(
                            "fcmTokens" to merged,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyMembership(uid: String): Flow<FamilyMember?> {
        val path = "family_members/$uid"
        return db.collection("family_members").document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(root, OperationType.GET, path)
                }
                throw root
            }
    }

    fun observeFamily(familyId: String, uid: String): Flow<Family?> {
        val path = "families/$familyId"
        return db.collection("families").document(familyId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(Family::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(root, OperationType.GET, path)
                }
                throw root
            }
    }

    fun observeFamilyMembers(uid: String): Flow<List<FamilyMember>> {
        val path = "family_members"
        return db.collection("family_members")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.role != MemberRole.ADMIN.name }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    fun observeAdminInvites(uid: String): Flow<List<FamilyInvite>> {
        val path = "family_invites"
        return db.collection("family_invites")
            .whereEqualTo("createdBy", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(root, OperationType.LIST, path)
                }
                throw root
            }
    }

    suspend fun createInviteCode(familyId: String, familyName: String): Result<String> {
        val code = "OLH-" + UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
        val path = "family_invites/$code"
        return try {
            val uid = requireUserId()
            val invite = FamilyInvite(
                code = code,
                familyId = familyId,
                familyName = familyName.trim().take(80).ifBlank { "Our Little Home" },
                createdBy = uid,
                targetRole = MemberRole.FAMILY_MEMBER.name,
                active = true
            )
            db.collection("family_invites").document(code).set(invite.toCreateMap()).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun bootstrapFirstFamilyDirectly(
        familyName: String,
        displayName: String,
        photoUrl: String?,
        relationLabel: String = "Ayah / Administrator"
    ): Result<Unit> {
        val familyId = "our_little_home"
        val path = "families/$familyId"
        return try {
            val uid = requireUserId()
            val safeFamilyName = familyName.trim().ifBlank { "Our Little Home" }.take(80)
            val safeDisplayName = displayName.trim().ifBlank { "Sofyan Hadi" }.take(80)

            val familyRef = db.collection("families").document(familyId)
            val memberRef = db.collection("family_members").document(uid)

            val existingMember = memberRef.get().await()
            if (existingMember.exists()) {
                return Result.success(Unit)
            }

            // Step 1: Atomic 2-doc batch (enforced by firestore.rules: only succeeds if our_little_home doesn't exist yet)
            val batch = db.batch()
            batch.set(
                familyRef,
                mapOf(
                    "name" to safeFamilyName,
                    "createdBy" to uid,
                    "memberUids" to listOf(uid),
                    "driveConnected" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val memberPayload = mutableMapOf<String, Any>(
                "uid" to uid,
                "familyId" to familyId,
                "displayName" to safeDisplayName,
                "role" to MemberRole.ADMIN.name,
                "status" to MemberStatus.ACTIVE.name,
                "memberUids" to listOf(uid),
                "relationLabel" to relationLabel.trim().take(50),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) {
                memberPayload["photoUrl"] = photoUrl.take(500)
            }
            batch.set(memberRef, memberPayload)
            batch.commit().await()

            // Step 2: Now family_members/{uid} exists -> seed Alshamira profile, 5 default albums, and update user profile
            val babyRef = db.collection("baby_profiles").document("alshamira_profile")
            if (!babyRef.get().await().exists()) {
                babyRef.set(
                    mapOf(
                        "familyId" to familyId,
                        "createdBy" to uid,
                        "memberUids" to listOf(uid),
                        "fullName" to "Alshamira",
                        "nickname" to "Shamira",
                        "birthDateMillis" to (System.currentTimeMillis() - 180L * 86_400_000L),
                        "gender" to "PEREMPUAN",
                        "bloodType" to "O",
                        "notes" to "Putri kecil kesayangan Sofyan & Himmatul",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            ensureDefaultAlbums(familyId = familyId, memberUids = listOf(uid))

            val userRef = db.collection("users").document(uid)
            if (userRef.get().await().exists()) {
                userRef.update(
                    mapOf(
                        "familyId" to familyId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemInviteCode(
        rawCode: String,
        displayName: String,
        photoUrl: String?,
        relationLabel: String?
    ): Result<Unit> {
        val code = rawCode.trim().uppercase()
        val invitePath = "family_invites/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[a-zA-Z0-9_\\-]+$")) && code.length in 4..40) {
                "Format kode undangan tidak valid."
            }
            val inviteSnap = db.collection("family_invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Kode undangan tidak ditemukan."))
            }
            val invite = inviteSnap.toObject(FamilyInvite::class.java)
                ?: return Result.failure(IllegalArgumentException("Data undangan tidak valid."))
            if (!invite.active) {
                return Result.failure(IllegalStateException("Kode undangan sudah pernah digunakan."))
            }

            val memberPayload = mapOf(
                "uid" to uid,
                "familyId" to invite.familyId,
                "displayName" to displayName.trim().ifBlank { "Anggota Keluarga" }.take(80),
                "role" to MemberRole.FAMILY_MEMBER.name,
                "status" to MemberStatus.ACTIVE.name,
                "memberUids" to listOf(invite.createdBy, uid).distinct(),
                "photoUrl" to photoUrl?.take(500),
                "inviteCode" to code,
                "relationLabel" to relationLabel?.trim()?.take(50),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("family_members").document(uid).set(memberPayload).await()
            db.collection("family_invites").document(code).update(
                mapOf(
                    "active" to false,
                    "usedBy" to uid,
                    "usedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("families").document(invite.familyId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val userRef = db.collection("users").document(uid)
            if (userRef.get().await().exists()) {
                userRef.update(
                    mapOf(
                        "familyId" to invite.familyId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, invitePath)
            Result.failure(e)
        }
    }

    suspend fun updateFamilyDriveMetadata(
        familyId: String,
        driveConnected: Boolean,
        driveEmail: String?,
        driveRootFolderId: String?,
        driveFolderIds: Map<String, String>?
    ): Result<Unit> {
        val path = "families/$familyId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "driveConnected" to driveConnected,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (driveEmail != null) updates["driveEmail"] = driveEmail.take(120)
            if (driveRootFolderId != null) updates["driveRootFolderId"] = driveRootFolderId.take(160)
            if (driveFolderIds != null) updates["driveFolderIds"] = driveFolderIds
            db.collection("families").document(familyId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureDefaultAlbums(
        familyId: String,
        memberUids: List<String>,
        folderIds: Map<String, String> = emptyMap()
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val safeMembers = (memberUids + uid).distinct().take(10)
            for (folderKey in DriveFolderKey.entries) {
                val albumDocId = "${familyId}_${folderKey.ruleKey.lowercase()}"
                val ref = db.collection("family_albums").document(albumDocId)
                val existing = ref.get().await()
                val mappedDriveId = folderIds[folderKey.ruleKey] ?: folderIds[folderKey.folderName]
                if (!existing.exists()) {
                    val album = FamilyAlbum(
                        familyId = familyId,
                        createdBy = uid,
                        memberUids = safeMembers,
                        name = folderKey.albumLabel,
                        folderKey = folderKey.ruleKey,
                        mediaCount = 0L,
                        driveFolderId = mappedDriveId,
                        description = "Folder Google Drive: Our Little Home/${folderKey.folderName}"
                    )
                    ref.set(album.toCreateMap()).await()
                } else if (!mappedDriveId.isNullOrBlank()) {
                    ref.update(
                        mapOf(
                            "driveFolderId" to mappedDriveId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "family_albums")
            Result.failure(e)
        }
    }
}
