package com.example.data.repository

import com.example.core.OperationType
import com.example.core.extractFirestoreRootError
import com.example.core.handleFirestoreError
import com.example.data.model.AlshamiraTimeCapsule
import com.example.data.model.BabyVoiceMemory
import com.example.data.model.TimeCapsuleSlide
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TimeCapsuleAndVoiceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun observeTimeCapsules(uid: String): Flow<List<AlshamiraTimeCapsule>> {
        val path = "alshamira_time_capsules"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AlshamiraTimeCapsule::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.unlockAtMillis }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    fun observeCapsuleSlides(uid: String): Flow<List<TimeCapsuleSlide>> {
        val path = "alshamira_capsule_slides"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    TimeCapsuleSlide::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.slideIndex }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun createTimeCapsuleWithSlides(
        capsule: AlshamiraTimeCapsule,
        slides: List<TimeCapsuleSlide>
    ): Result<String> {
        val path = "alshamira_time_capsules"
        return try {
            val uid = requireUserId()
            require(capsule.title.trim().length in 1..120) { "Judul kapsul waktu wajib diisi." }
            require(capsule.openingMessage.trim().length in 1..4000) { "Surat pembuka wajib diisi." }
            require(slides.size <= 50) { "Maksimal 50 slide per kapsul waktu." }

            val capsuleRef = db.collection(path).document()
            val normalizedMembers = (capsule.memberUids + uid).distinct().take(10)
            val normalizedCapsule = capsule.copy(
                createdBy = uid,
                memberUids = normalizedMembers,
                title = capsule.title.trim().take(120),
                openingMessage = capsule.openingMessage.trim().take(4000),
                closingPrayer = capsule.closingPrayer?.trim()?.take(1000)?.takeIf { it.isNotBlank() },
                targetAgeLabel = capsule.targetAgeLabel.trim().ifBlank { "Masa Depan" }.take(60),
                slideCount = slides.size
            )

            val batch = db.batch()
            batch.set(capsuleRef, normalizedCapsule.toCreateMap())
            slides.forEachIndexed { idx, slide ->
                val slideRef = db.collection("alshamira_capsule_slides").document()
                val normalizedSlide = slide.copy(
                    capsuleId = capsuleRef.id,
                    familyId = capsule.familyId,
                    createdBy = uid,
                    memberUids = normalizedMembers,
                    slideIndex = idx,
                    captionText = slide.captionText.trim().take(1500),
                    fileName = slide.fileName?.trim()?.take(160)
                )
                batch.set(slideRef, normalizedSlide.toCreateMap())
            }
            batch.commit().await()
            Result.success(capsuleRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendSlideToCapsule(
        capsuleId: String,
        slide: TimeCapsuleSlide,
        newSlideCount: Int
    ): Result<Unit> {
        val path = "alshamira_capsule_slides"
        return try {
            val uid = requireUserId()
            val normalizedMembers = (slide.memberUids + uid).distinct().take(10)
            val normalizedSlide = slide.copy(
                capsuleId = capsuleId,
                createdBy = uid,
                memberUids = normalizedMembers,
                captionText = slide.captionText.trim().take(1500),
                fileName = slide.fileName?.trim()?.take(160)
            )
            val batch = db.batch()
            val slideRef = db.collection(path).document()
            batch.set(slideRef, normalizedSlide.toCreateMap())
            batch.update(
                db.collection("alshamira_time_capsules").document(capsuleId),
                mapOf(
                    "slideCount" to newSlideCount.coerceIn(0, 50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markCapsuleOpened(capsuleId: String): Result<Unit> {
        val path = "alshamira_time_capsules/$capsuleId"
        return try {
            requireUserId()
            db.collection("alshamira_time_capsules").document(capsuleId)
                .update(
                    mapOf(
                        "openedByParents" to true,
                        "openedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTimeCapsule(capsuleId: String, slides: List<TimeCapsuleSlide>): Result<Unit> {
        val path = "alshamira_time_capsules/$capsuleId"
        return try {
            requireUserId()
            val batch = db.batch()
            slides.filter { it.capsuleId == capsuleId && it.id.isNotBlank() }.forEach { slide ->
                batch.delete(db.collection("alshamira_capsule_slides").document(slide.id))
            }
            batch.delete(db.collection("alshamira_time_capsules").document(capsuleId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBabyVoiceMemories(uid: String): Flow<List<BabyVoiceMemory>> {
        val path = "baby_voice_memories"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    BabyVoiceMemory::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareByDescending<BabyVoiceMemory> { it.favorite }
                        .thenByDescending { it.recordedAtMillis }
                )
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addBabyVoiceMemory(voice: BabyVoiceMemory): Result<Unit> {
        val path = "baby_voice_memories"
        return try {
            val uid = requireUserId()
            require(voice.title.trim().length in 1..100) { "Judul rekaman suara wajib diisi." }
            val normalized = voice.copy(
                createdBy = uid,
                memberUids = (voice.memberUids + uid).distinct().take(10),
                title = voice.title.trim().take(100),
                recordedByName = voice.recordedByName.trim().ifBlank { "Orang Tua" }.take(80),
                durationSec = voice.durationSec.coerceIn(1, 120)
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

    suspend fun toggleVoiceFavorite(voiceId: String, currentFavorite: Boolean): Result<Unit> {
        val path = "baby_voice_memories/$voiceId"
        return try {
            requireUserId()
            db.collection("baby_voice_memories").document(voiceId)
                .update(
                    mapOf(
                        "favorite" to !currentFavorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBabyVoiceMemory(voiceId: String): Result<Unit> {
        val path = "baby_voice_memories/$voiceId"
        return try {
            requireUserId()
            db.collection("baby_voice_memories").document(voiceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
