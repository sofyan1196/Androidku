package com.example.data.repository

import com.example.core.OperationType
import com.example.core.extractFirestoreRootError
import com.example.core.handleFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.ChatMessageType
import com.example.data.model.CoupleChatMessage
import com.example.data.model.CouplePresence
import com.example.data.model.DataVisibility
import com.example.data.model.FamilyAlbum
import com.example.data.model.FamilyMedia
import com.example.data.model.JournalEntry
import com.example.data.model.LoveMessage
import com.example.data.model.Recipe
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.data.model.ShoppingListStatus
import com.example.data.model.WeeklyMealPlan
import com.example.data.remote.DriveBackendClient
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MediaHomeJournalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val driveBackend: DriveBackendClient? = null
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    // --- FAMILY ALBUMS & MEDIA ---
    fun observeAlbums(uid: String): Flow<List<FamilyAlbum>> {
        val path = "family_albums"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyAlbum::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.folderKey }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    fun observeMedia(uid: String): Flow<List<FamilyMedia>> {
        val path = "family_media"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyMedia::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.capturedAtMillis }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun updateMediaCaption(mediaId: String, caption: String): Result<Unit> {
        val path = "family_media/$mediaId"
        return try {
            requireUserId()
            require(caption.length <= 500) { "Keterangan foto maksimal 500 karakter." }
            db.collection("family_media").document(mediaId).update(
                mapOf(
                    "caption" to caption.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMediaRecord(mediaId: String, albumId: String): Result<Unit> {
        val path = "family_media/$mediaId"
        return try {
            requireUserId()
            db.collection("family_media").document(mediaId).delete().await()
            if (albumId.isNotBlank()) {
                val albumSnap = db.collection("family_albums").document(albumId).get().await()
                val currentCount = (albumSnap.getLong("mediaCount") ?: 0L)
                if (currentCount > 0L) {
                    db.collection("family_albums").document(albumId).update(
                        mapOf(
                            "mediaCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- MY HOME: SHOPPING LISTS, ITEMS & RECIPES ---
    fun observeShoppingLists(uid: String): Flow<List<ShoppingList>> {
        val path = "shopping_lists"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ShoppingList::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addShoppingList(list: ShoppingList): Result<Unit> {
        val path = "shopping_lists"
        return try {
            val uid = requireUserId()
            require(list.title.trim().length in 1..100) { "Nama daftar belanja wajib diisi." }
            val normalized = list.copy(
                createdBy = uid,
                memberUids = (list.memberUids + uid).distinct().take(10),
                title = list.title.trim(),
                status = ShoppingListStatus.AKTIF.name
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

    fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> {
        val path = "shopping_items"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ShoppingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.checked }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addShoppingItem(item: ShoppingItem): Result<Unit> {
        val path = "shopping_items"
        return try {
            val uid = requireUserId()
            require(item.name.trim().length in 1..100) { "Nama barang wajib diisi." }
            val normalized = item.copy(
                createdBy = uid,
                memberUids = (item.memberUids + uid).distinct().take(10),
                name = item.name.trim(),
                quantity = item.quantity.trim().ifBlank { "1" }.take(40)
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

    suspend fun toggleShoppingItem(itemId: String, checked: Boolean): Result<Unit> {
        val path = "shopping_items/$itemId"
        return try {
            requireUserId()
            db.collection("shopping_items").document(itemId).update(
                mapOf(
                    "checked" to !checked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingItem(itemId: String): Result<Unit> {
        val path = "shopping_items/$itemId"
        return try {
            requireUserId()
            db.collection("shopping_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeRecipes(uid: String): Flow<List<Recipe>> {
        val path = "recipes"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Recipe::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.favorite }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addRecipe(recipe: Recipe): Result<Unit> {
        val path = "recipes"
        return try {
            val uid = requireUserId()
            require(recipe.title.trim().length in 1..120) { "Judul resep wajib diisi." }
            val normalized = recipe.copy(
                createdBy = uid,
                memberUids = (recipe.memberUids + uid).distinct().take(10),
                title = recipe.title.trim(),
                prepMinutes = recipe.prepMinutes.coerceIn(1L, 1440L),
                category = recipe.category.trim().ifBlank { "Rumahan" }.take(60)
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

    suspend fun toggleRecipeFavorite(recipeId: String, currentFavorite: Boolean): Result<Unit> {
        val path = "recipes/$recipeId"
        return try {
            requireUserId()
            db.collection("recipes").document(recipeId).update(
                mapOf(
                    "favorite" to !currentFavorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MY JOURNAL (Dual-scoped privacy query matching firestore.rules) ---
    fun observeJournalEntries(uid: String): Flow<List<JournalEntry>> {
        val path = "journal_entries"
        val myEntries = db.collection(path)
            .whereEqualTo("createdBy", uid)
            .snapshots()
            .map { it.toObjects(JournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        val sharedEntries = db.collection(path)
            .whereArrayContains("memberUids", uid)
            .whereEqualTo("visibility", DataVisibility.FAMILY.name)
            .snapshots()
            .map { it.toObjects(JournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        return combine(myEntries, sharedEntries) { mine, shared ->
            (mine + shared)
                .distinctBy { it.id }
                .sortedByDescending { it.entryDateMillis }
        }.catch { error ->
            val root = extractFirestoreRootError(error)
            if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
            throw root
        }
    }

    suspend fun addJournalEntry(entry: JournalEntry): Result<Unit> {
        val path = "journal_entries"
        return try {
            val uid = requireUserId()
            require(entry.title.trim().length in 1..140) { "Judul jurnal wajib diisi." }
            require(entry.content.trim().length in 1..5000) { "Isi jurnal wajib diisi." }
            val normalized = entry.copy(
                createdBy = uid,
                memberUids = (entry.memberUids + uid).distinct().take(10),
                title = entry.title.trim(),
                content = entry.content.trim()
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

    suspend fun deleteJournalEntry(entryId: String): Result<Unit> {
        val path = "journal_entries/$entryId"
        return try {
            requireUserId()
            db.collection("journal_entries").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- LOVE CORNER ---
    fun observeLoveMessages(uid: String): Flow<List<LoveMessage>> {
        val path = "love_messages"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(LoveMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<LoveMessage> { it.pinned }
                        .thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun addLoveMessage(message: LoveMessage): Result<Unit> {
        val path = "love_messages"
        return try {
            val uid = requireUserId()
            require(message.message.trim().length in 1..1000) { "Pesan cinta tidak boleh kosong." }
            val normalized = message.copy(
                createdBy = uid,
                memberUids = (message.memberUids + uid).distinct().take(10),
                message = message.message.trim()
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

    suspend fun toggleLovePin(messageId: String, currentPinned: Boolean): Result<Unit> {
        val path = "love_messages/$messageId"
        return try {
            requireUserId()
            db.collection("love_messages").document(messageId).update(
                mapOf(
                    "pinned" to !currentPinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markLoveRead(messageId: String): Result<Unit> {
        val path = "love_messages/$messageId"
        return try {
            requireUserId()
            db.collection("love_messages").document(messageId).update(
                mapOf(
                    "readByPartner" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- COUPLE CHAT (WhatsApp-style private husband & wife messaging) ---
    fun observeCoupleChats(uid: String): Flow<List<CoupleChatMessage>> {
        val path = "couple_chats"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CoupleChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<CoupleChatMessage> { it.sentAtMillis }
                            .thenBy { it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun sendCoupleChat(msg: CoupleChatMessage): Result<Unit> {
        val path = "couple_chats"
        return try {
            val uid = requireUserId()
            val cleanText = msg.message.trim()
            require(cleanText.length in 1..2000) { "Pesan wajib antara 1 sampai 2000 karakter." }
            val safeReplyId = msg.replyToId?.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
            val allowedTypes = ChatMessageType.entries.map { it.name }.toSet()
            val safeType = msg.messageType.takeIf { it in allowedTypes } ?: ChatMessageType.TEXT.name
            val safeInviteStatus = msg.inviteStatus?.takeIf { it in setOf("PENDING", "ACCEPTED", "RESCHEDULE") }
            val normalized = msg.copy(
                createdBy = uid,
                memberUids = (msg.memberUids + uid).distinct().take(10),
                senderName = msg.senderName.trim().ifBlank { "Pasangan" }.take(80),
                senderRoleLabel = msg.senderRoleLabel.trim().ifBlank { "Pasangan" }.take(50),
                message = cleanText,
                messageType = safeType,
                sentAtMillis = msg.sentAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis().coerceAtLeast(1L),
                readByPartner = false,
                pinned = false,
                reaction = null,
                stickerId = msg.stickerId?.trim()?.take(48)?.takeIf { it.isNotBlank() },
                replyToId = safeReplyId,
                replyToSender = if (safeReplyId != null) msg.replyToSender?.trim()?.take(80)?.takeIf { it.isNotBlank() } else null,
                replyToPreview = if (safeReplyId != null) msg.replyToPreview?.trim()?.take(160)?.takeIf { it.isNotBlank() } else null,
                mediaDriveFileId = msg.mediaDriveFileId?.trim()?.take(200)?.takeIf { it.isNotBlank() },
                mediaMimeType = msg.mediaMimeType?.trim()?.take(80)?.takeIf { it.isNotBlank() },
                mediaDurationSec = msg.mediaDurationSec?.coerceIn(0, 180),
                inlineMediaData = msg.inlineMediaData?.take(320000)?.takeIf { it.isNotBlank() },
                inviteTitle = msg.inviteTitle?.trim()?.take(120)?.takeIf { it.isNotBlank() },
                inviteSchedule = msg.inviteSchedule?.trim()?.take(120)?.takeIf { it.isNotBlank() },
                inviteStatus = safeInviteStatus,
                inviteRespondedBy = msg.inviteRespondedBy?.trim()?.take(80)?.takeIf { it.isNotBlank() }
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

    suspend fun respondCoupleDateInvite(
        chatId: String,
        status: String,
        responderName: String
    ): Result<Unit> {
        val path = "couple_chats/$chatId"
        return try {
            requireUserId()
            require(status in setOf("ACCEPTED", "RESCHEDULE")) { "Status ajakan kencan tidak valid." }
            db.collection("couple_chats").document(chatId).update(
                mapOf(
                    "inviteStatus" to status,
                    "inviteRespondedBy" to responderName.trim().ifBlank { "Pasangan" }.take(80),
                    "readByPartner" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markCoupleChatsRead(chatIds: List<String>): Result<Unit> {
        val path = "couple_chats"
        return try {
            requireUserId()
            if (chatIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            for (id in chatIds.distinct().take(100)) {
                val ref = db.collection(path).document(id)
                batch.update(
                    ref,
                    mapOf(
                        "readByPartner" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reactCoupleChat(chatId: String, reaction: String?): Result<Unit> {
        val path = "couple_chats/$chatId"
        return try {
            requireUserId()
            val clean = reaction?.trim()?.take(16)?.takeIf { it.isNotBlank() }
            db.collection("couple_chats").document(chatId).update(
                mapOf(
                    "reaction" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCoupleChatPin(chatId: String, currentPinned: Boolean): Result<Unit> {
        val path = "couple_chats/$chatId"
        return try {
            requireUserId()
            db.collection("couple_chats").document(chatId).update(
                mapOf(
                    "pinned" to !currentPinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupleChat(chatId: String): Result<Unit> {
        val path = "couple_chats/$chatId"
        return try {
            requireUserId()
            db.collection("couple_chats").document(chatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- COUPLE PRESENCE (Mood, Real-time Typing, Miss You Pulse) ---
    fun observeCouplePresence(uid: String): Flow<List<CouplePresence>> {
        val path = "couple_presence"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CouplePresence::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun upsertCouplePresence(
        familyId: String,
        memberUids: List<String>,
        displayName: String,
        moodEmoji: String? = null,
        moodLabel: String? = null,
        typingUpdatedAtMillis: Long? = null,
        missYouPulseAtMillis: Long? = null,
        missYouSenderName: String? = null,
        lastActiveAtMillis: Long? = null
    ): Result<Unit> {
        val uid = requireUserId()
        val docId = "${familyId}_$uid"
        val path = "couple_presence/$docId"
        return try {
            val ref = db.collection("couple_presence").document(docId)
            val snap = ref.get().await()
            val safeName = displayName.trim().ifBlank { "Pasangan" }.take(80)
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!moodEmoji.isNullOrBlank()) updates["moodEmoji"] = moodEmoji.trim().take(16)
                if (!moodLabel.isNullOrBlank()) updates["moodLabel"] = moodLabel.trim().take(60)
                if (typingUpdatedAtMillis != null) updates["typingUpdatedAtMillis"] = typingUpdatedAtMillis.coerceAtLeast(0L)
                if (missYouPulseAtMillis != null) updates["missYouPulseAtMillis"] = missYouPulseAtMillis.coerceAtLeast(0L)
                if (!missYouSenderName.isNullOrBlank()) updates["missYouSenderName"] = missYouSenderName.trim().take(80)
                if (lastActiveAtMillis != null) updates["lastActiveAtMillis"] = lastActiveAtMillis.coerceAtLeast(0L)
                ref.update(updates).await()
            } else {
                val presence = CouplePresence(
                    id = docId,
                    familyId = familyId,
                    uid = uid,
                    memberUids = (memberUids + uid).distinct().take(10),
                    displayName = safeName,
                    moodEmoji = moodEmoji?.trim()?.take(16)?.takeIf { it.isNotBlank() } ?: "🥰",
                    moodLabel = moodLabel?.trim()?.take(60)?.takeIf { it.isNotBlank() } ?: "Kangen Kamu",
                    typingUpdatedAtMillis = (typingUpdatedAtMillis ?: 0L).coerceAtLeast(0L),
                    missYouPulseAtMillis = (missYouPulseAtMillis ?: 0L).coerceAtLeast(0L),
                    missYouSenderName = missYouSenderName?.trim()?.take(80)?.takeIf { it.isNotBlank() },
                    lastActiveAtMillis = lastActiveAtMillis?.coerceAtLeast(0L)
                )
                ref.set(presence.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(uid: String): Flow<List<AppNotification>> {
        val path = "notifications"
        return db.collection(path)
            .whereEqualTo("recipientUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun sendFamilyNotification(
        familyId: String,
        recipientUids: List<String>,
        title: String,
        body: String,
        moduleKey: String,
        senderName: String = "",
        messageType: String = ""
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val targets = recipientUids.distinct().filter { it != uid }
            var firstDocId = ""
            for (recipient in targets) {
                val docRef = db.collection("notifications").document()
                if (firstDocId.isBlank()) firstDocId = docRef.id
                val notification = AppNotification(
                    familyId = familyId,
                    createdBy = uid,
                    recipientUid = recipient,
                    title = title.take(120),
                    body = body.take(400),
                    moduleKey = moduleKey.take(40),
                    readStatus = "UNREAD"
                )
                docRef.set(notification.toCreateMap()).await()
            }
            val relayClient = driveBackend
            if (targets.isNotEmpty() && relayClient != null && relayClient.isConfigured()) {
                runCatching {
                    relayClient.dispatchPushNotification(
                        familyId = familyId,
                        recipientUids = targets,
                        title = title.take(120),
                        body = body.take(400),
                        moduleKey = moduleKey.take(40),
                        senderName = senderName.take(80),
                        messageType = messageType.take(40),
                        notificationId = firstDocId
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "readStatus" to "READ",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- WEEKLY MEAL PLANS ---
    fun observeWeeklyMealPlans(uid: String): Flow<List<WeeklyMealPlan>> {
        val path = "weekly_meal_plans"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WeeklyMealPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.dayIndex }
            }
            .catch { error ->
                val root = extractFirestoreRootError(error)
                if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                throw root
            }
    }

    suspend fun saveWeeklyMealPlan(plan: WeeklyMealPlan): Result<Unit> {
        val path = "weekly_meal_plans"
        return try {
            val uid = requireUserId()
            val safeDay = plan.dayIndex.coerceIn(0, 6)
            val docId = plan.id.ifBlank { "${plan.familyId}_day_$safeDay" }
            val ref = db.collection(path).document(docId)
            val snap = ref.get().await()
            val safeIngredients = plan.ingredients.map { it.trim() }.filter { it.isNotBlank() }.take(30)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "dayLabel" to plan.dayLabel.trim().take(30),
                        "breakfast" to plan.breakfast.trim().take(120),
                        "lunchMpasi" to plan.lunchMpasi.trim().take(160),
                        "dinner" to plan.dinner.trim().take(120),
                        "ingredients" to safeIngredients,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val normalized = plan.copy(
                    createdBy = uid,
                    memberUids = (plan.memberUids + uid).distinct().take(10),
                    dayIndex = safeDay,
                    dayLabel = plan.dayLabel.trim().take(30),
                    breakfast = plan.breakfast.trim().take(120),
                    lunchMpasi = plan.lunchMpasi.trim().take(160),
                    dinner = plan.dinner.trim().take(120),
                    ingredients = safeIngredients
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
}
