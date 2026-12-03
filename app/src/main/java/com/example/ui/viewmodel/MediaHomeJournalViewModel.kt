package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.extractFirestoreRootError
import com.example.core.friendlyIndonesianError
import com.example.data.local.PendingUploadDao
import com.example.data.local.PendingUploadEntity
import com.example.data.local.UploadQueueStatus
import com.example.data.model.AppNotification
import com.example.data.model.DataVisibility
import com.example.data.model.DriveFolderKey
import com.example.data.model.FamilyAlbum
import com.example.data.model.FamilyMedia
import com.example.data.model.JournalEntry
import com.example.data.model.LoveMessage
import com.example.data.model.MediaType
import com.example.data.model.Recipe
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.remote.DriveBackendClient
import com.example.data.repository.MediaHomeJournalRepository
import com.example.worker.MediaUploadWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MediaHomeJournalViewModel(
    private val repository: MediaHomeJournalRepository,
    private val pendingUploadDao: PendingUploadDao,
    private val driveBackend: DriveBackendClient,
    private val currentUserId: String
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val albumsState: StateFlow<UiState<List<FamilyAlbum>>> =
        repository.observeAlbums(currentUserId)
            .map<List<FamilyAlbum>, UiState<List<FamilyAlbum>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("MediaHomeVM", "observeAlbums", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat album keluarga")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val mediaState: StateFlow<UiState<List<FamilyMedia>>> =
        repository.observeMedia(currentUserId)
            .map<List<FamilyMedia>, UiState<List<FamilyMedia>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                Log.w("MediaHomeVM", "observeMedia", root)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat galeri keluarga")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val shoppingListsState: StateFlow<UiState<List<ShoppingList>>> =
        repository.observeShoppingLists(currentUserId)
            .map<List<ShoppingList>, UiState<List<ShoppingList>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat daftar belanja")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val shoppingItemsState: StateFlow<UiState<List<ShoppingItem>>> =
        repository.observeShoppingItems(currentUserId)
            .map<List<ShoppingItem>, UiState<List<ShoppingItem>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat item belanja")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val recipesState: StateFlow<UiState<List<Recipe>>> =
        repository.observeRecipes(currentUserId)
            .map<List<Recipe>, UiState<List<Recipe>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat resep keluarga")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val journalState: StateFlow<UiState<List<JournalEntry>>> =
        repository.observeJournalEntries(currentUserId)
            .map<List<JournalEntry>, UiState<List<JournalEntry>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat jurnal")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val loveMessagesState: StateFlow<UiState<List<LoveMessage>>> =
        repository.observeLoveMessages(currentUserId)
            .map<List<LoveMessage>, UiState<List<LoveMessage>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat Love Corner")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat notifikasi")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun clearMessage() {
        _message.value = null
    }

    fun mediaViewUrl(driveFileId: String): String? = driveBackend.mediaViewUrl(driveFileId)
    fun mediaDownloadUrl(driveFileId: String): String? = driveBackend.mediaDownloadUrl(driveFileId)

    fun enqueueMediaUploads(
        context: Context,
        uris: List<Uri>,
        familyId: String,
        memberUids: List<String>,
        album: FamilyAlbum?,
        fallbackFolderKey: DriveFolderKey,
        caption: String?
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val resolver = context.contentResolver
            val folderKey = album?.folderKey ?: fallbackFolderKey.ruleKey
            val safeMembers = (memberUids + currentUserId).distinct().joinToString(",")
            for (uri in uris) {
                val mimeType = resolver.getType(uri) ?: "image/jpeg"
                val mediaType = if (mimeType.startsWith("video")) MediaType.VIDEO.name else MediaType.IMAGE.name
                val fileName = resolveDisplayName(context, uri)
                    ?: "memori_${System.currentTimeMillis()}.${if (mediaType == "VIDEO") "mp4" else "jpg"}"
                val entity = PendingUploadEntity(
                    id = UUID.randomUUID().toString(),
                    localUri = uri.toString(),
                    familyId = familyId,
                    memberUidsCsv = safeMembers,
                    createdBy = currentUserId,
                    albumId = album?.id.orEmpty(),
                    folderKey = folderKey,
                    driveFolderId = album?.driveFolderId,
                    fileName = fileName,
                    mediaType = mediaType,
                    mimeType = mimeType,
                    caption = caption?.trim()?.takeIf { it.isNotBlank() },
                    status = UploadQueueStatus.MENUNGGU.name
                )
                pendingUploadDao.upsert(entity)
            }
            MediaUploadWorker.enqueue(context)
            _message.value = "${uris.size} media ditambahkan ke antrean unggah Google Drive."
        }
    }

    fun retryPendingUploads(context: Context) {
        MediaUploadWorker.enqueue(context)
        _message.value = "Mengulang sinkronisasi antrean media ke Google Drive..."
    }

    fun updateMediaCaption(mediaId: String, caption: String) {
        viewModelScope.launch {
            val res = repository.updateMediaCaption(mediaId, caption)
            _message.value = res.fold(
                onSuccess = { "Keterangan foto diperbarui." },
                onFailure = { friendlyIndonesianError(it, "Gagal memperbarui keterangan.") }
            )
        }
    }

    fun deleteMedia(media: FamilyMedia) {
        viewModelScope.launch {
            if (driveBackend.isConfigured()) {
                val driveRes = driveBackend.deleteMedia(media.familyId, media.driveFileId)
                if (driveRes.isFailure) {
                    _message.value = driveRes.exceptionOrNull()?.localizedMessage
                        ?: "Gagal menghapus file di Google Drive."
                    return@launch
                }
            }
            val fsRes = repository.deleteMediaRecord(media.id, media.albumId)
            _message.value = fsRes.fold(
                onSuccess = { "Media berhasil dihapus." },
                onFailure = { friendlyIndonesianError(it, "Gagal menghapus data media.") }
            )
        }
    }

    fun addShoppingList(familyId: String, memberUids: List<String>, title: String, storeName: String) {
        viewModelScope.launch {
            val res = repository.addShoppingList(
                ShoppingList(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = title,
                    storeName = storeName
                )
            )
            _message.value = res.fold(
                onSuccess = { "Daftar belanja dibuat." },
                onFailure = { friendlyIndonesianError(it, "Gagal membuat daftar belanja.") }
            )
        }
    }

    fun addShoppingItem(
        familyId: String,
        memberUids: List<String>,
        listId: String,
        name: String,
        quantity: String,
        category: String
    ) {
        viewModelScope.launch {
            val res = repository.addShoppingItem(
                ShoppingItem(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    listId = listId,
                    name = name,
                    quantity = quantity,
                    category = category
                )
            )
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal menambahkan barang.")
            }
        }
    }

    fun toggleShoppingItem(item: ShoppingItem) {
        viewModelScope.launch {
            repository.toggleShoppingItem(item.id, item.checked)
        }
    }

    fun deleteShoppingItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteShoppingItem(itemId)
        }
    }

    fun addRecipe(
        familyId: String,
        memberUids: List<String>,
        title: String,
        prepMinutes: Long,
        category: String,
        ingredientsText: String,
        stepsText: String
    ) {
        viewModelScope.launch {
            val ingredients = ingredientsText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(50)
            val steps = stepsText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(40)
            val res = repository.addRecipe(
                Recipe(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = title,
                    prepMinutes = prepMinutes,
                    category = category,
                    ingredients = ingredients,
                    steps = steps,
                    favorite = false
                )
            )
            _message.value = res.fold(
                onSuccess = { "Resep keluarga disimpan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan resep.") }
            )
        }
    }

    fun toggleRecipeFavorite(recipe: Recipe) {
        viewModelScope.launch {
            repository.toggleRecipeFavorite(recipe.id, recipe.favorite)
        }
    }

    fun addJournalEntry(
        familyId: String,
        memberUids: List<String>,
        title: String,
        content: String,
        mood: String,
        visibility: DataVisibility
    ) {
        viewModelScope.launch {
            val res = repository.addJournalEntry(
                JournalEntry(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = title,
                    content = content,
                    mood = mood,
                    visibility = visibility.name,
                    entryDateMillis = System.currentTimeMillis()
                )
            )
            _message.value = res.fold(
                onSuccess = {
                    if (visibility == DataVisibility.PRIVATE) "Catatan pribadi disimpan aman."
                    else "Jurnal dibagikan ke ruang keluarga."
                },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan jurnal.") }
            )
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteJournalEntry(entryId)
        }
    }

    fun sendLoveMessage(
        familyId: String,
        memberUids: List<String>,
        senderName: String,
        message: String,
        mood: String
    ) {
        viewModelScope.launch {
            val res = repository.addLoveMessage(
                LoveMessage(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    senderName = senderName,
                    message = message,
                    mood = mood,
                    pinned = false,
                    readByPartner = false
                )
            )
            if (res.isSuccess) {
                repository.sendFamilyNotification(
                    familyId = familyId,
                    recipientUids = memberUids,
                    title = "Pesan baru di Love Corner",
                    body = "$senderName mengirim catatan penuh kasih.",
                    moduleKey = "love_corner"
                )
            }
            _message.value = res.fold(
                onSuccess = { "Catatan cinta terkirim." },
                onFailure = { friendlyIndonesianError(it, "Gagal mengirim pesan.") }
            )
        }
    }

    fun toggleLovePin(msg: LoveMessage) {
        viewModelScope.launch {
            repository.toggleLovePin(msg.id, msg.pinned)
        }
    }

    fun markLoveRead(msgId: String) {
        viewModelScope.launch {
            repository.markLoveRead(msgId)
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
