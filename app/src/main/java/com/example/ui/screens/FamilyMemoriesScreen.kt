package com.example.ui.screens

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.UiState
import com.example.core.formatDateId
import com.example.data.local.PendingUploadEntity
import com.example.data.local.UploadQueueStatus
import com.example.data.model.DriveFolderKey
import com.example.data.model.Family
import com.example.data.model.FamilyAlbum
import com.example.data.model.FamilyMedia
import com.example.data.model.MediaType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.FamilyShellViewModel
import com.example.ui.viewmodel.MediaHomeJournalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await

private enum class DateFilterOption(val labelId: String, val days: Int?) {
    ALL("Semua Tanggal", null),
    LAST_7("7 Hari", 7),
    LAST_30("30 Hari", 30)
}

@Composable
fun FamilyMemoriesScreen(
    family: Family,
    albumsState: UiState<List<FamilyAlbum>>,
    mediaState: UiState<List<FamilyMedia>>,
    uploadQueue: List<PendingUploadEntity>,
    shellViewModel: FamilyShellViewModel,
    viewModel: MediaHomeJournalViewModel
) {
    val context = LocalContext.current
    var selectedFolder by remember { mutableStateOf<DriveFolderKey?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(DateFilterOption.ALL) }
    var activeUploadAlbum by remember { mutableStateOf(DriveFolderKey.FAMILY_MEMORIES) }
    var showUploadCaptionDialog by remember { mutableStateOf<List<Uri>?>(null) }
    var selectedMediaViewer by remember { mutableStateOf<FamilyMedia?>(null) }
    var editingCaptionMedia by remember { mutableStateOf<FamilyMedia?>(null) }
    var deletingMedia by remember { mutableStateOf<FamilyMedia?>(null) }
    var bearerToken by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(family.id) {
        bearerToken = try {
            Firebase.auth.currentUser?.getIdToken(false)?.await()?.token?.let { "Bearer $it" }
        } catch (_: Exception) {
            null
        }
    }

    val albums = (albumsState as? UiState.Success)?.data.orEmpty()
    val pendingUploads = uploadQueue.filter { it.status != UploadQueueStatus.SELESAI.name }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                showUploadCaptionDialog = uris
            }
        }
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "Family Memories",
                subtitle = "Galeri privat Google Drive keluarga"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("memories_upload_fab")
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Unggah foto atau video")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search & Date Filter
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari caption atau nama file...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Album Filter Chips (5 Google Drive folders)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFolder == null,
                        onClick = { selectedFolder = null },
                        label = { Text("Semua") }
                    )
                }
                items(DriveFolderKey.entries) { key ->
                    FilterChip(
                        selected = selectedFolder == key,
                        onClick = { selectedFolder = key },
                        label = { Text(key.albumLabel) }
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DateFilterOption.entries) { opt ->
                    FilterChip(
                        selected = dateFilter == opt,
                        onClick = { dateFilter = opt },
                        label = { Text(opt.labelId) }
                    )
                }
                if (albums.isEmpty()) {
                    item {
                        OutlinedButton(onClick = { shellViewModel.initializeLocalAlbumSlots() }) {
                            Text("Siapkan 5 Album Standar")
                        }
                    }
                }
            }

            if (pendingUploads.isNotEmpty()) {
                SoftBlushCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${pendingUploads.size} file antrean upload",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        TextButton(onClick = { viewModel.retryPendingUploads(context) }) {
                            Text("Coba Ulang")
                        }
                    }
                }
            }

            when (mediaState) {
                is UiState.Loading -> LoadingStateBox()
                is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(mediaState.message) }
                is UiState.Success -> {
                    val now = System.currentTimeMillis()
                    val filtered = mediaState.data.filter { item ->
                        val matchesAlbum = selectedFolder == null || item.folderKey == selectedFolder!!.ruleKey
                        val matchesSearch = searchQuery.isBlank() ||
                            item.fileName.contains(searchQuery, ignoreCase = true) ||
                            (item.caption?.contains(searchQuery, ignoreCase = true) == true)
                        val matchesDate = dateFilter.days?.let { days ->
                            item.capturedAtMillis >= (now - days * 86_400_000L)
                        } ?: true
                        matchesAlbum && matchesSearch && matchesDate
                    }

                    val filteredPending = pendingUploads.filter { item ->
                        val matchesAlbum = selectedFolder == null || item.folderKey == selectedFolder!!.ruleKey
                        val matchesSearch = searchQuery.isBlank() ||
                            item.fileName.contains(searchQuery, ignoreCase = true) ||
                            (item.caption?.contains(searchQuery, ignoreCase = true) == true)
                        val matchesDate = dateFilter.days?.let { days ->
                            item.createdAtMillis >= (now - days * 86_400_000L)
                        } ?: true
                        matchesAlbum && matchesSearch && matchesDate
                    }

                    if (filtered.isEmpty() && filteredPending.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                title = "Belum ada memori di filter ini",
                                description = "Ketuk tombol + di kanan bawah untuk memilih beberapa foto atau video dari perangkat Anda.",
                                showIllustration = true
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(156.dp),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredPending, key = { "local_${it.id}" }) { localItem ->
                                SoftBlushCard(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = Uri.parse(localItem.localUri),
                                            contentDescription = localItem.caption ?: localItem.fileName,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        if (localItem.mediaType == MediaType.VIDEO.name) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayCircleOutline,
                                                contentDescription = "Video",
                                                modifier = Modifier.size(40.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = localItem.caption?.takeIf { it.isNotBlank() } ?: localItem.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Lokal • ${formatDateId(localItem.createdAtMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            items(filtered, key = { it.id }) { media ->
                                SoftBlushCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { selectedMediaViewer = media }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val imageUrl = media.thumbnailUrl ?: viewModel.mediaViewUrl(media.driveFileId)
                                        if (!imageUrl.isNullOrBlank()) {
                                            val imgRequest = remember(imageUrl, bearerToken) {
                                                ImageRequest.Builder(context)
                                                    .data(imageUrl)
                                                    .apply {
                                                        if (!bearerToken.isNullOrBlank()) {
                                                            addHeader("Authorization", bearerToken!!)
                                                        }
                                                    }
                                                    .crossfade(true)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = imgRequest,
                                                contentDescription = media.caption ?: media.fileName,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        if (media.mediaType == MediaType.VIDEO.name) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayCircleOutline,
                                                contentDescription = "Video",
                                                modifier = Modifier.size(40.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = media.caption?.takeIf { it.isNotBlank() } ?: media.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatDateId(media.capturedAtMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Upload target album & caption dialog
    showUploadCaptionDialog?.let { uris ->
        var caption by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showUploadCaptionDialog = null },
            title = { Text("Unggah ${uris.size} Media") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Pilih folder album Google Drive tujuan:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DriveFolderKey.entries) { key ->
                            FilterChip(
                                selected = activeUploadAlbum == key,
                                onClick = { activeUploadAlbum = key },
                                label = { Text(key.albumLabel) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("Keterangan / Caption (opsional)") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val matchedAlbum = albums.firstOrNull { it.folderKey == activeUploadAlbum.ruleKey }
                    viewModel.enqueueMediaUploads(
                        context = context,
                        uris = uris,
                        familyId = family.id,
                        memberUids = family.memberUids,
                        album = matchedAlbum,
                        fallbackFolderKey = activeUploadAlbum,
                        caption = caption
                    )
                    showUploadCaptionDialog = null
                }) { Text("Masukkan Antrean") }
            },
            dismissButton = {
                TextButton(onClick = { showUploadCaptionDialog = null }) { Text("Batal") }
            }
        )
    }

    // Fullscreen viewer modal
    selectedMediaViewer?.let { media ->
        AlertDialog(
            onDismissRequest = { selectedMediaViewer = null },
            title = {
                Text(media.caption?.takeIf { it.isNotBlank() } ?: media.fileName)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val viewUrl = media.thumbnailUrl ?: viewModel.mediaViewUrl(media.driveFileId)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!viewUrl.isNullOrBlank() && media.mediaType == MediaType.VIDEO.name) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        val controller = MediaController(ctx)
                                        controller.setAnchorView(this)
                                        setMediaController(controller)
                                        val headers = if (!bearerToken.isNullOrBlank()) {
                                            mapOf("Authorization" to bearerToken!!)
                                        } else {
                                            emptyMap()
                                        }
                                        setVideoURI(Uri.parse(viewUrl), headers)
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = false
                                            start()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (!viewUrl.isNullOrBlank()) {
                            val imgRequest = remember(viewUrl, bearerToken) {
                                ImageRequest.Builder(context)
                                    .data(viewUrl)
                                    .apply {
                                        if (!bearerToken.isNullOrBlank()) {
                                            addHeader("Authorization", bearerToken!!)
                                        }
                                    }
                                    .crossfade(true)
                                    .build()
                            }
                            AsyncImage(
                                model = imgRequest,
                                contentDescription = media.caption ?: media.fileName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(6.dp))
                                Text("Drive ID: ${media.driveFileId}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    StatusPill(label = DriveFolderKey.fromRuleKey(media.folderKey).albumLabel)
                    Text(
                        text = "${media.mediaType} • ${formatDateId(media.capturedAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            editingCaptionMedia = media
                            selectedMediaViewer = null
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ubah Caption")
                        }
                        OutlinedButton(onClick = {
                            val downloadUrl = viewModel.mediaDownloadUrl(media.driveFileId)
                            if (!downloadUrl.isNullOrBlank()) {
                                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                val req = DownloadManager.Request(Uri.parse(downloadUrl))
                                    .setTitle(media.fileName)
                                    .setDescription("Mengunduh memori Our Little Home")
                                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, media.fileName)
                                if (!bearerToken.isNullOrBlank()) {
                                    req.addRequestHeader("Authorization", bearerToken!!)
                                }
                                dm.enqueue(req)
                                Toast.makeText(context, "Mengunduh ${media.fileName}...", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Backend Cloud Run belum dikonfigurasi.", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Unduh")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    deletingMedia = media
                    selectedMediaViewer = null
                }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedMediaViewer = null }) { Text("Tutup") }
            }
        )
    }

    // Edit Caption Dialog
    editingCaptionMedia?.let { media ->
        var newCaption by remember { mutableStateOf(media.caption.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingCaptionMedia = null },
            title = { Text("Ubah Keterangan Media") },
            text = {
                OutlinedTextField(
                    value = newCaption,
                    onValueChange = { newCaption = it },
                    label = { Text("Keterangan") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateMediaCaption(media.id, newCaption)
                    editingCaptionMedia = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editingCaptionMedia = null }) { Text("Batal") }
            }
        )
    }

    // Delete Confirmation Dialog
    deletingMedia?.let { media ->
        AlertDialog(
            onDismissRequest = { deletingMedia = null },
            title = { Text("Hapus Media Keluarga?") },
            text = { Text("Foto/video \"${media.fileName}\" akan dihapus dari galeri dan Google Drive keluarga.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteMedia(media)
                    deletingMedia = null
                }) { Text("Ya, Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deletingMedia = null }) { Text("Batal") }
            }
        )
    }
}
