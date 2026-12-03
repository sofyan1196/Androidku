package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.extractFirestoreRootError
import com.example.core.friendlyIndonesianError
import com.example.data.model.BabyGender
import com.example.data.model.BabyGrowth
import com.example.data.model.BabyMilestone
import com.example.data.model.BabyProfile
import com.example.data.model.BabyVaccination
import com.example.data.model.MilestoneCategory
import com.example.data.model.VaccineStatus
import com.example.data.repository.BabyJournalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BabyJournalViewModel(
    private val repository: BabyJournalRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val profilesState: StateFlow<UiState<List<BabyProfile>>> =
        repository.observeBabyProfiles(currentUserId)
            .map<List<BabyProfile>, UiState<List<BabyProfile>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("BabyJournalVM", "observeBabyProfiles", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat profil Alshamira")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val growthState: StateFlow<UiState<List<BabyGrowth>>> =
        repository.observeGrowth(currentUserId)
            .map<List<BabyGrowth>, UiState<List<BabyGrowth>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("BabyJournalVM", "observeGrowth", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat data tumbuh kembang")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val vaccinationsState: StateFlow<UiState<List<BabyVaccination>>> =
        repository.observeVaccinations(currentUserId)
            .map<List<BabyVaccination>, UiState<List<BabyVaccination>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("BabyJournalVM", "observeVaccinations", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat jadwal vaksinasi")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val milestonesState: StateFlow<UiState<List<BabyMilestone>>> =
        repository.observeMilestones(currentUserId)
            .map<List<BabyMilestone>, UiState<List<BabyMilestone>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("BabyJournalVM", "observeMilestones", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat catatan milestone")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun clearMessage() {
        _message.value = null
    }

    fun saveAlshamiraProfile(
        existingId: String,
        familyId: String,
        memberUids: List<String>,
        fullName: String,
        nickname: String,
        birthDateMillis: Long,
        bloodType: String,
        birthWeightKg: Double?,
        birthHeightCm: Double?,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.saveBabyProfile(
                BabyProfile(
                    id = existingId,
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    fullName = fullName.ifBlank { "Alshamira" },
                    nickname = nickname.ifBlank { "Shamira" },
                    birthDateMillis = birthDateMillis,
                    gender = BabyGender.PEREMPUAN.name,
                    bloodType = bloodType,
                    birthWeightKg = birthWeightKg,
                    birthHeightCm = birthHeightCm,
                    notes = notes
                )
            )
            _message.value = res.fold(
                onSuccess = { "Profil Alshamira berhasil disimpan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan profil anak.") }
            )
        }
    }

    fun addGrowth(
        familyId: String,
        memberUids: List<String>,
        babyId: String,
        weightKg: Double,
        heightCm: Double,
        headCm: Double,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addGrowth(
                BabyGrowth(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    babyId = babyId,
                    measuredAtMillis = System.currentTimeMillis(),
                    weightKg = weightKg,
                    heightCm = heightCm,
                    headCircumferenceCm = headCm,
                    notes = notes
                )
            )
            _message.value = res.fold(
                onSuccess = { "Catatan tumbuh kembang disimpan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan tumbuh kembang.") }
            )
        }
    }

    fun addVaccination(
        familyId: String,
        memberUids: List<String>,
        babyId: String,
        vaccineName: String,
        doseLabel: String,
        scheduledAtMillis: Long,
        clinicName: String
    ) {
        viewModelScope.launch {
            val res = repository.addVaccination(
                BabyVaccination(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    babyId = babyId,
                    vaccineName = vaccineName,
                    doseLabel = doseLabel,
                    status = VaccineStatus.TERJADWAL.name,
                    scheduledAtMillis = scheduledAtMillis,
                    clinicName = clinicName
                )
            )
            _message.value = res.fold(
                onSuccess = { "Jadwal vaksinasi ditambahkan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menambahkan vaksinasi.") }
            )
        }
    }

    fun toggleVaccination(vaccine: BabyVaccination) {
        viewModelScope.launch {
            val done = vaccine.status == VaccineStatus.SELESAI.name
            val res = repository.toggleVaccinationDone(vaccine.id, done)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal memperbarui vaksinasi.")
            }
        }
    }

    fun addMilestone(
        familyId: String,
        memberUids: List<String>,
        babyId: String,
        title: String,
        category: MilestoneCategory,
        story: String
    ) {
        viewModelScope.launch {
            val res = repository.addMilestone(
                BabyMilestone(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    babyId = babyId,
                    title = title,
                    category = category.name,
                    achievedAtMillis = System.currentTimeMillis(),
                    story = story
                )
            )
            _message.value = res.fold(
                onSuccess = { "Milestone baru tercatat." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan milestone.") }
            )
        }
    }
}
