package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.core.formatDateId
import com.example.data.model.CapsuleSealMode
import com.example.data.model.CapsuleSlideKind
import com.example.ui.components.CelebrationHaptics
import com.example.ui.components.ChatAudioRecorder
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.DraftCapsuleSlide
import kotlinx.coroutines.delay
import java.io.File
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeCapsuleComposerDialog(
    isBusy: Boolean,
    progressLabel: String?,
    driveConnected: Boolean,
    onDismiss: () -> Unit,
    onCreateCapsule: (
        title: String,
        openingMessage: String,
        closingPrayer: String,
        unlockAtMillis: Long,
        targetAgeLabel: String,
        sealMode: CapsuleSealMode,
        bgmAudioFile: File?,
        slides: List<DraftCapsuleSlide>
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var openingMessage by remember { mutableStateOf("") }
    var closingPrayer by remember { mutableStateOf("") }
    var targetAgeLabel by remember { mutableStateOf("Saat 5 Tahun") }
    var unlockAtMillis by remember { mutableLongStateOf(yearsFromNowMillis(5)) }
    var sealMode by remember { mutableStateOf(CapsuleSealMode.TERSEGEL_KETAT) }
    var bgmFile by remember { mutableStateOf<File?>(null) }
    var bgmSeconds by remember { mutableIntStateOf(0) }
    var showAddSlideDialog by remember { mutableStateOf(false) }
    var micPermissionError by remember { mutableStateOf<String?>(null) }

    val draftSlides = remember { mutableStateListOf<DraftCapsuleSlide>() }
    val bgmRecorder = remember(context) { ChatAudioRecorder(context) }

    DisposableEffect(Unit) {
        onDispose {
            bgmRecorder.stopAndDiscard()
        }
    }

    LaunchedEffect(bgmRecorder.isRecording) {
        while (bgmRecorder.isRecording) {
            delay(1000L)
            bgmSeconds += 1
        }
    }

    val bgmMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            if (bgmRecorder.startRecording()) {
                bgmSeconds = 0
            } else {
                micPermissionError = "Gagal membuka mikrofon untuk audio latar."
            }
        } else {
            micPermissionError = "Izin mikrofon diperlukan untuk merekam narasi latar."
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isBusy) {
                bgmFile?.delete()
                draftSlides.forEach { it.localAudioFile?.delete() }
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Tulis Kapsul Waktu Story") },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (!isBusy) {
                                    bgmFile?.delete()
                                    draftSlides.forEach { it.localAudioFile?.delete() }
                                    onDismiss()
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                CelebrationHaptics.triggerSoftTap(context)
                                onCreateCapsule(
                                    title.trim(),
                                    openingMessage.trim(),
                                    closingPrayer.trim(),
                                    unlockAtMillis,
                                    targetAgeLabel,
                                    sealMode,
                                    bgmFile,
                                    draftSlides.toList()
                                )
                            },
                            enabled = !isBusy && title.isNotBlank() && openingMessage.isNotBlank(),
                            modifier = Modifier.testTag("capsule_composer_save_btn")
                        ) {
                            Text("Segel Kapsul")
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isBusy) {
                    item {
                        SoftBlushCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(progressLabel ?: "Menyimpan kapsul ke Cloud...")
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Kapsul (mis. Untuk Alshamira saat Masuk SD)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("capsule_title_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = openingMessage,
                        onValueChange = { openingMessage = it },
                        label = { Text("Surat Pembuka dari Ayah & Bunda") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("capsule_opening_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = closingPrayer,
                        onValueChange = { closingPrayer = it },
                        label = { Text("Doa Penutup (opsional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Kapan Kapsul Bisa Dibuka?", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        val presets = listOf(
                            "Saat 1 Tahun" to 1,
                            "Saat 5 Tahun" to 5,
                            "Saat 7 Tahun" to 7,
                            "Saat 17 Tahun" to 17
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { (label, yrs) ->
                                FilterChip(
                                    selected = targetAgeLabel == label,
                                    onClick = {
                                        targetAgeLabel = label
                                        unlockAtMillis = yearsFromNowMillis(yrs)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = unlockAtMillis }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val picked = Calendar.getInstance().apply {
                                            set(y, m, d, 7, 0, 0)
                                        }
                                        unlockAtMillis = picked.timeInMillis
                                        targetAgeLabel = "Tanggal Pilihan"
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tanggal Buka: ${formatDateId(unlockAtMillis)}")
                        }
                    }
                }

                item {
                    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Mode Segel Kapsul", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        CapsuleSealMode.entries.forEach { mode ->
                            FilterChip(
                                selected = sealMode == mode,
                                onClick = { sealMode = mode },
                                label = { Text(mode.labelId) },
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            Text(
                                text = mode.subtitleId,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }

                item {
                    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Audio / Nyanyian Latar Story (Opsional)", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    if (bgmRecorder.isRecording) {
                                        val res = bgmRecorder.stopAndReturn()
                                        if (res != null) {
                                            bgmFile?.delete()
                                            bgmFile = res.first
                                        }
                                    } else {
                                        val ok = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (ok) {
                                            micPermissionError = null
                                            if (bgmRecorder.startRecording()) bgmSeconds = 0
                                        } else {
                                            bgmMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                enabled = !isBusy
                            ) {
                                Icon(
                                    imageVector = if (bgmRecorder.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when {
                                        bgmRecorder.isRecording -> "Stop (${bgmSeconds}d)"
                                        bgmFile != null -> "Rekam Ulang Latar"
                                        else -> "Rekam Suara Latar"
                                    }
                                )
                            }
                            if (bgmFile != null) {
                                StatusPill(label = "Audio siap")
                            }
                        }
                        if (micPermissionError != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(micPermissionError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Slide Media & Cerita (${draftSlides.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (driveConnected) "Foto, Video, Suara & Dokumen siap diunggah" else "Foto, Suara & Dokumen kecil langsung ke Cloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showAddSlideDialog = true },
                            enabled = !isBusy && draftSlides.size < 45,
                            modifier = Modifier.testTag("capsule_add_slide_btn")
                        ) {
                            Text("+ Slide")
                        }
                    }
                }

                itemsIndexed(draftSlides, key = { _, s -> s.localId }) { index, slide ->
                    val kind = slide.kind
                    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(label = "Slide ${index + 1} • ${kind.labelId}")
                            IconButton(
                                onClick = {
                                    slide.localAudioFile?.delete()
                                    draftSlides.removeAt(index)
                                },
                                enabled = !isBusy
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus slide")
                            }
                        }
                        if (!slide.fileName.isNullOrBlank()) {
                            Text(slide.fileName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(slide.captionText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    if (showAddSlideDialog) {
        AddSingleCapsuleSlideDialog(
            onDismiss = { showAddSlideDialog = false },
            onAddSlide = { draft ->
                draftSlides += draft
                showAddSlideDialog = false
            }
        )
    }
}

@Composable
fun AddSingleCapsuleSlideDialog(
    onDismiss: () -> Unit,
    onAddSlide: (DraftCapsuleSlide) -> Unit
) {
    val context = LocalContext.current
    var kind by remember { mutableStateOf(CapsuleSlideKind.PHOTO) }
    var caption by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pickedLabel by remember { mutableStateOf<String?>(null) }
    var recordedAudio by remember { mutableStateOf<Pair<File, Int>?>(null) }
    var recSeconds by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }

    val recorder = remember(context) { ChatAudioRecorder(context) }

    DisposableEffect(Unit) {
        onDispose { recorder.stopAndDiscard() }
    }

    LaunchedEffect(recorder.isRecording) {
        while (recorder.isRecording) {
            delay(1000L)
            recSeconds += 1
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedLabel = "Foto terpilih"
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedLabel = "Video terpilih (perlu Drive saat segel)"
        }
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedLabel = "Dokumen / PDF terpilih"
        }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            notice = null
            if (recorder.startRecording()) recSeconds = 0
        } else {
            notice = "Izin mikrofon dibutuhkan untuk merekam slide suara."
        }
    }

    AlertDialog(
        onDismissRequest = {
            recordedAudio?.first?.delete()
            onDismiss()
        },
        title = { Text("Tambah Slide Kapsul") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CapsuleSlideKind.entries) { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = {
                                kind = option
                                pickedUri = null
                                pickedLabel = null
                                recordedAudio?.first?.delete()
                                recordedAudio = null
                                notice = null
                            },
                            label = { Text(option.labelId) }
                        )
                    }
                }

                when (kind) {
                    CapsuleSlideKind.TEXT -> Unit
                    CapsuleSlideKind.PHOTO -> {
                        AssistChip(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null) },
                            label = { Text(pickedLabel ?: "Pilih Foto dari Galeri") }
                        )
                    }
                    CapsuleSlideKind.VIDEO -> {
                        AssistChip(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            leadingIcon = { Icon(Icons.Filled.Videocam, contentDescription = null) },
                            label = { Text(pickedLabel ?: "Pilih Video Kenangan") }
                        )
                    }
                    CapsuleSlideKind.DOCUMENT -> {
                        AssistChip(
                            onClick = { docPicker.launch(arrayOf("application/pdf", "image/*", "*/*")) },
                            leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                            label = { Text(pickedLabel ?: "Pilih PDF / Surat / Dokumen") }
                        )
                    }
                    CapsuleSlideKind.VOICE -> {
                        AssistChip(
                            onClick = {
                                if (recorder.isRecording) {
                                    recordedAudio = recorder.stopAndReturn()
                                    if (recordedAudio == null) notice = "Rekaman terlalu pendek."
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        if (recorder.startRecording()) recSeconds = 0
                                    } else {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    if (recorder.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text(
                                    when {
                                        recorder.isRecording -> "Stop Rekam (${recSeconds}d)"
                                        recordedAudio != null -> "Suara siap (${recordedAudio?.second}d) • Rekam Ulang"
                                        else -> "Rekam Suara Slide"
                                    }
                                )
                            }
                        )
                    }
                }

                if (notice != null) {
                    Text(notice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Kata-kata / cerita untuk slide ini") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val ready = when (kind) {
                CapsuleSlideKind.TEXT -> caption.isNotBlank()
                CapsuleSlideKind.VOICE -> recordedAudio != null
                else -> pickedUri != null
            }
            Button(
                onClick = {
                    val draft = DraftCapsuleSlide(
                        kind = kind,
                        captionText = caption.trim().ifBlank { "Kenangan spesial untuk Alshamira 💕" },
                        uri = pickedUri,
                        localAudioFile = recordedAudio?.first,
                        fileName = pickedLabel,
                        durationSec = recordedAudio?.second
                    )
                    onAddSlide(draft)
                },
                enabled = ready
            ) {
                Text("Tambahkan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    recordedAudio?.first?.delete()
                    onDismiss()
                }
            ) {
                Text("Batal")
            }
        }
    )
}

private fun yearsFromNowMillis(years: Int): Long {
    return Calendar.getInstance().apply {
        add(Calendar.YEAR, years)
        set(Calendar.HOUR_OF_DAY, 7)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
    }.timeInMillis
}
