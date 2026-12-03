package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.core.formatDateId
import com.example.data.model.AlshamiraTimeCapsule
import com.example.data.model.CapsuleSealMode
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.model.TimeCapsuleSlide
import com.example.ui.components.CelebrationHaptics
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SoftSageContainer
import com.example.ui.viewmodel.TimeCapsuleAndVoiceViewModel
import java.util.concurrent.TimeUnit

@Composable
fun TimeCapsuleScreen(
    family: Family,
    member: FamilyMember,
    capsulesState: UiState<List<AlshamiraTimeCapsule>>,
    slidesState: UiState<List<TimeCapsuleSlide>>,
    isBusy: Boolean,
    progressLabel: String?,
    viewModel: TimeCapsuleAndVoiceViewModel,
    onOpenCloudStorage: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showComposer by remember { mutableStateOf(false) }
    var activeViewerCapsule by remember { mutableStateOf<AlshamiraTimeCapsule?>(null) }
    var addSlideTargetCapsule by remember { mutableStateOf<AlshamiraTimeCapsule?>(null) }
    var lockedNoticeCapsule by remember { mutableStateOf<AlshamiraTimeCapsule?>(null) }
    var deleteCandidate by remember { mutableStateOf<AlshamiraTimeCapsule?>(null) }
    var driveRequiredPrompt by remember { mutableStateOf<String?>(null) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    val allSlides = (slidesState as? UiState.Success)?.data.orEmpty()
    val slidesByCapsule = remember(allSlides) {
        allSlides.groupBy { it.capsuleId }
            .mapValues { (_, list) -> list.sortedBy { it.slideIndex } }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                ModuleTopBar(
                    title = "Kapsul Waktu Alshamira",
                    subtitle = "Surat, foto, video & suara untuk masa depan",
                    onBack = onBack
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        showComposer = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("time_capsule_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Tulis kapsul waktu baru")
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SoftBlushCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = SoftSageContainer.copy(alpha = 0.65f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = "Tersimpan di Cloud",
                                tint = SageSuccess
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tersimpan Aman di Cloud ☁️",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Walau aplikasi terhapus atau ganti HP, seluruh surat dan slide Alshamira tetap aman di Cloud keluarga saat login kembali.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                when (capsulesState) {
                    is UiState.Loading -> item { LoadingStateBox("Membuka brankas kapsul waktu...") }
                    is UiState.Error -> item { ErrorStateCard(capsulesState.message) }
                    is UiState.Success -> {
                        val capsules = capsulesState.data
                        val now = System.currentTimeMillis()
                        val unlockedCount = capsules.count {
                            it.unlockAtMillis <= now || it.sealMode == CapsuleSealMode.PRATINJAU_ORTU.name
                        }

                        if (capsules.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SoftBlushCard(modifier = Modifier.weight(1f)) {
                                        Text("${capsules.size}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                                        Text("Total Kapsul", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    SoftBlushCard(modifier = Modifier.weight(1f)) {
                                        Text("$unlockedCount", style = MaterialTheme.typography.headlineSmall, color = SageSuccess)
                                        Text("Siap Dibuka", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    SoftBlushCard(modifier = Modifier.weight(1f)) {
                                        Text("${capsules.size - unlockedCount}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                                        Text("Tersegel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        if (capsules.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "Belum ada kapsul waktu untuk Alshamira",
                                    description = "Ketuk + di kanan bawah untuk menyegel surat, foto, suara, atau video kenangan untuk dibuka bertahun-tahun mendatang.",
                                    showIllustration = true
                                )
                            }
                        } else {
                            items(capsules, key = { it.id }) { capsule ->
                                val timeReached = capsule.unlockAtMillis <= now
                                val canPreview = capsule.sealMode == CapsuleSealMode.PRATINJAU_ORTU.name
                                val canOpen = timeReached || canPreview
                                val capsuleSlides = slidesByCapsule[capsule.id].orEmpty()
                                val daysLeft = ((capsule.unlockAtMillis - now).coerceAtLeast(0L) / TimeUnit.DAYS.toMillis(1L)) + 1L

                                SoftBlushCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("capsule_card_${capsule.id}"),
                                    containerColor = if (timeReached) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surface,
                                    onClick = {
                                        if (canOpen) {
                                            CelebrationHaptics.triggerCelebration(context)
                                            confettiTrigger += 1
                                            viewModel.markCapsuleOpened(capsule)
                                            activeViewerCapsule = capsule
                                        } else {
                                            CelebrationHaptics.triggerLockedBuzz(context)
                                            lockedNoticeCapsule = capsule
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            label = when {
                                                timeReached -> "Terbuka • ${capsule.targetAgeLabel}"
                                                canPreview -> "Pratinjau Ortu • ${capsule.targetAgeLabel}"
                                                else -> "Tersegel • $daysLeft hari lagi"
                                            },
                                            containerColor = if (timeReached) SoftSageContainer else MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = if (timeReached) SageSuccess else MaterialTheme.colorScheme.onPrimaryContainer,
                                            icon = if (canOpen) Icons.Filled.LockOpen else Icons.Filled.Lock
                                        )
                                        IconButton(onClick = { deleteCandidate = capsule }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus kapsul")
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = capsule.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Dari ${capsule.authorName} (${capsule.authorRole}) • Buka: ${formatDateId(capsule.unlockAtMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusPill(
                                            label = "${maxOf(capsule.slideCount, capsuleSlides.size)} Slide Story",
                                            icon = Icons.Filled.AutoAwesome
                                        )
                                        if (!canOpen) {
                                            StatusPill(
                                                label = "Ketuk untuk cek segel",
                                                icon = Icons.Filled.Schedule
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ConfettiCelebrationOverlay(trigger = confettiTrigger)
    }

    if (showComposer) {
        TimeCapsuleComposerDialog(
            isBusy = isBusy,
            progressLabel = progressLabel,
            driveConnected = family.driveConnected,
            onDismiss = { showComposer = false },
            onCreateCapsule = { title, opening, prayer, unlockMillis, ageLabel, mode, bgmFile, drafts ->
                viewModel.createCapsuleWithSlides(
                    context = context,
                    family = family,
                    member = member,
                    title = title,
                    openingMessage = opening,
                    closingPrayer = prayer,
                    unlockAtMillis = unlockMillis,
                    targetAgeLabel = ageLabel,
                    sealMode = mode,
                    bgmAudioFile = bgmFile,
                    draftSlides = drafts,
                    onSuccess = {
                        showComposer = false
                        CelebrationHaptics.triggerCelebration(context)
                        confettiTrigger += 1
                    },
                    onRequiresDrive = { reason ->
                        driveRequiredPrompt = reason
                    }
                )
            }
        )
    }

    activeViewerCapsule?.let { capsule ->
        val slides = slidesByCapsule[capsule.id].orEmpty()
        TimeCapsuleStoryViewerDialog(
            capsule = capsule,
            slides = slides,
            isBusy = isBusy,
            onResolveSlideFile = { slide -> viewModel.resolveSlideMediaFile(context, family.id, slide) },
            onResolveBgmFile = { viewModel.resolveBgmFile(context, family.id, capsule) },
            onExportPdf = { viewModel.exportCapsulePdf(context, capsule, slides) },
            onAddSlideClick = { addSlideTargetCapsule = capsule },
            onDismiss = { activeViewerCapsule = null }
        )
    }

    addSlideTargetCapsule?.let { target ->
        val currentCount = maxOf(target.slideCount, slidesByCapsule[target.id]?.size ?: 0)
        AddSingleCapsuleSlideDialog(
            onDismiss = { addSlideTargetCapsule = null },
            onAddSlide = { draft ->
                addSlideTargetCapsule = null
                viewModel.appendSlideToCapsule(
                    context = context,
                    family = family,
                    capsule = target,
                    currentSlideCount = currentCount,
                    draft = draft,
                    onSuccess = {
                        CelebrationHaptics.triggerCelebration(context)
                        confettiTrigger += 1
                    },
                    onRequiresDrive = { reason ->
                        driveRequiredPrompt = reason
                    }
                )
            }
        )
    }

    lockedNoticeCapsule?.let { cap ->
        AlertDialog(
            onDismissRequest = { lockedNoticeCapsule = null },
            title = { Text("Kapsul Masih Tersegel Ketat 🔒") },
            text = {
                Text(
                    "Kapsul \"${cap.title}\" dijadwalkan terbuka untuk ${cap.targetAgeLabel} pada ${formatDateId(cap.unlockAtMillis)}.\n\nKapsul tetap aman tersimpan di Cloud menanti hari spesialnya!"
                )
            },
            confirmButton = {
                Button(onClick = { lockedNoticeCapsule = null }) { Text("Mengerti") }
            }
        )
    }

    driveRequiredPrompt?.let { reason ->
        AlertDialog(
            onDismissRequest = { driveRequiredPrompt = null },
            title = { Text("Perlu Google Drive Keluarga") },
            text = { Text(reason) },
            confirmButton = {
                Button(onClick = {
                    driveRequiredPrompt = null
                    showComposer = false
                    activeViewerCapsule = null
                    onOpenCloudStorage()
                }) { Text("Hubungkan Drive") }
            },
            dismissButton = {
                TextButton(onClick = { driveRequiredPrompt = null }) { Text("Nanti") }
            }
        )
    }

    deleteCandidate?.let { victim ->
        val slides = slidesByCapsule[victim.id].orEmpty()
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus Kapsul Waktu?") },
            text = { Text("Kapsul \"${victim.title}\" beserta ${slides.size} slide di dalamnya akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTimeCapsule(victim, slides)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }
}
