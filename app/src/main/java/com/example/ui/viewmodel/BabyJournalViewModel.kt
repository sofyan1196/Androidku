package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.extractFirestoreRootError
import com.example.core.friendlyIndonesianError
import com.example.data.local.AlarmToneMode
import com.example.data.model.BabyGender
import com.example.data.model.BabyGrowth
import com.example.data.model.BabyHealthCategory
import com.example.data.model.BabyHealthLog
import com.example.data.model.BabyMilestone
import com.example.data.model.BabyProfile
import com.example.data.model.BabyVaccination
import com.example.data.model.EmergencyContact
import com.example.data.model.EmergencyContactCategory
import com.example.data.model.MilestoneCategory
import com.example.data.model.VaccineStatus
import com.example.data.repository.BabyJournalRepository
import com.example.data.repository.MediaHomeJournalRepository
import com.example.notifications.FamilyAlarmManager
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
    private val currentUserId: String,
    private val notificationRepo: MediaHomeJournalRepository? = null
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

    val healthLogsState: StateFlow<UiState<List<BabyHealthLog>>> =
        repository.observeHealthLogs(currentUserId)
            .map<List<BabyHealthLog>, UiState<List<BabyHealthLog>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("BabyJournalVM", "observeHealthLogs", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat catatan kesehatan Alshamira")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val emergencyContactsState: StateFlow<UiState<List<EmergencyContact>>> =
        repository.observeEmergencyContacts(currentUserId)
            .map<List<EmergencyContact>, UiState<List<EmergencyContact>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("BabyJournalVM", "observeEmergencyContacts", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat kontak darurat keluarga")))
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
            if (res.isSuccess) {
                notificationRepo?.sendFamilyNotification(
                    familyId = familyId,
                    recipientUids = memberUids,
                    title = "Tumbuh Kembang Alshamira 📏",
                    body = "BB ${weightKg} kg • TB ${heightCm} cm baru dicatat.",
                    moduleKey = "baby_journal"
                )
            }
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
        clinicName: String,
        context: Context? = null,
        toneMode: AlarmToneMode = AlarmToneMode.MUSICAL_ALARM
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
            if (res.isSuccess) {
                notificationRepo?.sendFamilyNotification(
                    familyId = familyId,
                    recipientUids = memberUids,
                    title = "Jadwal Vaksin Alshamira 💉",
                    body = "$vaccineName ($doseLabel) di ${clinicName.ifBlank { "Posyandu/Klinik" }}.",
                    moduleKey = "baby_journal"
                )
                if (context != null && scheduledAtMillis > System.currentTimeMillis()) {
                    val reminderTime = (scheduledAtMillis - 86_400_000L).coerceAtLeast(System.currentTimeMillis() + 60_000L)
                    FamilyAlarmManager.scheduleAlarmAt(
                        context = context,
                        alarmId = ("vac_$vaccineName$doseLabel").hashCode(),
                        triggerAtMillis = reminderTime,
                        title = "Pengingat Imunisasi Alshamira",
                        body = "Besok jadwal vaksin $vaccineName ($doseLabel) di ${clinicName.ifBlank { "Posyandu/Klinik" }}.",
                        toneMode = toneMode,
                        targetRoute = "baby_journal"
                    )
                }
            }
            _message.value = res.fold(
                onSuccess = { "Jadwal vaksinasi & pengingat ditambahkan." },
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

    fun applyIdaiVaccineTemplates(
        familyId: String,
        memberUids: List<String>,
        babyId: String,
        birthDateMillis: Long,
        existingVaccines: List<BabyVaccination>,
        context: Context,
        toneMode: AlarmToneMode
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val baseBirth = if (birthDateMillis > 0L) birthDateMillis else (now - 180L * 86_400_000L)
            val existingKeys = existingVaccines.map { "${it.vaccineName.lowercase()}_${it.doseLabel.lowercase()}" }.toSet()

            val templates = listOf(
                Triple("Hepatitis B (HB-0)", "Lahir", 0L),
                Triple("BCG & Polio Tetes 1", "Usia 1 Bulan", 30L),
                Triple("DPT-HB-Hib 1 & Polio 2", "Usia 2 Bulan", 60L),
                Triple("DPT-HB-Hib 2 & Polio 3", "Usia 3 Bulan", 90L),
                Triple("DPT-HB-Hib 3 & Polio 4 + IPV", "Usia 4 Bulan", 120L),
                Triple("PCV 2 & Rotavirus", "Usia 6 Bulan", 180L),
                Triple("Campak / MR", "Usia 9 Bulan", 270L),
                Triple("DPT-HB-Hib Lanjutan", "Usia 18 Bulan", 540L)
            )

            var addedCount = 0
            for ((name, dose, ageDays) in templates) {
                val key = "${name.lowercase()}_${dose.lowercase()}"
                if (key in existingKeys) continue
                val scheduledMillis = baseBirth + ageDays * 86_400_000L
                val isPast = scheduledMillis < (now - 7L * 86_400_000L)
                val res = repository.addVaccination(
                    BabyVaccination(
                        familyId = familyId,
                        createdBy = currentUserId,
                        memberUids = memberUids,
                        babyId = babyId,
                        vaccineName = name,
                        doseLabel = dose,
                        status = if (isPast) VaccineStatus.SELESAI.name else VaccineStatus.TERJADWAL.name,
                        scheduledAtMillis = scheduledMillis,
                        administeredAtMillis = if (isPast) scheduledMillis else null,
                        clinicName = "Posyandu / Dokter Anak"
                    )
                )
                if (res.isSuccess) {
                    addedCount++
                    if (!isPast && scheduledMillis > now) {
                        FamilyAlarmManager.scheduleAlarmAt(
                            context = context,
                            alarmId = key.hashCode(),
                            triggerAtMillis = (scheduledMillis - 86_400_000L).coerceAtLeast(now + 60_000L),
                            title = "Imunisasi Alshamira: $name",
                            body = "Jadwal $dose siap dicek di tab Vaksin.",
                            toneMode = toneMode
                        )
                    }
                }
            }
            _message.value = if (addedCount > 0) {
                "$addedCount jadwal imunisasi standar IDAI berhasil ditambahkan."
            } else {
                "Semua jadwal imunisasi standar sudah ada di daftar."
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
            if (res.isSuccess) {
                notificationRepo?.sendFamilyNotification(
                    familyId = familyId,
                    recipientUids = memberUids,
                    title = "Milestone Baru Alshamira 🌟",
                    body = title.take(120),
                    moduleKey = "baby_journal"
                )
            }
            _message.value = res.fold(
                onSuccess = { "Milestone baru tercatat." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan milestone.") }
            )
        }
    }

    fun applyMilestoneTemplates(
        familyId: String,
        memberUids: List<String>,
        babyId: String,
        existingMilestones: List<BabyMilestone>
    ) {
        viewModelScope.launch {
            val existingTitles = existingMilestones.map { it.title.lowercase() }.toSet()
            val templates = listOf(
                Triple("Senyum Sosial Pertama", MilestoneCategory.SOSIAL, "Alshamira tersenyum manis saat diajak bicara Bunda & Ayah."),
                Triple("Mengangkat Kepala Tegak", MilestoneCategory.MOTORIK, "Leher Alshamira semakin kuat saat tummy time."),
                Triple("Tengkurap Mandiri", MilestoneCategory.MOTORIK, "Berhasil berguling dan tengkurap sendiri dengan ceria."),
                Triple("Mengoceh Ceria (Babbling)", MilestoneCategory.BAHASA, "Mulai berceloteh 'mama/papa/baba' penuh semangat."),
                Triple("Duduk Mandiri & MPASI Pertama", MilestoneCategory.MOTORIK, "Duduk tegak di kursi makan saat menyantap MPASI."),
                Triple("Mengenali Wajah Ayah & Bunda", MilestoneCategory.KOGNITIF, "Langsung antusias dan tertawa saat mendengar suara Ayah pulang.")
            )
            var added = 0
            for ((title, cat, story) in templates) {
                if (title.lowercase() in existingTitles) continue
                val res = repository.addMilestone(
                    BabyMilestone(
                        familyId = familyId,
                        createdBy = currentUserId,
                        memberUids = memberUids,
                        babyId = babyId,
                        title = title,
                        category = cat.name,
                        achievedAtMillis = System.currentTimeMillis(),
                        story = story
                    )
                )
                if (res.isSuccess) added++
            }
            _message.value = if (added > 0) {
                "$added template milestone Alshamira ditambahkan."
            } else {
                "Semua template milestone sudah tersedia."
            }
        }
    }

    fun addHealthLog(
        familyId: String,
        memberUids: List<String>,
        babyId: String,
        category: BabyHealthCategory,
        title: String,
        valueLabel: String,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.addHealthLog(
                BabyHealthLog(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    babyId = babyId,
                    category = category.name,
                    title = title,
                    valueLabel = valueLabel.takeIf { it.isNotBlank() },
                    notes = notes.takeIf { it.isNotBlank() },
                    loggedAtMillis = System.currentTimeMillis()
                )
            )
            if (res.isSuccess) {
                val detail = valueLabel.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                notificationRepo?.sendFamilyNotification(
                    familyId = familyId,
                    recipientUids = memberUids,
                    title = "Catatan Kesehatan Alshamira 🩺",
                    body = "$title$detail baru dicatat.",
                    moduleKey = "baby_journal"
                )
            }
            _message.value = res.fold(
                onSuccess = { "Catatan kesehatan Alshamira tersimpan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan catatan kesehatan.") }
            )
        }
    }

    fun deleteHealthLog(logId: String) {
        viewModelScope.launch {
            val res = repository.deleteHealthLog(logId)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal menghapus catatan kesehatan.")
            }
        }
    }

    fun addEmergencyContact(
        familyId: String,
        memberUids: List<String>,
        name: String,
        roleCategory: EmergencyContactCategory,
        phoneNumber: String,
        whatsappNumber: String,
        addressOrNote: String,
        primaryContact: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.addEmergencyContact(
                EmergencyContact(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    name = name,
                    roleCategory = roleCategory.name,
                    phoneNumber = phoneNumber,
                    whatsappNumber = whatsappNumber.takeIf { it.isNotBlank() },
                    addressOrNote = addressOrNote.takeIf { it.isNotBlank() },
                    primaryContact = primaryContact
                )
            )
            _message.value = res.fold(
                onSuccess = { "Kontak darurat keluarga berhasil disimpan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan kontak darurat.") }
            )
        }
    }

    fun deleteEmergencyContact(contactId: String) {
        viewModelScope.launch {
            val res = repository.deleteEmergencyContact(contactId)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal menghapus kontak darurat.")
            }
        }
    }

    fun applyEmergencyContactTemplates(
        familyId: String,
        memberUids: List<String>,
        existingContacts: List<EmergencyContact>
    ) {
        viewModelScope.launch {
            val existingNames = existingContacts.map { it.name.lowercase() }.toSet()
            val templates = listOf(
                EmergencyContact(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    name = "Layanan Ambulans & Gawat Darurat Nasional",
                    roleCategory = EmergencyContactCategory.AMBULANS.name,
                    phoneNumber = "119",
                    addressOrNote = "PSC 119 Kemenkes (Bebas Pulsa 24 Jam)",
                    primaryContact = true
                ),
                EmergencyContact(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    name = "Dokter Anak Alshamira (Isi Nomor)",
                    roleCategory = EmergencyContactCategory.DOKTER_ANAK.name,
                    phoneNumber = "081200000000",
                    whatsappNumber = "6281200000000",
                    addressOrNote = "Poli Anak RSIA / Klinik Favorit",
                    primaryContact = true
                ),
                EmergencyContact(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    name = "Bidan / Posyandu Terdekat",
                    roleCategory = EmergencyContactCategory.BIDAN.name,
                    phoneNumber = "081300000000",
                    whatsappNumber = "6281300000000",
                    addressOrNote = "Jadwal imunisasi & konsultasi bulanan",
                    primaryContact = false
                )
            )
            var added = 0
            for (c in templates) {
                if (c.name.lowercase() in existingNames) continue
                if (repository.addEmergencyContact(c).isSuccess) added++
            }
            _message.value = if (added > 0) {
                "$added template kontak darurat ditambahkan. Silakan sesuaikan nomor dokter Anda."
            } else {
                "Template kontak darurat sudah tersedia."
            }
        }
    }
}
