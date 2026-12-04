package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.extractFirestoreRootError
import com.example.core.friendlyIndonesianError
import com.example.data.local.PendingUploadDao
import com.example.data.local.PendingUploadEntity
import com.example.data.model.Family
import com.example.data.model.FamilyInvite
import com.example.data.model.FamilyMember
import com.example.data.remote.DriveBackendClient
import com.example.data.remote.DriveStatusResponse
import com.example.data.repository.AuthFamilyRepository
import com.example.data.repository.MediaHomeJournalRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DriveStorageUiState(
    val isLoading: Boolean = false,
    val backendConfigured: Boolean = false,
    val remoteStatus: DriveStatusResponse? = null,
    val lastAuthUrl: String? = null,
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class FamilyShellViewModel(
    private val authFamilyRepo: AuthFamilyRepository,
    private val mediaHomeRepo: MediaHomeJournalRepository,
    private val pendingUploadDao: PendingUploadDao,
    private val driveBackend: DriveBackendClient,
    private val currentUserId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _driveState = MutableStateFlow(
        DriveStorageUiState(backendConfigured = driveBackend.isConfigured())
    )
    val driveState: StateFlow<DriveStorageUiState> = _driveState.asStateFlow()

    private val _fcmTokenReady = MutableStateFlow(false)
    val fcmTokenReady: StateFlow<Boolean> = _fcmTokenReady.asStateFlow()

    val membershipState: StateFlow<UiState<FamilyMember?>> =
        authFamilyRepo.observeMyMembership(currentUserId)
            .map<FamilyMember?, UiState<FamilyMember?>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("FamilyShellVM", "Error observing membership", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat keanggotaan keluarga")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeFamily: StateFlow<Family?> =
        membershipState.flatMapLatest { state ->
            val member = (state as? UiState.Success)?.data
            if (member == null || member.familyId.isBlank()) flowOf(null)
            else authFamilyRepo.observeFamily(member.familyId, currentUserId)
                .catch { emit(null) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val familyMembers: StateFlow<List<FamilyMember>> =
        membershipState.flatMapLatest { state ->
            val member = (state as? UiState.Success)?.data
            if (member == null) flowOf(emptyList())
            else authFamilyRepo.observeFamilyMembers(currentUserId)
                .catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminInvites: StateFlow<List<FamilyInvite>> =
        membershipState.flatMapLatest { state ->
            val member = (state as? UiState.Success)?.data
            if (member == null || !member.isAdmin) flowOf(emptyList())
            else authFamilyRepo.observeAdminInvites(currentUserId)
                .catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val uploadQueue: StateFlow<List<PendingUploadEntity>> =
        membershipState.flatMapLatest { state ->
            val member = (state as? UiState.Success)?.data
            if (member == null || member.familyId.isBlank()) flowOf(emptyList())
            else pendingUploadDao.observeByFamily(member.familyId)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val unreadNotificationsCount: StateFlow<Int> =
        mediaHomeRepo.observeNotifications(currentUserId)
            .map { list -> list.count { it.readStatus == "UNREAD" } }
            .catch { emit(0) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    init {
        syncUserProfile()
    }

    private fun syncUserProfile() {
        val user = Firebase.auth.currentUser ?: return
        if (user.uid != currentUserId) return
        viewModelScope.launch {
            authFamilyRepo.syncSignedInUserProfile(
                uid = user.uid,
                displayName = user.displayName ?: "Anggota Keluarga",
                email = user.email ?: "",
                photoUrl = user.photoUrl?.toString()
            )
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                if (!token.isNullOrBlank()) {
                    val reg = authFamilyRepo.registerFcmToken(user.uid, token)
                    _fcmTokenReady.value = reg.isSuccess
                }
            }.onFailure { err ->
                Log.w("FamilyShellVM", "FCM token belum siap di perangkat ini", err)
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun redeemInviteCode(code: String, relationLabel: String) {
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = authFamilyRepo.redeemInviteCode(
                rawCode = code,
                displayName = user.displayName ?: "Himmatul Amanah",
                photoUrl = user.photoUrl?.toString(),
                relationLabel = relationLabel
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Berhasil bergabung ke ruang keluarga." },
                onFailure = { friendlyIndonesianError(it, "Kode undangan tidak dapat diproses.") }
            )
        }
    }

    fun bootstrapFamilyViaBackend(familyName: String) {
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result: Result<String> = if (driveBackend.isConfigured()) {
                driveBackend.bootstrapFamily(
                    familyName = familyName.trim().ifBlank { "Our Little Home" },
                    displayName = user.displayName ?: "Sofyan Hadi"
                ).map { "Ruang keluarga Admin berhasil diaktifkan oleh backend." }
            } else {
                authFamilyRepo.bootstrapFirstFamilyDirectly(
                    familyName = familyName.trim().ifBlank { "Our Little Home" },
                    displayName = user.displayName ?: "Sofyan Hadi",
                    photoUrl = user.photoUrl?.toString()
                ).map { "Selamat datang! Ruang keluarga Our Little Home dan profil Alshamira siap digunakan." }
            }
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { friendlyIndonesianError(it, "Ruang keluarga sudah dibuat sebelumnya. Gunakan kode undangan untuk bergabung.") }
            )
        }
    }

    fun createInviteCode() {
        val family = activeFamily.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = authFamilyRepo.createInviteCode(family.id, family.name)
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { code -> "Kode undangan baru dibuat: $code" },
                onFailure = { friendlyIndonesianError(it, "Gagal membuat kode undangan.") }
            )
        }
    }

    fun connectGoogleDrive(onLaunchAuthUrl: (String) -> Unit) {
        val family = activeFamily.value ?: return
        viewModelScope.launch {
            _driveState.value = _driveState.value.copy(isLoading = true, statusMessage = null)
            val result = driveBackend.connectDrive(family.id)
            result.fold(
                onSuccess = { res ->
                    _driveState.value = _driveState.value.copy(
                        isLoading = false,
                        lastAuthUrl = res.authUrl,
                        statusMessage = "Lanjutkan otorisasi Google Drive pada browser."
                    )
                    onLaunchAuthUrl(res.authUrl)
                },
                onFailure = { err ->
                    _driveState.value = _driveState.value.copy(
                        isLoading = false,
                        statusMessage = err.localizedMessage ?: "Gagal menghubungkan Google Drive."
                    )
                }
            )
        }
    }

    fun disconnectGoogleDrive() {
        val family = activeFamily.value ?: return
        viewModelScope.launch {
            _driveState.value = _driveState.value.copy(isLoading = true, statusMessage = null)
            val result = driveBackend.disconnectDrive(family.id)
            result.fold(
                onSuccess = {
                    authFamilyRepo.updateFamilyDriveMetadata(
                        familyId = family.id,
                        driveConnected = false,
                        driveEmail = "",
                        driveRootFolderId = "",
                        driveFolderIds = emptyMap()
                    )
                    _driveState.value = _driveState.value.copy(
                        isLoading = false,
                        remoteStatus = null,
                        statusMessage = "Koneksi Google Drive keluarga diputuskan."
                    )
                },
                onFailure = { err ->
                    _driveState.value = _driveState.value.copy(
                        isLoading = false,
                        statusMessage = err.localizedMessage ?: "Gagal memutuskan Google Drive."
                    )
                }
            )
        }
    }

    fun checkDriveConnection() {
        val family = activeFamily.value ?: return
        viewModelScope.launch {
            _driveState.value = _driveState.value.copy(isLoading = true, statusMessage = null)
            val result = driveBackend.getDriveStatus(family.id)
            result.fold(
                onSuccess = { status ->
                    authFamilyRepo.updateFamilyDriveMetadata(
                        familyId = family.id,
                        driveConnected = status.connected,
                        driveEmail = status.driveEmail,
                        driveRootFolderId = status.rootFolderId,
                        driveFolderIds = status.folderIds
                    )
                    _driveState.value = _driveState.value.copy(
                        isLoading = false,
                        remoteStatus = status,
                        statusMessage = if (status.connected) {
                            "Terhubung ke Google Drive (${status.driveEmail ?: "Akun Keluarga"})."
                        } else {
                            status.message ?: "Google Drive belum terhubung."
                        }
                    )
                },
                onFailure = { err ->
                    _driveState.value = _driveState.value.copy(
                        isLoading = false,
                        statusMessage = err.localizedMessage ?: "Gagal memeriksa status Drive."
                    )
                }
            )
        }
    }

    fun syncDriveStorageFolders() {
        val family = activeFamily.value ?: return
        viewModelScope.launch {
            _driveState.value = _driveState.value.copy(isLoading = true, statusMessage = null)
            val result = driveBackend.createFolders(family.id)
            result.fold(
                onSuccess = { foldersRes ->
                    authFamilyRepo.updateFamilyDriveMetadata(
                        familyId = family.id,
                        driveConnected = true,
                        driveEmail = null,
                        driveRootFolderId = foldersRes.rootFolderId,
                        driveFolderIds = foldersRes.folderIds
                    )
                    authFamilyRepo.ensureDefaultAlbums(
                        familyId = family.id,
                        memberUids = family.memberUids,
                        folderIds = foldersRes.folderIds
                    )
                    _driveState.value = _driveState.value.copy(
                        isLoading = false,
                        statusMessage = "5 folder Our Little Home berhasil disinkronkan ke Google Drive."
                    )
                },
                onFailure = { err ->
                    _driveState.value = _driveState.value.copy(
                        isLoading = false,
                        statusMessage = err.localizedMessage ?: "Gagal menyinkronkan folder penyimpanan."
                    )
                }
            )
        }
    }

    fun initializeLocalAlbumSlots() {
        val family = activeFamily.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = authFamilyRepo.ensureDefaultAlbums(
                familyId = family.id,
                memberUids = family.memberUids,
                folderIds = family.driveFolderIds ?: emptyMap()
            )
            _isBusy.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { "Album standar Our Little Home siap digunakan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyiapkan album keluarga.") }
            )
        }
    }

    fun clearCompletedUploads() {
        val family = activeFamily.value ?: return
        viewModelScope.launch {
            pendingUploadDao.clearCompleted(family.id)
        }
    }
}
