package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatDateId
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin

data class SpecialCountdownItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetMillis: Long,
    val icon: ImageVector,
    val isPlaceholder: Boolean = false
)

@Composable
fun AnimatedSpecialCountdownSection(
    countdowns: List<SpecialCountdownItem>,
    onAddClick: () -> Unit,
    onCardClick: (SpecialCountdownItem) -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(countdowns) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Hitung Mundur Momen Spesial",
            icon = Icons.Filled.Celebration,
            actionLabel = "+ Momen",
            onActionClick = onAddClick
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(countdowns, key = { it.id }) { item ->
                AnimatedSpecialCountdownCard(
                    item = item,
                    nowMillis = nowMillis,
                    onClick = { onCardClick(item) }
                )
            }
        }
    }
}

@Composable
private fun AnimatedSpecialCountdownCard(
    item: SpecialCountdownItem,
    nowMillis: Long,
    onClick: () -> Unit
) {
    val diffMillis = (item.targetMillis - nowMillis).coerceAtLeast(0L)
    val days = TimeUnit.MILLISECONDS.toDays(diffMillis)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMillis) % 24L
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis) % 60L
    val seconds = TimeUnit.MILLISECONDS.toSeconds(diffMillis) % 60L
    val isTodayOrReached = !item.isPlaceholder && diffMillis <= 0L

    val infiniteTransition = rememberInfiniteTransition(label = "special_countdown_${item.id}")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "icon_pulse"
    )
    val sparklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_phase"
    )

    val progressTarget = when {
        item.isPlaceholder -> 0.15f
        diffMillis <= 0L -> 1f
        days <= 30L -> ((30L - days).coerceIn(1L, 30L) / 30f).coerceIn(0.08f, 1f)
        else -> ((365L - days.coerceAtMost(365L)) / 365f).coerceIn(0.06f, 0.95f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "countdown_progress"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceTop = if (isTodayOrReached) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    }
    val surfaceBottom = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)

    Surface(
        modifier = Modifier
            .width(276.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("countdown_card_${item.id}"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isTodayOrReached) {
                secondaryColor.copy(alpha = 0.65f)
            } else {
                primaryColor.copy(alpha = 0.30f)
            }
        ),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(surfaceTop, surfaceBottom)
                    )
                )
        ) {
            // Twinkling ambient sparkles in card background
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                val points = listOf(
                    Triple(0.14f, 0.22f, 0f),
                    Triple(0.86f, 0.18f, 1.4f),
                    Triple(0.78f, 0.78f, 2.7f),
                    Triple(0.24f, 0.85f, 4.1f),
                    Triple(0.52f, 0.12f, 5.2f)
                )
                points.forEachIndexed { idx, (fx, fy, offset) ->
                    val wave = ((sin((sparklePhase + offset).toDouble()) + 1.0) / 2.0).toFloat()
                    val radius = (2.2.dp.toPx()) + wave * (2.6.dp.toPx())
                    val dotColor = if (idx % 2 == 0) primaryColor else secondaryColor
                    drawCircle(
                        color = dotColor.copy(alpha = 0.08f + wave * 0.22f),
                        radius = radius,
                        center = Offset(size.width * fx, size.height * fy)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primaryColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(pulseScale)
                            )
                        }
                    }

                    StatusPill(
                        label = when {
                            item.isPlaceholder -> "Atur Tanggal"
                            isTodayOrReached -> "Hari Ini! 🎉"
                            days == 0L -> "Tinggal Jam!"
                            else -> "H-$days Hari"
                        },
                        containerColor = if (isTodayOrReached) {
                            secondaryColor
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isTodayOrReached) {
                            MaterialTheme.colorScheme.onSecondary
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(12.dp))

                if (isTodayOrReached) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = secondaryColor.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = secondaryColor,
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(pulseScale)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Momen Bahagia Tiba!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CountdownDigitTile(
                            value = days.toString().padStart(2, '0'),
                            unit = "Hari",
                            modifier = Modifier.weight(1f),
                            highlight = false
                        )
                        CountdownDigitTile(
                            value = String.format(Locale.US, "%02d", hours),
                            unit = "Jam",
                            modifier = Modifier.weight(1f),
                            highlight = false
                        )
                        CountdownDigitTile(
                            value = String.format(Locale.US, "%02d", minutes),
                            unit = "Menit",
                            modifier = Modifier.weight(1f),
                            highlight = false
                        )
                        CountdownDigitTile(
                            value = String.format(Locale.US, "%02d", seconds),
                            unit = "Detik",
                            modifier = Modifier.weight(1f),
                            highlight = true
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (isTodayOrReached) secondaryColor else primaryColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    strokeCap = StrokeCap.Round
                )

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            item.isPlaceholder -> "Ketuk + Momen untuk mulai"
                            isTodayOrReached -> "Rayakan bersama keluarga ✨"
                            days <= 7L -> "Sebentar lagi tiba 💕"
                            else -> "Menuju momen istimewa"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryColor
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownDigitTile(
    value: String,
    unit: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (highlight) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val textColor = if (highlight) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(
            width = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (slideInVertically(tween(240)) { height -> -height / 2 } + fadeIn(tween(220)))
                        .togetherWith(
                            slideOutVertically(tween(240)) { height -> height / 2 } + fadeOut(tween(180))
                        )
                        .using(SizeTransform(clip = false))
                },
                label = "digit_flip_$unit"
            ) { targetDigit ->
                Text(
                    text = targetDigit,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSpecialMomentDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, targetMillis: Long, withAlarm: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetMillis by remember {
        mutableLongStateOf(defaultMorningMillisAfterDays(30L))
    }
    var withAlarm by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }

    val quickTitleSuggestions = listOf("Anniversary 💕", "Ultah Pasangan 🎂", "Liburan Keluarga ✈️", "Syukuran Rumah 🏡")
    val quickDayPresets = listOf(7L to "7 Hari", 30L to "30 Hari", 100L to "100 Hari", 365L to "1 Tahun")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Celebration,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text("Tambah Momen Spesial")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama Momen Spesial") },
                    placeholder = { Text("Mis. Anniversary Pernikahan") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("special_moment_title_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickTitleSuggestions.forEach { suggestion ->
                        AssistChip(
                            onClick = { title = suggestion },
                            label = {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                Text(
                    text = "Pilih Waktu Momen",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickDayPresets.forEach { (days, label) ->
                        val daysDiff = TimeUnit.MILLISECONDS.toDays(
                            (targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                        )
                        FilterChip(
                            selected = daysDiff in (days - 1)..days,
                            onClick = { targetMillis = defaultMorningMillisAfterDays(days) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_special_moment_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Tanggal: ${formatDateId(targetMillis)}")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Alarm Pengingat",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(
                        checked = withAlarm,
                        onCheckedChange = { withAlarm = it },
                        modifier = Modifier.testTag("special_moment_alarm_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title.trim(), targetMillis, withAlarm)
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_special_moment_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = targetMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            targetMillis = utcDateMillisToLocalMorningMillis(utcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun defaultMorningMillisAfterDays(daysAhead: Long): Long {
    return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, daysAhead.toInt())
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun utcDateMillisToLocalMorningMillis(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
