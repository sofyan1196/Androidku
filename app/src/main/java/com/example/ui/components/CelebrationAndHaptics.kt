package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.WarmAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object CelebrationHaptics {
    private fun vibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun triggerSoftTap(context: Context) {
        val vib = vibrator(context) ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(22L, 95))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(22L)
            }
        }
    }

    fun triggerCelebration(context: Context) {
        val vib = vibrator(context) ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            val timings = longArrayOf(0L, 45L, 55L, 65L, 65L, 95L)
            val amps = intArrayOf(0, 120, 0, 175, 0, 225)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    fun triggerLockedBuzz(context: Context) {
        val vib = vibrator(context) ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            val timings = longArrayOf(0L, 35L, 40L, 35L)
            val amps = intArrayOf(0, 110, 0, 110)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }
}

private data class ConfettiPiece(
    var xFraction: Float,
    var yFraction: Float,
    var vx: Float,
    var vy: Float,
    var widthDp: Float,
    var heightDp: Float,
    var rotation: Float,
    var vRot: Float,
    var alpha: Float,
    var lifeSeconds: Float,
    var maxLifeSeconds: Float,
    var shapeType: Int,
    var colorIndex: Int
)

@Composable
fun ConfettiCelebrationOverlay(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    val pieces = remember { mutableStateListOf<ConfettiPiece>() }

    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        repeat(64) { idx ->
            val angle = -PI.toFloat() * (0.15f + Random.nextFloat() * 0.7f)
            val speed = 0.45f + Random.nextFloat() * 0.65f
            pieces.add(
                ConfettiPiece(
                    xFraction = 0.5f + (Random.nextFloat() - 0.5f) * 0.25f,
                    yFraction = 0.48f + (Random.nextFloat() - 0.5f) * 0.14f,
                    vx = cos(angle) * speed * 0.68f + (Random.nextFloat() - 0.5f) * 0.25f,
                    vy = sin(angle) * speed * 0.85f - 0.12f,
                    widthDp = 6f + Random.nextFloat() * 7f,
                    heightDp = 9f + Random.nextFloat() * 8f,
                    rotation = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 280f,
                    alpha = 1f,
                    lifeSeconds = 0f,
                    maxLifeSeconds = 2.0f + Random.nextFloat() * 1.1f,
                    shapeType = idx % 3,
                    colorIndex = idx % 5
                )
            )
        }
        if (pieces.size > 140) {
            pieces.removeRange(0, pieces.size - 140)
        }
    }

    LaunchedEffect(pieces.isNotEmpty()) {
        var lastNanos = 0L
        while (pieces.isNotEmpty()) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                } else {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastNanos = frameNanos
                    val iterator = pieces.listIterator()
                    while (iterator.hasNext()) {
                        val p = iterator.next()
                        p.lifeSeconds += dt
                        if (p.lifeSeconds >= p.maxLifeSeconds) {
                            iterator.remove()
                        } else {
                            p.xFraction += p.vx * dt
                            p.yFraction += p.vy * dt
                            p.vy += 0.68f * dt
                            p.vx *= 0.992f
                            p.rotation += p.vRot * dt
                            val progress = p.lifeSeconds / p.maxLifeSeconds
                            p.alpha = (1f - progress * progress).coerceIn(0f, 1f)
                        }
                    }
                }
            }
        }
    }

    if (pieces.isEmpty()) return

    val c0 = MaterialTheme.colorScheme.primary
    val c1 = MaterialTheme.colorScheme.secondary
    val c2 = MaterialTheme.colorScheme.tertiary
    val c3 = MaterialTheme.colorScheme.primaryContainer
    val c4 = WarmAmber

    Canvas(modifier = modifier.fillMaxSize()) {
        pieces.forEach { p ->
            val baseColor = when (p.colorIndex) {
                0 -> c0
                1 -> c1
                2 -> c2
                3 -> c3
                else -> c4
            }
            val color = baseColor.copy(alpha = p.alpha * 0.95f)
            val center = Offset(p.xFraction * size.width, p.yFraction * size.height)
            val w = p.widthDp.dp.toPx()
            val h = p.heightDp.dp.toPx()
            rotate(degrees = p.rotation, pivot = center) {
                when (p.shapeType) {
                    0 -> drawCircle(color = color, radius = w * 0.5f, center = center)
                    1 -> drawRoundRect(
                        color = color,
                        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    else -> drawRoundRect(
                        color = color,
                        topLeft = Offset(center.x - w * 0.8f, center.y - h * 0.25f),
                        size = Size(w * 1.6f, h * 0.5f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }
    }
}
