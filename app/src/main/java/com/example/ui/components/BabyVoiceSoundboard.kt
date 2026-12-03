package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.UiState
import com.example.core.formatDateId
import com.example.core.safeEnumValue
import com.example.data.model.BabyVoiceCategory
import com.example.data.model.BabyVoiceMemory
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SoftSageContainer
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun DashboardVoiceSoundboardCard(
    familyId: String,
    voiceMemoriesState: UiState<List<BabyVoiceMemory>>,
    onResolveVoiceFile: suspend (BabyVoiceMemory) -> File?,
    onOpenVoiceTab: () -> Unit,
    onQuickRecordVoice: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { ChatAudioPlayer() }
    var loadingId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    LaunchedEffect(player.isPlaying, player.activeChatId) {
        while (player.isPlaying) {
            player.refreshProgress()
            delay(180L)
        }
    }

    val allVoices = (voiceMemoriesState as? UiState.Success)?.data.orEmpty()
    val featuredVoices = remember(allVoices) {
        allVoices.sortedWith(compareByDescending<BabyVoiceMemory> { it.favorite }.thenByDescending { it.recordedAtMillis })
            .take(3)
    }

    SoftBlushCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_voice_soundboard_card"),
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = "Kotak Suara Alshamira",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Kotak Suara & Tawa Alshamira",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (allVoices.isEmpty()) "Putar cepat tawa & ocehan manis si kecil"
                        else "${allVoices.size} rekaman tersimpan di Cloud",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(
                onClick = {
                    CelebrationHaptics.triggerSoftTap(context)
                    onOpenVoiceTab()
                },
                modifier = Modifier.testTag("dashboard_voice_open_all")
            ) {
                Text("Semua")
            }
        }

        Spacer(Modifier.height(10.dp))

        if (featuredVoices.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Belum ada rekaman suara lucu. Rekam tawa Alshamira sekarang!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onQuickRecordVoice()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dashboard_voice_record_btn")
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rekam")
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                featuredVoices.forEach { voice ->
                    val cat = safeEnumValue(voice.category, BabyVoiceCategory.TAWA)
                    val isActive = player.activeChatId == voice.id
                    val playingThis = isActive && player.isPlaying
                    val progress = if (isActive && player.durationMs > 0) {
                        (player.currentPositionMs.toFloat() / player.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Surface(
                        onClick = {
                            CelebrationHaptics.triggerSoftTap(context)
                            if (loadingId == null) {
                                scope.launch {
                                    loadingId = voice.id
                                    val file = onResolveVoiceFile(voice)
                                    loadingId = null
                                    if (file != null && familyId.isNotBlank()) {
                                        player.togglePlay(voice.id, file)
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_voice_tile_${voice.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (loadingId == voice.id) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = if (playingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (playingThis) "Jeda" else "Putar ${voice.title}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${cat.emoji} ${voice.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (voice.favorite) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = "Favorit",
                                            tint = WarmAmber,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                AnimatedVoiceWaveform(
                                    isPlaying = playingThis,
                                    progressFraction = progress,
                                    activeColor = MaterialTheme.colorScheme.primary,
                                    inactiveColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${voice.durationSec}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onQuickRecordVoice()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dashboard_voice_add_more_btn")
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Rekam Suara / Tawa Baru")
                }
            }
        }
    }
}

@Composable
fun BabyVoiceMemoriesTabContent(
    family: Family,
    member: FamilyMember,
    babyId: String,
    voiceMemoriesState: UiState<List<BabyVoiceMemory>>,
    isBusy: Boolean,
    onResolveVoiceFile: suspend (BabyVoiceMemory) -> File?,
    onSaveVoiceMemory: (
        audioFile: File,
        durationSec: Int,
        title: String,
        category: BabyVoiceCategory,
        favorite: Boolean,
        onSaved: () -> Unit
    ) -> Unit,
    onToggleFavorite: (BabyVoiceMemory) -> Unit,
    onDeleteVoiceMemory: (BabyVoiceMemory) -> Unit,
    onCelebrationBurst: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember(context) { ChatAudioRecorder(context) }
    val player = remember { ChatAudioPlayer() }

    var selectedCategory by remember { mutableStateOf<BabyVoiceCategory?>(null) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var pendingRecordedPair by remember { mutableStateOf<Pair<File, Int>?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }
    var loadingId by remember { mutableStateOf<String?>(null) }
    var deleteCandidate by remember { mutableStateOf<BabyVoiceMemory?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopAndDiscard()
            player.stop()
        }
    }

    LaunchedEffect(recorder.isRecording) {
        while (recorder.isRecording) {
            delay(1000L)
            recordingSeconds += 1
        }
    }

    LaunchedEffect(player.isPlaying, player.activeChatId) {
        while (player.isPlaying) {
            player.refreshProgress()
            delay(180L)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            if (recorder.startRecording()) {
                recordingSeconds = 0
                CelebrationHaptics.triggerSoftTap(context)
            } else {
                permissionNotice = "Mikrofon tidak dapat dimulai pada perangkat ini."
            }
        } else {
            permissionNotice = "Izin mikrofon dibutuhkan untuk merekam suara Alshamira."
        }
    }

    val startOrStopRecording = {
        if (recorder.isRecording) {
            CelebrationHaptics.triggerSoftTap(context)
            val result = recorder.stopAndReturn()
            if (result != null) {
                pendingRecordedPair = result
            } else {
                permissionNotice = "Rekaman terlalu singkat. Coba tekan dan rekam minimal 1 detik."
            }
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                permissionNotice = null
                if (recorder.startRecording()) {
                    recordingSeconds = 0
                    CelebrationHaptics.triggerSoftTap(context)
                } else {
                    permissionNotice = "Gagal membuka mikrofon."
                }
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SoftBlushCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kotak Suara & Tawa Lucu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Rekam cekikikan, ocehan pertama, dan nyanyian manis Alshamira (maks. 45 detik).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = "Cloud Aman",
                        containerColor = SoftSageContainer,
                        contentColor = SageSuccess,
                        icon = Icons.Filled.CloudDone
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = startOrStopRecording,
                    enabled = !isBusy,
                    colors = if (recorder.isRecording) {
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("baby_voice_record_button")
                ) {
                    Icon(
                        imageVector = if (recorder.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (recorder.isRecording) "Hentikan & Simpan (${recordingSeconds}d)"
                        else "Mulai Rekam Suara Alshamira"
                    )
                }
                if (permissionNotice != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = permissionNotice.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Semua") }
                    )
                }
                items(BabyVoiceCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text("${cat.emoji} ${cat.labelId}") }
                    )
                }
            }
        }

        when (voiceMemoriesState) {
            is UiState.Loading -> item { LoadingStateBox("Memuat rekaman suara Alshamira...") }
            is UiState.Error -> item { ErrorStateCard(voiceMemoriesState.message) }
            is UiState.Success -> {
                val filtered = voiceMemoriesState.data.filter { item ->
                    selectedCategory == null || item.category == selectedCategory?.name
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Belum ada rekaman suara",
                            description = "Ketuk tombol rekam di atas untuk menyimpan tawa atau ocehan Alshamira agar tak pernah terlupakan."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { voice ->
                        val cat = safeEnumValue(voice.category, BabyVoiceCategory.TAWA)
                        val isActive = player.activeChatId == voice.id
                        val isPlayingThis = isActive && player.isPlaying
                        val progress = if (isActive && player.durationMs > 0) {
                            (player.currentPositionMs.toFloat() / player.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        SoftBlushCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("baby_voice_item_${voice.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(label = "${cat.emoji} ${cat.labelId}")
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            CelebrationHaptics.triggerSoftTap(context)
                                            onToggleFavorite(voice)
                                        },
                                        modifier = Modifier.testTag("baby_voice_fav_${voice.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (voice.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Favoritkan",
                                            tint = if (voice.favorite) WarmAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { deleteCandidate = voice },
                                        modifier = Modifier.testTag("baby_voice_delete_${voice.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Hapus rekaman"
                                        )
                                    }
                                }
                            }
                            Text(
                                text = voice.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Direkam ${voice.recordedByName} • ${formatDateId(voice.recordedAtMillis)} • ${voice.durationSec} detik",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        CelebrationHaptics.triggerSoftTap(context)
                                        if (loadingId == null) {
                                            scope.launch {
                                                loadingId = voice.id
                                                val file = onResolveVoiceFile(voice)
                                                loadingId = null
                                                if (file != null) {
                                                    player.togglePlay(voice.id, file)
                                                }
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        if (loadingId == voice.id) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = if (isPlayingThis) "Jeda" else "Putar",
                                                tint = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                AnimatedVoiceWaveform(
                                    isPlaying = isPlayingThis,
                                    progressFraction = progress,
                                    activeColor = MaterialTheme.colorScheme.primary,
                                    inactiveColor = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRecordedPair?.let { (audioFile, durationSec) ->
        var title by remember(audioFile.absolutePath) { mutableStateOf("") }
        var category by remember { mutableStateOf(BabyVoiceCategory.TAWA) }
        var isFavorite by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = {
                audioFile.delete()
                pendingRecordedPair = null
            },
            title = { Text("Simpan Suara Alshamira (${durationSec}d)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul momen (mis. Tawa Geli Saat Digelitik)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BabyVoiceCategory.entries) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text("${cat.emoji} ${cat.labelId}") }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isFavorite, onCheckedChange = { isFavorite = it })
                        Text("Sematkan ke Kotak Suara Beranda")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalTitle = title.trim().ifBlank { "${category.labelId} Alshamira" }
                        pendingRecordedPair = null
                        onSaveVoiceMemory(audioFile, durationSec, finalTitle, category, isFavorite) {
                            CelebrationHaptics.triggerCelebration(context)
                            onCelebrationBurst()
                        }
                    },
                    enabled = !isBusy && family.id.isNotBlank() && babyId.isNotBlank() && member.uid.isNotBlank()
                ) {
                    Text("Simpan ke Cloud")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        audioFile.delete()
                        pendingRecordedPair = null
                    }
                ) {
                    Text("Buang")
                }
            }
        )
    }

    deleteCandidate?.let { victim ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus Rekaman Suara?") },
            text = { Text("Rekaman \"${victim.title}\" akan dihapus permanen dari Cloud keluarga.") },
            confirmButton = {
                Button(
                    onClick = {
                        if (player.activeChatId == victim.id) player.stop()
                        onDeleteVoiceMemory(victim)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }
}
