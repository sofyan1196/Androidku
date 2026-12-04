package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.TimeCapsulePdfExporter
import com.example.core.UiState
import com.example.core.extractFirestoreRootError
import com.example.core.friendlyIndonesianError
import com.example.data.local.AlarmToneMode
import com.example.data.model.AlshamiraTimeCapsule
import com.example.data.model.BabyVoiceCategory
import com.example.data.model.BabyVoiceMemory
import com.example.data.model.CapsuleSealMode
import com.example.data.model.CapsuleSlideKind
import com.example.data.model.DriveFolderKey
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.model.TimeCapsuleSlide
import com.example.data.remote.DriveBackendClient
import com.example.data.repository.MediaHomeJournalRepository
import com.example.data.repository.TimeCapsuleAndVoiceRepository
import com.example.notifications.FamilyAlarmManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class DraftCapsuleSlide(
    val localId: String = UUID.randomUUID().toString(),
    val kind: CapsuleSlideKind,
    val captionText: String,
    val uri: Uri? = null,
    val localAudioFile: File? = null,
    val fileName: String? = null,
    val mimeType: String? = null,
    val durationSec: Int? = null
)

class TimeCapsuleAndVoiceViewModel(
    private val repository: TimeCapsuleAndVoiceRepository,
    private val driveBackend: DriveBackendClient,
    private val currentUserId: String,
    private val notificationRepo: MediaHomeJournalRepository? = null
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _progressLabel = MutableStateFlow<String?>(null)
    val progressLabel: StateFlow<String?> = _progressLabel.asStateFlow()

    val timeCapsulesState: StateFlow<UiState<List<AlshamiraTimeCapsule>>> =
        repository.observeTimeCapsules(currentUserId)
            .map<List<AlshamiraTimeCapsule>, UiState<List<AlshamiraTimeCapsule>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("CapsuleVoiceVM", "observeTimeCapsules", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat kapsul waktu Alshamira")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val capsuleSlidesState: StateFlow<UiState<List<TimeCapsuleSlide>>> =
        repository.observeCapsuleSlides(currentUserId)
            .map<List<TimeCapsuleSlide>, UiState<List<TimeCapsuleSlide>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("CapsuleVoiceVM", "observeCapsuleSlides", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat slide kapsul waktu")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val voiceMemoriesState: StateFlow<UiState<List<BabyVoiceMemory>>> =
        repository.observeBabyVoiceMemories(currentUserId)
            .map<List<BabyVoiceMemory>, UiState<List<BabyVoiceMemory>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("CapsuleVoiceVM", "observeBabyVoiceMemories", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat rekaman suara Alshamira")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun clearMessage() {
        _message.value = null
    }

    fun createCapsuleWithSlides(
        context: Context,
        family: Family,
        member: FamilyMember,
        title: String,
        openingMessage: String,
        closingPrayer: String,
        unlockAtMillis: Long,
        targetAgeLabel: String,
        sealMode: CapsuleSealMode,
        bgmAudioFile: File?,
        draftSlides: List<DraftCapsuleSlide>,
        onSuccess: () -> Unit,
        onRequiresDrive: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _progressLabel.value = "Menyiapkan kapsul kenangan..."
            try {
                val driveReady = family.driveConnected && driveBackend.isConfigured()

                var bgmDriveId: String? = null
                var bgmInline: String? = null
                if (bgmAudioFile != null && bgmAudioFile.exists()) {
                    _progressLabel.value = "Menyimpan musik / narasi latar..."
                    val bytes = withContext(Dispatchers.IO) { bgmAudioFile.readBytes() }
                    if (bytes.size <= 230_000) {
                        bgmInline = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    }
                    if (driveReady) {
                        val up = uploadFileToDrive(
                            family = family,
                            folderKey = DriveFolderKey.BABY_ALSHAMIRA,
                            file = bgmAudioFile,
                            fileName = "capsule_bgm_${System.currentTimeMillis()}.m4a",
                            mimeType = "audio/mp4",
                            caption = "Latar suara kapsul $title"
                        )
                        bgmDriveId = up.getOrNull()
                    }
                }

                val preparedSlides = mutableListOf<TimeCapsuleSlide>()
                for ((idx, draft) in draftSlides.withIndex()) {
                    _progressLabel.value = "Memproses slide ${idx + 1}/${draftSlides.size}..."
                    val prepared = prepareSlide(context, family, draft, idx, driveReady)
                    if (prepared.isFailure) {
                        val msg = prepared.exceptionOrNull()?.message ?: "Gagal menyiapkan slide media."
                        if (msg.contains("Google Drive", ignoreCase = true) && !driveReady) {
                            onRequiresDrive(msg)
                        } else {
                            _message.value = msg
                        }
                        return@launch
                    }
                    preparedSlides += prepared.getOrThrow()
                }

                _progressLabel.value = "Menyegel kapsul ke Cloud..."
                val roleLabel = member.relationLabel?.takeIf { it.isNotBlank() }
                    ?: if (member.isAdmin) "Ayah" else "Bunda"
                val capsule = AlshamiraTimeCapsule(
                    familyId = family.id,
                    createdBy = currentUserId,
                    memberUids = family.memberUids,
                    authorName = member.displayName,
                    authorRole = roleLabel,
                    title = title,
                    openingMessage = openingMessage,
                    closingPrayer = closingPrayer.takeIf { it.isNotBlank() },
                    unlockAtMillis = unlockAtMillis,
                    targetAgeLabel = targetAgeLabel,
                    sealMode = sealMode.name,
                    openedByParents = false,
                    slideCount = preparedSlides.size,
                    bgmDriveFileId = bgmDriveId,
                    bgmInlineMediaData = bgmInline,
                    bgmMimeType = if (bgmDriveId != null || bgmInline != null) "audio/mp4" else null
                )

                val res = repository.createTimeCapsuleWithSlides(capsule, preparedSlides)
                res.fold(
                    onSuccess = {
                        notificationRepo?.sendFamilyNotification(
                            familyId = family.id,
                            recipientUids = family.memberUids,
                            title = "Kapsul Waktu Baru Alshamira 🎁",
                            body = "${member.displayName} menyegel \"$title\" (buka $targetAgeLabel).",
                            moduleKey = "time_capsule",
                            senderName = member.displayName
                        )
                        if (unlockAtMillis > System.currentTimeMillis()) {
                            FamilyAlarmManager.scheduleAlarmAt(
                                context = context,
                                alarmId = ("cap_${title}_${unlockAtMillis}").hashCode(),
                                triggerAtMillis = unlockAtMillis,
                                title = "Kapsul Waktu Alshamira Terbuka ✨",
                                body = "Surat \"$title\" siap dibuka bersama Bunda & Ayah!",
                                toneMode = AlarmToneMode.GENTLE_CHIME,
                                targetRoute = "time_capsule"
                            )
                        }
                        _message.value = "Kapsul waktu berhasil disegel & tersimpan permanen di Cloud!"
                        onSuccess()
                    },
                    onFailure = {
                        _message.value = friendlyIndonesianError(it, "Gagal menyegel kapsul waktu.")
                    }
                )
            } finally {
                bgmAudioFile?.delete()
                draftSlides.forEach { it.localAudioFile?.delete() }
                _isBusy.value = false
                _progressLabel.value = null
            }
        }
    }

    fun appendSlideToCapsule(
        context: Context,
        family: Family,
        capsule: AlshamiraTimeCapsule,
        currentSlideCount: Int,
        draft: DraftCapsuleSlide,
        onSuccess: () -> Unit,
        onRequiresDrive: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _progressLabel.value = "Menambahkan slide ke kapsul..."
            try {
                val driveReady = family.driveConnected && driveBackend.isConfigured()
                val prepared = prepareSlide(context, family, draft, currentSlideCount, driveReady)
                if (prepared.isFailure) {
                    val msg = prepared.exceptionOrNull()?.message ?: "Gagal menyiapkan media slide."
                    if (msg.contains("Google Drive", ignoreCase = true) && !driveReady) {
                        onRequiresDrive(msg)
                    } else {
                        _message.value = msg
                    }
                    return@launch
                }
                val res = repository.appendSlideToCapsule(
                    capsuleId = capsule.id,
                    slide = prepared.getOrThrow(),
                    newSlideCount = currentSlideCount + 1
                )
                res.fold(
                    onSuccess = {
                        _message.value = "Slide kenangan berhasil ditambahkan ke kapsul."
                        onSuccess()
                    },
                    onFailure = {
                        _message.value = friendlyIndonesianError(it, "Gagal menambahkan slide kapsul.")
                    }
                )
            } finally {
                draft.localAudioFile?.delete()
                _isBusy.value = false
                _progressLabel.value = null
            }
        }
    }

    fun markCapsuleOpened(capsule: AlshamiraTimeCapsule) {
        if (capsule.openedByParents) return
        viewModelScope.launch {
            repository.markCapsuleOpened(capsule.id)
        }
    }

    fun deleteTimeCapsule(capsule: AlshamiraTimeCapsule, slides: List<TimeCapsuleSlide>) {
        viewModelScope.launch {
            val res = repository.deleteTimeCapsule(capsule.id, slides)
            _message.value = res.fold(
                onSuccess = { "Kapsul waktu dihapus." },
                onFailure = { friendlyIndonesianError(it, "Gagal menghapus kapsul waktu.") }
            )
        }
    }

    fun exportCapsulePdf(context: Context, capsule: AlshamiraTimeCapsule, slides: List<TimeCapsuleSlide>) {
        viewModelScope.launch {
            _isBusy.value = true
            _progressLabel.value = "Menyusun arsip PDF kapsul..."
            try {
                val file = withContext(Dispatchers.IO) {
                    TimeCapsulePdfExporter.generateCapsulePdf(context, capsule, slides)
                }
                TimeCapsulePdfExporter.sharePdf(context, file)
            } catch (e: Exception) {
                _message.value = "Gagal membuat PDF kapsul: ${e.localizedMessage ?: "Terjadi kesalahan"}"
            } finally {
                _isBusy.value = false
                _progressLabel.value = null
            }
        }
    }

    fun saveBabyVoiceMemory(
        family: Family,
        member: FamilyMember,
        babyId: String,
        audioFile: File,
        durationSec: Int,
        title: String,
        category: BabyVoiceCategory,
        favorite: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _progressLabel.value = "Menyimpan suara lucu Alshamira..."
            try {
                val bytes = withContext(Dispatchers.IO) { audioFile.readBytes() }
                val inlineData = if (bytes.size <= 240_000) {
                    Base64.encodeToString(bytes, Base64.NO_WRAP)
                } else null

                var driveId: String? = null
                if (family.driveConnected && driveBackend.isConfigured()) {
                    driveId = uploadFileToDrive(
                        family = family,
                        folderKey = DriveFolderKey.BABY_ALSHAMIRA,
                        file = audioFile,
                        fileName = "alshamira_voice_${System.currentTimeMillis()}.m4a",
                        mimeType = "audio/mp4",
                        caption = title
                    ).getOrNull()
                }

                if (inlineData == null && driveId == null) {
                    _message.value = "Rekaman suara terlalu panjang untuk disimpan tanpa Google Drive. Coba rekam maksimal 45 detik."
                    return@launch
                }

                val memory = BabyVoiceMemory(
                    familyId = family.id,
                    createdBy = currentUserId,
                    memberUids = family.memberUids,
                    babyId = babyId,
                    recordedByName = member.displayName,
                    title = title,
                    category = category.name,
                    durationSec = durationSec.coerceIn(1, 120),
                    mediaDriveFileId = driveId,
                    inlineMediaData = inlineData,
                    mimeType = "audio/mp4",
                    favorite = favorite,
                    recordedAtMillis = System.currentTimeMillis()
                )
                val res = repository.addBabyVoiceMemory(memory)
                res.fold(
                    onSuccess = {
                        notificationRepo?.sendFamilyNotification(
                            familyId = family.id,
                            recipientUids = family.memberUids,
                            title = "Rekaman Suara Alshamira Baru 🎙️",
                            body = "${member.displayName} mengabadikan \"$title\".",
                            moduleKey = "baby_journal",
                            senderName = member.displayName
                        )
                        _message.value = "Rekaman suara Alshamira tersimpan di Cloud!"
                        onSuccess()
                    },
                    onFailure = {
                        _message.value = friendlyIndonesianError(it, "Gagal menyimpan rekaman suara.")
                    }
                )
            } finally {
                audioFile.delete()
                _isBusy.value = false
                _progressLabel.value = null
            }
        }
    }

    fun toggleVoiceFavorite(voice: BabyVoiceMemory) {
        viewModelScope.launch {
            val res = repository.toggleVoiceFavorite(voice.id, voice.favorite)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal memperbarui favorit.")
            }
        }
    }

    fun deleteVoiceMemory(voice: BabyVoiceMemory) {
        viewModelScope.launch {
            val res = repository.deleteBabyVoiceMemory(voice.id)
            _message.value = res.fold(
                onSuccess = { "Rekaman suara dihapus." },
                onFailure = { friendlyIndonesianError(it, "Gagal menghapus rekaman suara.") }
            )
        }
    }

    suspend fun resolveSlideMediaFile(
        context: Context,
        familyId: String,
        slide: TimeCapsuleSlide
    ): File? = withContext(Dispatchers.IO) {
        val ext = when (slide.mediaKind) {
            CapsuleSlideKind.VIDEO.name -> "mp4"
            CapsuleSlideKind.VOICE.name -> "m4a"
            CapsuleSlideKind.DOCUMENT.name -> guessExtension(slide.fileName, slide.mimeType, "pdf")
            else -> "jpg"
        }
        resolveCachedMedia(
            context = context,
            familyId = familyId,
            cacheName = "slide_${slide.id}.$ext",
            inlineData = slide.inlineMediaData,
            driveFileId = slide.mediaDriveFileId
        )
    }

    suspend fun resolveBgmFile(
        context: Context,
        familyId: String,
        capsule: AlshamiraTimeCapsule
    ): File? = withContext(Dispatchers.IO) {
        if (capsule.bgmInlineMediaData.isNullOrBlank() && capsule.bgmDriveFileId.isNullOrBlank()) return@withContext null
        resolveCachedMedia(
            context = context,
            familyId = familyId,
            cacheName = "capsule_bgm_${capsule.id}.m4a",
            inlineData = capsule.bgmInlineMediaData,
            driveFileId = capsule.bgmDriveFileId
        )
    }

    suspend fun resolveVoiceMemoryFile(
        context: Context,
        familyId: String,
        voice: BabyVoiceMemory
    ): File? = withContext(Dispatchers.IO) {
        resolveCachedMedia(
            context = context,
            familyId = familyId,
            cacheName = "baby_voice_${voice.id}.m4a",
            inlineData = voice.inlineMediaData,
            driveFileId = voice.mediaDriveFileId
        )
    }

    private suspend fun resolveCachedMedia(
        context: Context,
        familyId: String,
        cacheName: String,
        inlineData: String?,
        driveFileId: String?
    ): File? {
        val dir = File(context.cacheDir, "capsule_media").apply { mkdirs() }
        val local = File(dir, cacheName)
        if (local.exists() && local.length() > 0L) return local
        if (!inlineData.isNullOrBlank()) {
            val decoded = runCatching { Base64.decode(inlineData, Base64.DEFAULT) }.getOrNull()
            if (decoded != null && decoded.isNotEmpty()) {
                local.writeBytes(decoded)
                return local
            }
        }
        if (!driveFileId.isNullOrBlank() && driveBackend.isConfigured()) {
            val dl = driveBackend.downloadMediaToCache(local, familyId, driveFileId)
            if (dl.isSuccess) return dl.getOrNull()
        }
        return null
    }

    private suspend fun prepareSlide(
        context: Context,
        family: Family,
        draft: DraftCapsuleSlide,
        slideIndex: Int,
        driveReady: Boolean
    ): Result<TimeCapsuleSlide> = withContext(Dispatchers.IO) {
        runCatching {
            when (draft.kind) {
                CapsuleSlideKind.TEXT -> TimeCapsuleSlide(
                    familyId = family.id,
                    createdBy = currentUserId,
                    memberUids = family.memberUids,
                    slideIndex = slideIndex,
                    mediaKind = CapsuleSlideKind.TEXT.name,
                    captionText = draft.captionText.ifBlank { "Kenangan kecil untuk Alshamira 💕" }
                )

                CapsuleSlideKind.PHOTO -> {
                    val uri = draft.uri ?: throw IllegalStateException("Pilih foto terlebih dahulu.")
                    val compressed = compressImageForSlide(context, uri)
                        ?: throw IllegalStateException("Foto tidak dapat diproses.")
                    val inlineBase64 = Base64.encodeToString(compressed.inlineBytes, Base64.NO_WRAP)
                    var driveId: String? = null
                    if (driveReady) {
                        val temp = File.createTempFile("cap_img_", ".jpg", context.cacheDir)
                        try {
                            temp.writeBytes(compressed.uploadBytes)
                            driveId = uploadFileToDrive(
                                family = family,
                                folderKey = DriveFolderKey.BABY_ALSHAMIRA,
                                file = temp,
                                fileName = draft.fileName ?: "capsule_photo_${System.currentTimeMillis()}.jpg",
                                mimeType = "image/jpeg",
                                caption = draft.captionText
                            ).getOrNull()
                        } finally {
                            temp.delete()
                        }
                    }
                    TimeCapsuleSlide(
                        familyId = family.id,
                        createdBy = currentUserId,
                        memberUids = family.memberUids,
                        slideIndex = slideIndex,
                        mediaKind = CapsuleSlideKind.PHOTO.name,
                        captionText = draft.captionText,
                        fileName = draft.fileName ?: "foto_kenangan.jpg",
                        mimeType = "image/jpeg",
                        mediaDriveFileId = driveId,
                        inlineMediaData = inlineBase64
                    )
                }

                CapsuleSlideKind.VOICE -> {
                    val audio = draft.localAudioFile ?: throw IllegalStateException("Rekam suara terlebih dahulu.")
                    val bytes = audio.readBytes()
                    val inlineBase64 = if (bytes.size <= 240_000) {
                        Base64.encodeToString(bytes, Base64.NO_WRAP)
                    } else null
                    var driveId: String? = null
                    if (driveReady) {
                        driveId = uploadFileToDrive(
                            family = family,
                            folderKey = DriveFolderKey.BABY_ALSHAMIRA,
                            file = audio,
                            fileName = draft.fileName ?: "capsule_voice_${System.currentTimeMillis()}.m4a",
                            mimeType = "audio/mp4",
                            caption = draft.captionText
                        ).getOrNull()
                    }
                    if (inlineBase64 == null && driveId == null) {
                        throw IllegalStateException("Rekaman suara terlalu panjang tanpa Google Drive. Maksimal ~45 detik atau hubungkan Google Drive.")
                    }
                    TimeCapsuleSlide(
                        familyId = family.id,
                        createdBy = currentUserId,
                        memberUids = family.memberUids,
                        slideIndex = slideIndex,
                        mediaKind = CapsuleSlideKind.VOICE.name,
                        captionText = draft.captionText,
                        fileName = draft.fileName ?: "rekaman_suara.m4a",
                        mimeType = "audio/mp4",
                        durationSec = draft.durationSec ?: 1,
                        mediaDriveFileId = driveId,
                        inlineMediaData = inlineBase64
                    )
                }

                CapsuleSlideKind.VIDEO -> {
                    val uri = draft.uri ?: throw IllegalStateException("Pilih video terlebih dahulu.")
                    if (!driveReady) {
                        throw IllegalStateException(
                            "Video kenangan berukuran besar perlu Google Drive keluarga agar tersimpan permanen. Silakan hubungkan Google Drive di Pengaturan."
                        )
                    }
                    val meta = inspectUriMeta(context, uri, "video_alshamira.mp4", "video/mp4")
                    val driveId = uploadUriToDrive(
                        context = context,
                        family = family,
                        folderKey = DriveFolderKey.BABY_ALSHAMIRA,
                        uri = uri,
                        fileName = meta.name,
                        mimeType = meta.mime,
                        caption = draft.captionText
                    ).getOrThrow()
                    TimeCapsuleSlide(
                        familyId = family.id,
                        createdBy = currentUserId,
                        memberUids = family.memberUids,
                        slideIndex = slideIndex,
                        mediaKind = CapsuleSlideKind.VIDEO.name,
                        captionText = draft.captionText,
                        fileName = meta.name,
                        mimeType = meta.mime,
                        mediaDriveFileId = driveId
                    )
                }

                CapsuleSlideKind.DOCUMENT -> {
                    val uri = draft.uri ?: throw IllegalStateException("Pilih dokumen terlebih dahulu.")
                    val meta = inspectUriMeta(context, uri, "dokumen_kenangan.pdf", "application/pdf")
                    val smallBytes = if (meta.sizeBytes in 1L..220_000L) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    } else null

                    val inlineBase64 = if (smallBytes != null && smallBytes.size <= 220_000) {
                        Base64.encodeToString(smallBytes, Base64.NO_WRAP)
                    } else null

                    var driveId: String? = null
                    if (driveReady) {
                        driveId = uploadUriToDrive(
                            context = context,
                            family = family,
                            folderKey = DriveFolderKey.DOCUMENTS,
                            uri = uri,
                            fileName = meta.name,
                            mimeType = meta.mime,
                            caption = draft.captionText
                        ).getOrNull()
                    }
                    if (inlineBase64 == null && driveId == null) {
                        throw IllegalStateException(
                            "Dokumen ini melebihi 220 KB dan memerlukan Google Drive terhubung agar tersimpan permanen."
                        )
                    }
                    TimeCapsuleSlide(
                        familyId = family.id,
                        createdBy = currentUserId,
                        memberUids = family.memberUids,
                        slideIndex = slideIndex,
                        mediaKind = CapsuleSlideKind.DOCUMENT.name,
                        captionText = draft.captionText,
                        fileName = meta.name,
                        mimeType = meta.mime,
                        mediaDriveFileId = driveId,
                        inlineMediaData = inlineBase64
                    )
                }
            }
        }
    }

    private suspend fun uploadFileToDrive(
        family: Family,
        folderKey: DriveFolderKey,
        file: File,
        fileName: String,
        mimeType: String,
        caption: String
    ): Result<String> {
        val folderId = family.driveFolderIds?.get(folderKey.ruleKey)
            ?: family.driveFolderIds?.get(folderKey.folderName)
        return driveBackend.uploadMedia(
            familyId = family.id,
            folderKey = folderKey.ruleKey,
            driveFolderId = folderId,
            caption = caption,
            fileName = fileName,
            mimeType = mimeType,
            contentLength = file.length(),
            openStream = { file.inputStream() },
            onProgress = {}
        ).map { it.driveFileId }
    }

    private suspend fun uploadUriToDrive(
        context: Context,
        family: Family,
        folderKey: DriveFolderKey,
        uri: Uri,
        fileName: String,
        mimeType: String,
        caption: String
    ): Result<String> {
        val folderId = family.driveFolderIds?.get(folderKey.ruleKey)
            ?: family.driveFolderIds?.get(folderKey.folderName)
        val temp = File.createTempFile("cap_up_", "_upload", context.cacheDir)
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            } ?: return Result.failure(IllegalStateException("Berkas tidak dapat dibaca dari perangkat."))
            driveBackend.uploadMedia(
                familyId = family.id,
                folderKey = folderKey.ruleKey,
                driveFolderId = folderId,
                caption = caption,
                fileName = fileName,
                mimeType = mimeType,
                contentLength = temp.length(),
                openStream = { temp.inputStream() },
                onProgress = {}
            ).map { it.driveFileId }
        } finally {
            temp.delete()
        }
    }

    private data class CompressedPair(val uploadBytes: ByteArray, val inlineBytes: ByteArray)
    private data class UriMeta(val name: String, val mime: String, val sizeBytes: Long)

    private fun inspectUriMeta(context: Context, uri: Uri, fallbackName: String, fallbackMime: String): UriMeta {
        var name = fallbackName
        var size = -1L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx)?.take(150) ?: fallbackName
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        val mime = context.contentResolver.getType(uri) ?: fallbackMime
        return UriMeta(name = name, mime = mime, sizeBytes = size)
    }

    private fun compressImageForSlide(context: Context, uri: Uri): CompressedPair? {
        return runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return null
            val maxDim = 1080
            val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat())
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            val resized = if (scale < 1f) Bitmap.createScaledBitmap(decoded, w, h, true) else decoded

            val hdOut = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 82, hdOut)
            val hdBytes = hdOut.toByteArray()

            val inlineOut = ByteArrayOutputStream()
            var q = 72
            resized.compress(Bitmap.CompressFormat.JPEG, q, inlineOut)
            while (inlineOut.size() > 210_000 && q > 28) {
                inlineOut.reset()
                q -= 12
                resized.compress(Bitmap.CompressFormat.JPEG, q, inlineOut)
            }
            CompressedPair(uploadBytes = hdBytes, inlineBytes = inlineOut.toByteArray())
        }.getOrNull()
    }

    private fun guessExtension(fileName: String?, mimeType: String?, fallback: String): String {
        val extFromName = fileName?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.length in 2..5 }
        if (extFromName != null) return extFromName
        return when {
            mimeType?.contains("pdf") == true -> "pdf"
            mimeType?.contains("image") == true -> "jpg"
            mimeType?.contains("video") == true -> "mp4"
            mimeType?.contains("audio") == true -> "m4a"
            else -> fallback
        }
    }
}
