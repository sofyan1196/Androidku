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
import com.example.data.model.ChatMessageType
import com.example.data.model.CoupleChatMessage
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
import com.example.data.model.WeeklyMealPlan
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

    val coupleChatsState: StateFlow<UiState<List<CoupleChatMessage>>> =
        repository.observeCoupleChats(currentUserId)
            .map<List<CoupleChatMessage>, UiState<List<CoupleChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat Chat Berdua")))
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

    val weeklyMealPlansState: StateFlow<UiState<List<WeeklyMealPlan>>> =
        repository.observeWeeklyMealPlans(currentUserId)
            .map<List<WeeklyMealPlan>, UiState<List<WeeklyMealPlan>>> { UiState.Success(it) }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                emit(UiState.Error(friendlyIndonesianError(root, "Gagal memuat perencana menu mingguan")))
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
            val cacheDir = java.io.File(context.filesDir, "pending_media").apply { mkdirs() }
            for (uri in uris) {
                val mimeType = resolver.getType(uri) ?: "image/jpeg"
                val mediaType = if (mimeType.startsWith("video")) MediaType.VIDEO.name else MediaType.IMAGE.name
                val ext = if (mediaType == "VIDEO") "mp4" else "jpg"
                val fileName = resolveDisplayName(context, uri)
                    ?: "memori_${System.currentTimeMillis()}.$ext"
                val uploadId = UUID.randomUUID().toString()
                val persistedUri = try {
                    val destFile = java.io.File(cacheDir, "${uploadId}_$fileName")
                    resolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (destFile.exists() && destFile.length() > 0L) Uri.fromFile(destFile).toString()
                    else uri.toString()
                } catch (_: Exception) {
                    uri.toString()
                }
                val entity = PendingUploadEntity(
                    id = uploadId,
                    localUri = persistedUri,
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
            if (driveBackend.isConfigured()) {
                MediaUploadWorker.enqueue(context)
                _message.value = "${uris.size} media ditambahkan ke antrean unggah Google Drive."
            } else {
                _message.value = "${uris.size} media tersimpan di galeri lokal (akan otomatis diunggah setelah Drive dihubungkan)."
            }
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

    fun sendCoupleChat(
        familyId: String,
        memberUids: List<String>,
        senderName: String,
        senderRoleLabel: String,
        message: String,
        messageType: ChatMessageType = ChatMessageType.TEXT,
        replyTo: CoupleChatMessage? = null
    ) {
        viewModelScope.launch {
            val res = repository.sendCoupleChat(
                CoupleChatMessage(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    senderName = senderName,
                    senderRoleLabel = senderRoleLabel,
                    message = message,
                    messageType = messageType.name,
                    sentAtMillis = System.currentTimeMillis().coerceAtLeast(1L),
                    replyToId = replyTo?.id,
                    replyToSender = replyTo?.senderName,
                    replyToPreview = replyTo?.message
                )
            )
            if (res.isSuccess) {
                val preview = message.trim().take(80)
                repository.sendFamilyNotification(
                    familyId = familyId,
                    recipientUids = memberUids,
                    title = "Pesan manis dari $senderName 💕",
                    body = preview,
                    moduleKey = "couple_chat"
                )
            } else {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal mengirim pesan.")
            }
        }
    }

    fun markCoupleChatsRead(chatIds: List<String>) {
        if (chatIds.isEmpty()) return
        viewModelScope.launch {
            repository.markCoupleChatsRead(chatIds)
        }
    }

    fun reactCoupleChat(chatId: String, currentReaction: String?, tappedReaction: String) {
        viewModelScope.launch {
            val next = if (currentReaction == tappedReaction) null else tappedReaction
            repository.reactCoupleChat(chatId, next)
        }
    }

    fun toggleCoupleChatPin(chat: CoupleChatMessage) {
        viewModelScope.launch {
            repository.toggleCoupleChatPin(chat.id, chat.pinned)
        }
    }

    fun deleteCoupleChat(chatId: String) {
        viewModelScope.launch {
            val res = repository.deleteCoupleChat(chatId)
            if (res.isFailure) {
                _message.value = friendlyIndonesianError(res.exceptionOrNull()!!, "Gagal menghapus pesan.")
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun applyShoppingTemplates(
        familyId: String,
        memberUids: List<String>,
        existingListId: String?,
        existingItems: List<ShoppingItem>
    ) {
        viewModelScope.launch {
            val targetListId = existingListId ?: run {
                val created = repository.addShoppingList(
                    ShoppingList(
                        familyId = familyId,
                        createdBy = currentUserId,
                        memberUids = memberUids,
                        title = "Belanja Mingguan Keluarga",
                        storeName = "Pasar / Minimarket"
                    )
                )
                if (created.isFailure) {
                    _message.value = friendlyIndonesianError(created.exceptionOrNull()!!, "Gagal membuat daftar belanja.")
                    return@launch
                }
                ""
            }
            val listId = targetListId.ifBlank {
                (shoppingListsState.value as? UiState.Success)?.data?.firstOrNull()?.id.orEmpty()
            }
            if (listId.isBlank()) {
                _message.value = "Daftar belanja baru dibuat, ketuk lagi untuk mengisi item template."
                return@launch
            }
            val existingNames = existingItems.filter { it.listId == listId }.map { it.name.lowercase() }.toSet()
            val essentials = listOf(
                Triple("Beras Pandan Wangi", "5 kg", "Dapur"),
                Triple("Telur Ayam", "1 kg", "Dapur"),
                Triple("Ayam Kampung / Fillet", "500 gr", "MPASI & Lauk"),
                Triple("Sayur Bayam & Wortel Segar", "2 ikat", "MPASI"),
                Triple("Buah Pisang & Alpukat", "1 sisir / 2 bh", "MPASI"),
                Triple("Popok Alshamira", "1 pack", "Kebutuhan Anak"),
                Triple("Tisu Basah Non-Alkohol", "2 pack", "Kebutuhan Anak"),
                Triple("Minyak Goreng & Bawang", "1 liter", "Dapur")
            )
            var added = 0
            for ((name, qty, cat) in essentials) {
                if (name.lowercase() in existingNames) continue
                val res = repository.addShoppingItem(
                    ShoppingItem(
                        familyId = familyId,
                        createdBy = currentUserId,
                        memberUids = memberUids,
                        listId = listId,
                        name = name,
                        quantity = qty,
                        category = cat
                    )
                )
                if (res.isSuccess) added++
            }
            _message.value = if (added > 0) {
                "$added kebutuhan rumah & Alshamira ditambahkan ke daftar belanja."
            } else {
                "Semua item template sudah ada di daftar belanja."
            }
        }
    }

    fun applyRecipeTemplates(
        familyId: String,
        memberUids: List<String>,
        existingRecipes: List<Recipe>
    ) {
        viewModelScope.launch {
            val existing = existingRecipes.map { it.title.lowercase() }.toSet()
            val templates = listOf(
                Recipe(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = "Bubur Hati Ayam Wortel (MPASI)",
                    prepMinutes = 25L,
                    category = "MPASI",
                    ingredients = listOf("Beras putih 3 sdm", "Hati ayam 1 potong", "Wortel parut 2 sdm", "Bawang putih 1 siung", "Unsalted butter 1 sdt"),
                    steps = listOf("Tumis bawang putih dengan butter hingga harum.", "Masukkan hati ayam & beras dengan air kaldu.", "Masak lembut sambil diaduk lalu saring sesuai tekstur Alshamira."),
                    favorite = true
                ),
                Recipe(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = "Sup Ayam Jahe Hangat Keluarga",
                    prepMinutes = 30L,
                    category = "Rumahan",
                    ingredients = listOf("Daging ayam 500 gr", "Wortel & kentang", "Jahe geprek 2 cm", "Daun bawang & seledri", "Garam & kaldu jamur"),
                    steps = listOf("Rebus ayam bersama jahe geprek dengan api kecil.", "Masukkan wortel dan kentang hingga empuk.", "Taburi daun bawang dan sajikan hangat."),
                    favorite = true
                ),
                Recipe(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = "Nasi Tim Ikan Kembung & Brokoli",
                    prepMinutes = 25L,
                    category = "MPASI",
                    ingredients = listOf("Ikan kembung fillet", "Nasi lembek 4 sdm", "Brokoli cincang", "Kaldu ayam kampung", "Minyak zaitun 1 sdt"),
                    steps = listOf("Kukus ikan kembung hingga matang lalu suwir halus.", "Masak nasi bersama kaldu dan brokoli cincang.", "Sajikan dengan tetesan minyak zaitun."),
                    favorite = false
                ),
                Recipe(
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    title = "Telur Dadar Bayam Keju Cepat",
                    prepMinutes = 10L,
                    category = "Sarapan",
                    ingredients = listOf("Telur 3 butir", "Daun bayam cincang", "Keju parut", "Mentega 1 sdm"),
                    steps = listOf("Kocok telur bersama bayam dan keju.", "Masak di teflon dengan api kecil hingga matang merata."),
                    favorite = false
                )
            )
            var added = 0
            for (recipe in templates) {
                if (recipe.title.lowercase() in existing) continue
                if (repository.addRecipe(recipe).isSuccess) added++
            }
            _message.value = if (added > 0) {
                "$added resep favorit MPASI & rumahan ditambahkan."
            } else {
                "Semua resep template sudah tersedia."
            }
        }
    }

    fun saveMealPlan(
        familyId: String,
        memberUids: List<String>,
        dayIndex: Int,
        dayLabel: String,
        breakfast: String,
        lunchMpasi: String,
        dinner: String,
        ingredientsCsv: String
    ) {
        viewModelScope.launch {
            val ingredients = ingredientsCsv
                .split(",", "\n")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(30)
            val res = repository.saveWeeklyMealPlan(
                WeeklyMealPlan(
                    id = "${familyId}_day_$dayIndex",
                    familyId = familyId,
                    createdBy = currentUserId,
                    memberUids = memberUids,
                    dayIndex = dayIndex,
                    dayLabel = dayLabel,
                    breakfast = breakfast,
                    lunchMpasi = lunchMpasi,
                    dinner = dinner,
                    ingredients = ingredients
                )
            )
            _message.value = res.fold(
                onSuccess = { "Menu hari $dayLabel disimpan." },
                onFailure = { friendlyIndonesianError(it, "Gagal menyimpan menu.") }
            )
        }
    }

    fun applyWeeklyMealTemplates(
        familyId: String,
        memberUids: List<String>
    ) {
        viewModelScope.launch {
            val weekMenus = listOf(
                WeeklyMealPlan("${familyId}_day_0", familyId, currentUserId, memberUids, 0, "Senin", "Telur Dadar & Roti", "Bubur Hati Ayam Wortel (MPASI) + Sup Ayam", "Tumis Kangkung & Tempe Goreng", listOf("Telur", "Hati Ayam", "Wortel", "Kangkung", "Tempe")),
                WeeklyMealPlan("${familyId}_day_1", familyId, currentUserId, memberUids, 1, "Selasa", "Nasi Uduk Hangat", "Nasi Tim Ikan Kembung & Brokoli", "Sayur Asem & Ikan Bakar", listOf("Ikan Kembung", "Brokoli", "Beras", "Labu Siam")),
                WeeklyMealPlan("${familyId}_day_2", familyId, currentUserId, memberUids, 2, "Rabu", "Oatmeal Pisang Susu", "Puree Kentang Daging Sapi & Tahu", "Capcay Bakso Udang", listOf("Daging Sapi Giling", "Kentang", "Tahu", "Udang", "Sawi")),
                WeeklyMealPlan("${familyId}_day_3", familyId, currentUserId, memberUids, 3, "Kamis", "Bubur Kacang Hijau", "Bubur Telur Puyuh & Bayam", "Ayam Kecap & Tumis Buncis", listOf("Kacang Hijau", "Telur Puyuh", "Bayam", "Ayam", "Buncis")),
                WeeklyMealPlan("${familyId}_day_4", familyId, currentUserId, memberUids, 4, "Jumat", "Nasi Goreng Kampung", "Tim Salmon / Lele & Jagung Manis", "Soto Ayam Bening", listOf("Ikan Lele", "Jagung Manis", "Ayam Kampung", "Tauge")),
                WeeklyMealPlan("${familyId}_day_5", familyId, currentUserId, memberUids, 5, "Sabtu", "Pancake Pisang Keluarga", "Sup Makaroni Daging & Wortel", "Pecel Lele & Lalapan", listOf("Pisang", "Makaroni", "Daging Sapi", "Timun")),
                WeeklyMealPlan("${familyId}_day_6", familyId, currentUserId, memberUids, 6, "Minggu", "Sarapan Spesial Keluarga", "Puree Alpukat & Bubur Sumsum MPASI", "Makan Malam Santai Bersama", listOf("Alpukat", "Tepung Beras", "Santan", "Gula Aren"))
            )
            var saved = 0
            for (plan in weekMenus) {
                if (repository.saveWeeklyMealPlan(plan).isSuccess) saved++
            }
            _message.value = if (saved > 0) {
                "Jadwal menu 1 minggu (Senin–Minggu) siap digunakan."
            } else {
                "Gagal memuat template menu mingguan."
            }
        }
    }

    fun sendIngredientsToShopping(
        familyId: String,
        memberUids: List<String>,
        existingListId: String?,
        existingItems: List<ShoppingItem>,
        ingredients: List<String>
    ) {
        viewModelScope.launch {
            val cleanIngredients = ingredients.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (cleanIngredients.isEmpty()) {
                _message.value = "Belum ada bahan untuk dikirim ke daftar belanja."
                return@launch
            }
            var listId = existingListId.orEmpty()
            if (listId.isBlank()) {
                repository.addShoppingList(
                    ShoppingList(
                        familyId = familyId,
                        createdBy = currentUserId,
                        memberUids = memberUids,
                        title = "Belanja Menu Mingguan",
                        storeName = "Pasar / Supermarket"
                    )
                )
                listId = (shoppingListsState.value as? UiState.Success)?.data?.firstOrNull()?.id.orEmpty()
            }
            if (listId.isBlank()) {
                _message.value = "Daftar belanja dibuat. Ketuk kirim ulang untuk menambahkan bahan."
                return@launch
            }
            val existingNames = existingItems.filter { it.listId == listId }.map { it.name.lowercase() }.toSet()
            var added = 0
            for (ing in cleanIngredients) {
                if (ing.lowercase() in existingNames) continue
                val res = repository.addShoppingItem(
                    ShoppingItem(
                        familyId = familyId,
                        createdBy = currentUserId,
                        memberUids = memberUids,
                        listId = listId,
                        name = ing,
                        quantity = "Secukupnya",
                        category = "Bahan Masak"
                    )
                )
                if (res.isSuccess) added++
            }
            _message.value = if (added > 0) {
                "$added bahan masakan dikirim ke Daftar Belanja."
            } else {
                "Semua bahan tersebut sudah ada di Daftar Belanja."
            }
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
