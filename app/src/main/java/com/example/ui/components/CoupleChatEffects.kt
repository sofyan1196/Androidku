package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class RomanticBurstKind {
    LOVE_RAIN,
    HEARTBEAT_EXPLOSION,
    DATE_CELEBRATION
}

private data class RomanticParticle(
    var xFraction: Float,
    var yFraction: Float,
    var vx: Float,
    var vy: Float,
    var sizeDp: Float,
    var rotation: Float,
    var vRot: Float,
    var alpha: Float,
    var lifeSeconds: Float,
    var maxLifeSeconds: Float,
    var isHeart: Boolean,
    var colorIndex: Int
)

@Composable
fun RomanticParticleOverlay(
    burstTrigger: Int,
    burstKind: RomanticBurstKind,
    modifier: Modifier = Modifier
) {
    val particles = remember { mutableStateListOf<RomanticParticle>() }
    val ambientPhase by rememberInfiniteTransition(label = "ambient_hearts").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )

    LaunchedEffect(burstTrigger) {
        if (burstTrigger <= 0) return@LaunchedEffect
        val count = when (burstKind) {
            RomanticBurstKind.HEARTBEAT_EXPLOSION -> 46
            RomanticBurstKind.DATE_CELEBRATION -> 40
            RomanticBurstKind.LOVE_RAIN -> 30
        }
        repeat(count) { idx ->
            val fromCenter = burstKind == RomanticBurstKind.HEARTBEAT_EXPLOSION
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 0.22f + Random.nextFloat() * 0.45f
            particles.add(
                RomanticParticle(
                    xFraction = if (fromCenter) 0.5f + (Random.nextFloat() - 0.5f) * 0.14f else Random.nextFloat(),
                    yFraction = when (burstKind) {
                        RomanticBurstKind.HEARTBEAT_EXPLOSION -> 0.45f + (Random.nextFloat() - 0.5f) * 0.14f
                        RomanticBurstKind.DATE_CELEBRATION -> 0.85f + Random.nextFloat() * 0.12f
                        RomanticBurstKind.LOVE_RAIN -> -0.04f - Random.nextFloat() * 0.2f
                    },
                    vx = if (fromCenter) cos(angle) * speed * 0.65f else (Random.nextFloat() - 0.5f) * 0.14f,
                    vy = when (burstKind) {
                        RomanticBurstKind.HEARTBEAT_EXPLOSION -> sin(angle) * speed * 0.65f - 0.18f
                        RomanticBurstKind.DATE_CELEBRATION -> -(0.35f + Random.nextFloat() * 0.45f)
                        RomanticBurstKind.LOVE_RAIN -> 0.25f + Random.nextFloat() * 0.3f
                    },
                    sizeDp = 10f + Random.nextFloat() * 14f,
                    rotation = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 140f,
                    alpha = 0.95f,
                    lifeSeconds = 0f,
                    maxLifeSeconds = 2.0f + Random.nextFloat() * 1.3f,
                    isHeart = idx % 4 != 0,
                    colorIndex = idx % 3
                )
            )
        }
        if (particles.size > 110) {
            particles.removeRange(0, particles.size - 110)
        }
    }

    LaunchedEffect(particles.isNotEmpty()) {
        var lastNanos = 0L
        while (particles.isNotEmpty()) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                } else {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastNanos = frameNanos
                    val iterator = particles.listIterator()
                    while (iterator.hasNext()) {
                        val p = iterator.next()
                        p.lifeSeconds += dt
                        if (p.lifeSeconds >= p.maxLifeSeconds) {
                            iterator.remove()
                        } else {
                            p.xFraction += p.vx * dt
                            p.yFraction += p.vy * dt
                            p.vy += 0.10f * dt // soft romantic gravity
                            p.rotation += p.vRot * dt
                            val progress = p.lifeSeconds / p.maxLifeSeconds
                            p.alpha = (1f - progress * progress).coerceIn(0f, 1f)
                        }
                    }
                }
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = modifier.fillMaxSize()) {
        // Gentle ambient floating hearts always drifting softly
        for (i in 0 until 7) {
            val baseX = ((i * 0.15f + 0.07f) + sin((ambientPhase * 2f * PI + i).toDouble()).toFloat() * 0.03f)
            val progress = (ambientPhase + i * 0.14f) % 1f
            val y = (1f - progress) * size.height
            val x = baseX * size.width
            val heartSize = (8f + (i % 3) * 3f).dp.toPx()
            val ambientColor = if (i % 2 == 0) secondary else primary
            drawHeartShape(
                center = Offset(x, y),
                sizePx = heartSize,
                color = ambientColor.copy(alpha = 0.09f * sin(progress * PI).toFloat().coerceAtLeast(0f))
            )
        }

        // Triggered particle bursts
        particles.forEach { p ->
            val color = when (p.colorIndex) {
                0 -> secondary
                1 -> primary
                else -> tertiary
            }.copy(alpha = p.alpha * 0.9f)
            val center = Offset(p.xFraction * size.width, p.yFraction * size.height)
            val sizePx = p.sizeDp.dp.toPx()
            rotate(degrees = p.rotation, pivot = center) {
                if (p.isHeart) {
                    drawHeartShape(center = center, sizePx = sizePx, color = color)
                } else {
                    drawCircle(color = color, radius = sizePx * 0.24f, center = center)
                }
            }
        }
    }
}

private fun DrawScope.drawHeartShape(center: Offset, sizePx: Float, color: Color) {
    val half = sizePx / 2f
    val path = Path().apply {
        moveTo(center.x, center.y + half * 0.72f)
        cubicTo(
            center.x - sizePx * 0.6f, center.y + half * 0.18f,
            center.x - sizePx * 0.56f, center.y - half * 0.65f,
            center.x, center.y - half * 0.22f
        )
        cubicTo(
            center.x + sizePx * 0.56f, center.y - half * 0.65f,
            center.x + sizePx * 0.6f, center.y + half * 0.18f,
            center.x, center.y + half * 0.72f
        )
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
fun TypingDotsIndicator(
    dotColor: Color = MaterialTheme.colorScheme.primary
) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until 3) {
            val offsetY by transition.animateFloat(
                initialValue = 0f,
                targetValue = -4f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 460,
                        delayMillis = index * 120,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "typing_dot_$index"
            )
            Surface(
                shape = CircleShape,
                color = dotColor,
                modifier = Modifier
                    .size(5.dp)
                    .offset(y = offsetY.dp)
            ) {}
        }
    }
}

fun triggerHeartbeatVibration(context: Context) {
    runCatching {
        val timings = longArrayOf(0L, 85L, 95L, 145L, 260L, 85L, 95L, 165L)
        val amplitudes = intArrayOf(0, 170, 0, 240, 0, 165, 0, 255)
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        }
    }
}
