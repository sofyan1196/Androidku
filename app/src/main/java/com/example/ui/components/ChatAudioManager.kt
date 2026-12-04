package com.example.ui.components

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import java.io.File

class ChatAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startedAtMillis: Long = 0L

    var isRecording by mutableStateOf(false)
        private set

    fun startRecording(): Boolean {
        stopAndDiscard()
        return try {
            val outDir = File(context.cacheDir, "couple_voice_rec").apply { mkdirs() }
            val outFile = File(outDir, "voice_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(22050)
                setAudioEncodingBitRate(24000)
                setMaxDuration(45_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outFile
            startedAtMillis = System.currentTimeMillis()
            isRecording = true
            true
        } catch (_: Exception) {
            stopAndDiscard()
            false
        }
    }

    fun stopAndReturn(): Pair<File, Int>? {
        val file = currentFile
        val elapsedSec = ((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(1)
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        currentFile = null
        isRecording = false
        return if (file != null && file.exists() && file.length() > 512L) {
            file to elapsedSec
        } else {
            file?.delete()
            null
        }
    }

    fun stopAndDiscard() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        currentFile?.delete()
        currentFile = null
        isRecording = false
    }
}

class ChatAudioPlayer {
    private var player: MediaPlayer? = null

    var activeChatId by mutableStateOf<String?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var currentPositionMs by mutableIntStateOf(0)
        private set
    var durationMs by mutableIntStateOf(0)
        private set
    var playbackSpeed by mutableFloatStateOf(1.0f)
        private set

    fun togglePlay(chatId: String, audioFile: File) {
        if (activeChatId == chatId && player != null) {
            val mp = player ?: return
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                applySpeed(mp, playbackSpeed)
                mp.start()
                isPlaying = true
            }
            return
        }
        stop()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                prepare()
                setOnCompletionListener {
                    this@ChatAudioPlayer.isPlaying = false
                    this@ChatAudioPlayer.currentPositionMs = 0
                }
                applySpeed(this, playbackSpeed)
                start()
            }
            player = mp
            activeChatId = chatId
            durationMs = mp.duration.coerceAtLeast(1000)
            currentPositionMs = 0
            isPlaying = true
        }.onFailure {
            stop()
        }
    }

    fun togglePlaybackSpeed(): Float {
        val next = if (playbackSpeed < 1.3f) 1.5f else 1.0f
        playbackSpeed = next
        player?.let { mp ->
            if (isPlaying) {
                applySpeed(mp, next)
            }
        }
        return next
    }

    fun seekToFraction(chatId: String, fraction: Float) {
        if (activeChatId != chatId) return
        val mp = player ?: return
        val targetMs = (durationMs * fraction.coerceIn(0f, 1f)).toInt()
        runCatching {
            mp.seekTo(targetMs)
            currentPositionMs = targetMs
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mp.playbackParams = mp.playbackParams.setSpeed(speed)
            }
        }
    }

    fun refreshProgress() {
        val mp = player ?: return
        if (isPlaying) {
            runCatching {
                currentPositionMs = mp.currentPosition
            }
        }
    }

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        activeChatId = null
        isPlaying = false
        currentPositionMs = 0
        durationMs = 0
    }
}

@Composable
fun AnimatedVoiceWaveform(
    isPlaying: Boolean,
    progressFraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    onSeek: ((Float) -> Unit)? = null
) {
    val heights = remember {
        listOf(0.35f, 0.72f, 0.52f, 0.95f, 0.65f, 0.42f, 0.88f, 0.56f, 0.78f, 0.48f, 0.90f, 0.62f, 0.40f, 0.74f)
    }
    val transition = rememberInfiniteTransition(label = "voice_wave")
    val pulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_pulse"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .let { base ->
                if (onSeek != null) {
                    base.pointerInput(onSeek) {
                        detectTapGestures { offset ->
                            if (size.width > 0) {
                                onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                } else {
                    base
                }
            },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (idx in heights.indices) {
            val baseFraction = heights[idx]
            val barProgress = (idx + 1f) / heights.size
            val filled = barProgress <= progressFraction
            val dynamicScale = if (isPlaying) {
                if (idx % 2 == 0) pulse else (1.8f - pulse).coerceIn(0.6f, 1.2f)
            } else 1f
            val h = (22f * baseFraction * dynamicScale).coerceIn(5f, 24f).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(RoundedCornerShape(50))
                    .background(if (filled || isPlaying) activeColor else inactiveColor)
            )
        }
    }
}
