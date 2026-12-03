package com.example.data.repository

import com.example.core.OperationType
import com.example.core.extractFirestoreRootError
import com.example.core.handleFirestoreError
import com.example.data.model.BabyGrowth
import com.example.data.model.BabyHealthLog
import com.example.data.model.BabyMilestone
import com.example.data.model.BabyProfile
import com.example.data.model.BabyVaccination
import com.example.data.model.VaccineStatus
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

class BabyJournalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun observeBabyProfiles(uid: String): Flow<List<BabyProfile>> {
        val path = "baby_profiles"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { it.toObjects(BabyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun saveBabyProfile(profile: BabyProfile): Result<Unit> {
        val path = "baby_profiles"
        return try {
            val uid = requireUserId()
            require(profile.fullName.trim().length in 1..100) { "Nama lengkap anak wajib diisi." }
            require(profile.nickname.trim().length in 1..50) { "Nama panggilan wajib diisi." }
            val docId = profile.id.ifBlank { "${profile.familyId}_alshamira" }
            val ref = db.collection(path).document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "fullName" to profile.fullName.trim(),
                    "nickname" to profile.nickname.trim(),
                    "birthDateMillis" to profile.birthDateMillis,
                    "gender" to profile.gender,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profile.bloodType?.takeIf { it.isNotBlank() }?.let { updates["bloodType"] = it }
                profile.birthWeightKg?.let { updates["birthWeightKg"] = it }
                profile.birthHeightCm?.let { updates["birthHeightCm"] = it }
                profile.notes?.takeIf { it.isNotBlank() }?.let { updates["notes"] = it }
                ref.update(updates).await()
            } else {
                val normalized = profile.copy(
                    createdBy = uid,
                    memberUids = (profile.memberUids + uid).distinct().take(10),
                    fullName = profile.fullName.trim(),
                    nickname = profile.nickname.trim()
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

    fun observeGrowth(uid: String): Flow<List<BabyGrowth>> {
        val path = "baby_growth"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BabyGrowth::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.measuredAtMillis }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addGrowth(record: BabyGrowth): Result<Unit> {
        val path = "baby_growth"
        return try {
            val uid = requireUserId()
            require(record.weightKg > 0.0 && record.weightKg <= 60.0) { "Berat badan harus antara 0.1 - 60 kg." }
            require(record.heightCm > 0.0 && record.heightCm <= 180.0) { "Tinggi badan harus antara 1 - 180 cm." }
            require(record.headCircumferenceCm > 0.0 && record.headCircumferenceCm <= 80.0) { "Lingkar kepala harus antara 1 - 80 cm." }
            val normalized = record.copy(
                createdBy = uid,
                memberUids = (record.memberUids + uid).distinct().take(10)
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

    fun observeVaccinations(uid: String): Flow<List<BabyVaccination>> {
        val path = "baby_vaccinations"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BabyVaccination::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.scheduledAtMillis }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addVaccination(vaccine: BabyVaccination): Result<Unit> {
        val path = "baby_vaccinations"
        return try {
            val uid = requireUserId()
            require(vaccine.vaccineName.trim().length in 1..100) { "Nama vaksin wajib diisi." }
            val normalized = vaccine.copy(
                createdBy = uid,
                memberUids = (vaccine.memberUids + uid).distinct().take(10),
                vaccineName = vaccine.vaccineName.trim(),
                doseLabel = vaccine.doseLabel.trim().ifBlank { "Dosis 1" }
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

    suspend fun toggleVaccinationDone(vaccineId: String, currentlyDone: Boolean): Result<Unit> {
        val path = "baby_vaccinations/$vaccineId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to if (currentlyDone) VaccineStatus.TERJADWAL.name else VaccineStatus.SELESAI.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!currentlyDone) {
                updates["administeredAtMillis"] = System.currentTimeMillis()
            }
            db.collection("baby_vaccinations").document(vaccineId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMilestones(uid: String): Flow<List<BabyMilestone>> {
        val path = "baby_milestones"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BabyMilestone::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.achievedAtMillis }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addMilestone(milestone: BabyMilestone): Result<Unit> {
        val path = "baby_milestones"
        return try {
            val uid = requireUserId()
            require(milestone.title.trim().length in 1..120) { "Judul milestone wajib diisi." }
            val normalized = milestone.copy(
                createdBy = uid,
                memberUids = (milestone.memberUids + uid).distinct().take(10),
                title = milestone.title.trim()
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

    fun observeHealthLogs(uid: String): Flow<List<BabyHealthLog>> {
        val path = "baby_health_logs"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BabyHealthLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.loggedAtMillis }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addHealthLog(log: BabyHealthLog): Result<Unit> {
        val path = "baby_health_logs"
        return try {
            val uid = requireUserId()
            require(log.title.trim().length in 1..120) { "Judul catatan kesehatan wajib diisi." }
            val normalized = log.copy(
                createdBy = uid,
                memberUids = (log.memberUids + uid).distinct().take(10),
                title = log.title.trim(),
                valueLabel = log.valueLabel?.trim()?.take(60),
                notes = log.notes?.trim()?.take(500)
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

    suspend fun deleteHealthLog(logId: String): Result<Unit> {
        val path = "baby_health_logs/$logId"
        return try {
            requireUserId()
            db.collection("baby_health_logs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeEmergencyContacts(uid: String): Flow<List<com.example.data.model.EmergencyContact>> {
        val path = "family_emergency_contacts"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    com.example.data.model.EmergencyContact::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareByDescending<com.example.data.model.EmergencyContact> { it.primaryContact }
                        .thenBy { it.name }
                )
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addEmergencyContact(contact: com.example.data.model.EmergencyContact): Result<Unit> {
        val path = "family_emergency_contacts"
        return try {
            val uid = requireUserId()
            require(contact.name.trim().length in 1..100) { "Nama kontak darurat wajib diisi." }
            require(contact.phoneNumber.trim().length in 3..30) { "Nomor telepon kontak darurat wajib diisi." }
            val normalized = contact.copy(
                createdBy = uid,
                memberUids = (contact.memberUids + uid).distinct().take(10),
                name = contact.name.trim(),
                phoneNumber = contact.phoneNumber.trim().take(30),
                whatsappNumber = contact.whatsappNumber?.trim()?.take(30),
                addressOrNote = contact.addressOrNote?.trim()?.take(300)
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

    suspend fun deleteEmergencyContact(contactId: String): Result<Unit> {
        val path = "family_emergency_contacts/$contactId"
        return try {
            requireUserId()
            db.collection("family_emergency_contacts").document(contactId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
