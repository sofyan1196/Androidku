package com.example.ui.components

import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.ChatMessageType
import com.example.data.model.CoupleChatMessage
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

data class CoupleMoodOption(
    val emoji: String,
    val label: String
)

val COUPLE_MOOD_OPTIONS = listOf(
    CoupleMoodOption("🥰", "Kangen Kamu"),
    CoupleMoodOption("☕", "Lagi Santai"),
    CoupleMoodOption("💼", "Lagi Kerja"),
    CoupleMoodOption("🤱", "Sama Alshamira"),
    CoupleMoodOption("🤲", "Doain Ya"),
    CoupleMoodOption("🍽️", "Lapar Nih"),
    CoupleMoodOption("🥳", "Lagi Happy!"),
    CoupleMoodOption("😴", "Ngantuk Berat")
)

val DATE_INVITE_PRESETS = listOf(
    "Ngopi Berdua ☕" to "Malam ini jam 20.00",
    "Makan Malam Romantis 🕯️" to "Sabtu malam jam 19.00",
    "Jalan Sore & Es Krim 🌅" to "Sore ini jam 17.00",
    "Nonton Film Berdua 🎬" to "Setelah Alshamira tidur"
)

val DAILY_ROMANTIC_QUESTIONS = listOf(
    "Hal kecil apa yang aku lakukan minggu ini dan diam-diam bikin kamu tersenyum?",
    "Kalau kita punya waktu 3 jam berdua bebas tugas besok, kegiatan apa yang paling kamu mau?",
    "Momen apa bersama Alshamira akhir-akhir ini yang paling kamu syukuri?",
    "Makanan atau minuman apa yang paling pengin kamu nikmati bareng minggu ini?",
    "Satu doa atau harapan manis apa yang lagi kamu simpan buat keluarga kecil kita?",
    "Lagu atau kenangan lama kita apa yang kalau diingat masih bikin hati hangat?",
    "Apa bentuk perhatian sederhana dariku yang paling bikin kamu merasa disayang?",
    "Tempat impian mana yang ingin banget kita datangi bertiga tahun ini?"
)

@Composable
fun CoupleChatRichBubbleBody(
    message: CoupleChatMessage,
    familyId: String,
    isMine: Boolean,
    audioPlayer: ChatAudioPlayer,
    resolveMediaFile: suspend (CoupleChatMessage, String) -> File?,
    onOpenPhoto: (Any) -> Unit,
    onRespondDateInvite: (chatId: String, accept: Boolean) -> Unit,
    onReplyQuestion: (CoupleChatMessage) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    when (message.messageType) {
        ChatMessageType.PHOTO.name -> {
            var resolvedFile by remember(message.id, message.mediaDriveFileId) { mutableStateOf<File?>(null) }
            val inlineBytes = remember(message.inlineMediaData) {
                message.inlineMediaData?.let { raw ->
                    runCatching { Base64.decode(raw, Base64.DEFAULT) }.getOrNull()
                }
            }
            LaunchedEffect(message.id, message.mediaDriveFileId) {
                if (!message.mediaDriveFileId.isNullOrBlank() || resolvedFile == null) {
                    resolvedFile = resolveMediaFile(message, "jpg")
                }
            }
            val model: Any? = resolvedFile ?: inlineBytes
            if (model != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 230.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenPhoto(model) }
                ) {
                    AsyncImage(
                        model = model,
                        contentDescription = message.message,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                    }
                }
            }
            if (message.message.isNotBlank() && message.message != "Mengirim foto kenangan 📷💕") {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        ChatMessageType.VOICE.name -> {
            var isLoadingAudio by remember(message.id) { mutableStateOf(false) }
            val isThisActive = audioPlayer.activeChatId == message.id
            val isThisPlaying = isThisActive && audioPlayer.isPlaying
            val totalSec = (message.mediaDurationSec ?: (audioPlayer.durationMs / 1000)).coerceAtLeast(1)
            val progressFraction = if (isThisActive && audioPlayer.durationMs > 0) {
                (audioPlayer.currentPositionMs.toFloat() / audioPlayer.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val displaySec = if (isThisActive && audioPlayer.currentPositionMs > 0) {
                (audioPlayer.currentPositionMs / 1000).coerceAtLeast(0)
            } else totalSec
            val formattedTime = String.format(Locale.US, "%02d:%02d", displaySec / 60, displaySec % 60)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            if (isLoadingAudio) return@Surface
                            coroutineScope.launch {
                                isLoadingAudio = true
                                val audioFile = resolveMediaFile(message, "m4a")
                                isLoadingAudio = false
                                if (audioFile != null) {
                                    audioPlayer.togglePlay(message.id, audioFile)
                                }
                            }
                        },
                        shape = CircleShape,
                        color = if (isThisPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("voice_play_button_${message.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoadingAudio) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isThisPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isThisPlaying) "Jeda pesan suara" else "Putar pesan suara",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        AnimatedVoiceWaveform(
                            isPlaying = isThisPlaying,
                            progressFraction = progressFraction,
                            activeColor = MaterialTheme.colorScheme.secondary,
                            inactiveColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            onSeek = { frac -> audioPlayer.seekToFraction(message.id, frac) }
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pesan Suara • $formattedTime",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                onClick = { audioPlayer.togglePlaybackSpeed() },
                                shape = RoundedCornerShape(50),
                                color = if (audioPlayer.playbackSpeed > 1.2f) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                                },
                                modifier = Modifier.testTag("voice_speed_${message.id}")
                            ) {
                                Text(
                                    text = if (audioPlayer.playbackSpeed > 1.2f) "1.5x" else "1x",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        ChatMessageType.STICKER.name -> {
            CoupleStickerVisual(
                stickerId = message.stickerId,
                fallbackText = message.message,
                isMine = isMine
            )
        }

        ChatMessageType.DATE_INVITE.name -> {
            val status = message.inviteStatus ?: "PENDING"
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Ajakan Kencan Berdua 💌",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = message.inviteTitle ?: message.message,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!message.inviteSchedule.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = message.inviteSchedule,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (message.message.isNotBlank()) {
                        Text(
                            text = message.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    when (status) {
                        "ACCEPTED" -> {
                            StatusPill(
                                label = "Disetujui oleh ${message.inviteRespondedBy ?: "Pasangan"} 💕",
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                icon = Icons.Filled.CheckCircle
                            )
                        }
                        "RESCHEDULE" -> {
                            StatusPill(
                                label = "Minta Atur Ulang Jadwal 📅",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                icon = Icons.Filled.CalendarMonth
                            )
                        }
                        else -> {
                            if (!isMine) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onRespondDateInvite(message.id, true) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("date_invite_accept_${message.id}")
                                    ) {
                                        Text("Mau Banget! 💕", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = { onRespondDateInvite(message.id, false) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("date_invite_reschedule_${message.id}")
                                    ) {
                                        Text("Atur Ulang", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else {
                                Text(
                                    text = "Menunggu jawaban manis dari pasangan ✨",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        ChatMessageType.DAILY_QUESTION.name -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Quiz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Pertanyaan Romantis Hari Ini ✨",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Text(
                        text = message.message,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = { onReplyQuestion(message) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Reply,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Jawab Yuk 💬", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        else -> {
            val isLoveNote = message.messageType == ChatMessageType.LOVE_NOTE.name
            Text(
                text = message.message,
                style = if (isLoveNote) {
                    MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic)
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoupleMoodPickerDialog(
    currentEmoji: String,
    onDismiss: () -> Unit,
    onSelectMood: (emoji: String, label: String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bagaimana Perasaanmu Sekarang?") },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                COUPLE_MOOD_OPTIONS.forEach { option ->
                    val selected = option.emoji == currentEmoji
                    Surface(
                        onClick = {
                            onSelectMood(option.emoji, option.label)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = if (selected) BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(option.emoji, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateInviteComposerDialog(
    onDismiss: () -> Unit,
    onSendInvite: (title: String, schedule: String, note: String) -> Unit
) {
    var title by remember { mutableStateOf(DATE_INVITE_PRESETS.first().first) }
    var schedule by remember { mutableStateOf(DATE_INVITE_PRESETS.first().second) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text("Buat Ajakan Kencan 💌")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DATE_INVITE_PRESETS.forEach { (presetTitle, presetTime) ->
                        AssistChip(
                            onClick = {
                                title = presetTitle
                                schedule = presetTime
                            },
                            label = { Text(presetTitle, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Rencana Kencan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { if (it.length <= 120) schedule = it },
                    label = { Text("Kapan? (Mis. Malam ini jam 20.00)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 300) note = it },
                    label = { Text("Pesan Manis (opsional)") },
                    placeholder = { Text("Yuk santai berdua sebentar sayang...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSendInvite(title, schedule, note)
                    onDismiss()
                },
                enabled = title.isNotBlank()
            ) {
                Text("Kirim Undangan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun DailyQuestionPickerDialog(
    onDismiss: () -> Unit,
    onSendQuestion: (String) -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var customText by remember { mutableStateOf(DAILY_ROMANTIC_QUESTIONS[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(8.dp))
                Text("Pertanyaan Romantis")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Kirim pertanyaan hangat untuk dijawab berdua:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = customText,
                    onValueChange = { if (it.length <= 400) customText = it },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        index = (index + 1) % DAILY_ROMANTIC_QUESTIONS.size
                        customText = DAILY_ROMANTIC_QUESTIONS[index]
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Acak Pertanyaan Lain")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSendQuestion(customText)
                    onDismiss()
                },
                enabled = customText.isNotBlank()
            ) {
                Text("Kirim Kartu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun PhotoCaptionConfirmDialog(
    photoUri: Uri,
    onDismiss: () -> Unit,
    onConfirmSend: (caption: String) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kirim Foto ke Pasangan 📷") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Pratinjau foto",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 300) caption = it },
                    label = { Text("Tulis keterangan (opsional)") },
                    placeholder = { Text("Lagi kangen kamu nih...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmSend(caption)
                    onDismiss()
                }
            ) {
                Text("Kirim Foto")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun FullscreenChatPhotoDialog(
    model: Any,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.94f),
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = model,
                    contentDescription = "Foto penuh",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Tutup foto",
                        tint = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            }
        }
    }
}
