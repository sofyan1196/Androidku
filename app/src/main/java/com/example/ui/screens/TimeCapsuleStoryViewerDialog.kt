package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.core.formatDateId
import com.example.core.safeEnumValue
import com.example.data.model.AlshamiraTimeCapsule
import com.example.data.model.CapsuleSlideKind
import com.example.data.model.TimeCapsuleSlide
import com.example.ui.components.AnimatedVoiceWaveform
import com.example.ui.components.CelebrationHaptics
import com.example.ui.components.ChatAudioPlayer
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun TimeCapsuleStoryViewerDialog(
    capsule: AlshamiraTimeCapsule,
    slides: List<TimeCapsuleSlide>,
    isBusy: Boolean,
    onResolveSlideFile: suspend (TimeCapsuleSlide) -> File?,
    onResolveBgmFile: suspend () -> File?,
    onExportPdf: () -> Unit,
    onAddSlideClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val totalPages = 1 + slides.size
    val pagerState = rememberPagerState(pageCount = { totalPages })

    val bgmPlayer = remember { ChatAudioPlayer() }
    val slideAudioPlayer = remember { ChatAudioPlayer() }
    var bgmFile by remember { mutableStateOf<File?>(null) }
    var bgmMuted by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            bgmPlayer.stop()
            slideAudioPlayer.stop()
        }
    }

    LaunchedEffect(capsule.id) {
        val loaded = onResolveBgmFile()
        bgmFile = loaded
        if (loaded != null && !bgmMuted) {
            bgmPlayer.togglePlay("bgm_${capsule.id}", loaded)
        }
    }

    LaunchedEffect(slideAudioPlayer.isPlaying, slideAudioPlayer.activeChatId) {
        while (slideAudioPlayer.isPlaying) {
            slideAudioPlayer.refreshProgress()
            delay(180L)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Story progress bars
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(totalPages) { index ->
                        val active = index <= pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                )
                        )
                    }
                }

                // Header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = capsule.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${capsule.authorName} (${capsule.authorRole}) • ${capsule.targetAgeLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (bgmFile != null) {
                            IconButton(
                                onClick = {
                                    bgmMuted = !bgmMuted
                                    val file = bgmFile ?: return@IconButton
                                    if (bgmMuted) {
                                        bgmPlayer.stop()
                                    } else {
                                        bgmPlayer.togglePlay("bgm_${capsule.id}", file)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (bgmMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                    contentDescription = if (bgmMuted) "Aktifkan suara latar" else "Bisukan suara latar",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("capsule_viewer_close")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup story")
                        }
                    }
                }

                // Swipeable Story Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    if (page == 0) {
                        CapsuleOpeningLetterPage(capsule = capsule, slideCount = slides.size)
                    } else {
                        val slide = slides[page - 1]
                        CapsuleSlideStoryPage(
                            slide = slide,
                            slideNumber = page,
                            totalSlides = slides.size,
                            slideAudioPlayer = slideAudioPlayer,
                            onResolveSlideFile = onResolveSlideFile
                        )
                    }
                }

                // Bottom Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            CelebrationHaptics.triggerSoftTap(context)
                            onExportPdf()
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("capsule_export_pdf_btn")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan PDF")
                    }
                    Button(
                        onClick = {
                            CelebrationHaptics.triggerSoftTap(context)
                            onAddSlideClick()
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("capsule_viewer_add_slide_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Slide")
                    }
                }
            }
        }
    }
}

@Composable
private fun CapsuleOpeningLetterPage(
    capsule: AlshamiraTimeCapsule,
    slideCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SoftBlushCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ) {
            StatusPill(
                label = "Surat Pembuka • ${formatDateId(capsule.unlockAtMillis)}",
                icon = Icons.Filled.AutoAwesome
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = capsule.openingMessage,
                style = MaterialTheme.typography.bodyLarge
            )
            if (!capsule.closingPrayer.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Doa & Harapan:\n\"${capsule.closingPrayer}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = if (slideCount > 0) "Geser ke kiri untuk melihat $slideCount slide media kenangan →"
            else "Ketuk 'Tambah Slide' di bawah untuk melampirkan foto, video, suara, atau dokumen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CapsuleSlideStoryPage(
    slide: TimeCapsuleSlide,
    slideNumber: Int,
    totalSlides: Int,
    slideAudioPlayer: ChatAudioPlayer,
    onResolveSlideFile: suspend (TimeCapsuleSlide) -> File?
) {
    val context = LocalContext.current
    val kind = safeEnumValue(slide.mediaKind, CapsuleSlideKind.TEXT)
    var resolvedFile by remember(slide.id) { mutableStateOf<File?>(null) }
    var isLoading by remember(slide.id) { mutableStateOf(kind != CapsuleSlideKind.TEXT) }

    LaunchedEffect(slide.id) {
        if (kind == CapsuleSlideKind.TEXT) {
            isLoading = false
        } else {
            isLoading = true
            resolvedFile = onResolveSlideFile(slide)
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(label = "Slide $slideNumber dari $totalSlides • ${kind.labelId}")
            if (!slide.fileName.isNullOrBlank()) {
                Text(
                    text = slide.fileName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (kind) {
            CapsuleSlideKind.TEXT -> Unit

            CapsuleSlideKind.PHOTO -> {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (resolvedFile != null) {
                    AsyncImage(
                        model = resolvedFile,
                        contentDescription = slide.captionText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            CapsuleSlideKind.VIDEO -> {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(8.dp))
                            Text("Memuat video kenangan dari Drive...")
                        }
                    }
                } else if (resolvedFile != null) {
                    val fileUri = Uri.fromFile(resolvedFile)
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(fileUri)
                                requestFocus()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                } else {
                    Text(
                        text = "Video belum dapat dimuat saat ini. Pastikan koneksi internet aktif.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            CapsuleSlideKind.VOICE -> {
                SoftBlushCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    val isActive = slideAudioPlayer.activeChatId == slide.id
                    val playing = isActive && slideAudioPlayer.isPlaying
                    val progress = if (isActive && slideAudioPlayer.durationMs > 0) {
                        (slideAudioPlayer.currentPositionMs.toFloat() / slideAudioPlayer.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                val f = resolvedFile
                                if (f != null) {
                                    CelebrationHaptics.triggerSoftTap(context)
                                    slideAudioPlayer.togglePlay(slide.id, f)
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(
                                        imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (playing) "Jeda" else "Putar suara",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        AnimatedVoiceWaveform(
                            isPlaying = playing,
                            progressFraction = progress,
                            activeColor = MaterialTheme.colorScheme.primary,
                            inactiveColor = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${slide.durationSec ?: 1}d", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            CapsuleSlideKind.DOCUMENT -> {
                SoftBlushCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slide.fileName ?: "Dokumen Kenangan", style = MaterialTheme.typography.titleSmall)
                            Text("Lampiran arsip untuk Alshamira", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val file = resolvedFile
                            if (file == null) {
                                Toast.makeText(context, "Berkas dokumen sedang dimuat atau tidak tersedia.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            runCatching {
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, slide.mimeType ?: "application/pdf")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Buka Dokumen Kapsul"))
                            }.onFailure {
                                Toast.makeText(context, "Tidak ada aplikasi pembuka berkas di perangkat ini.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !isLoading && resolvedFile != null,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isLoading) "Menyiapkan Berkas..." else "Buka Dokumen")
                    }
                }
            }
        }

        SoftBlushCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Text(
                text = slide.captionText.ifBlank { "Kenangan indah untuk Alshamira 💕" },
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
