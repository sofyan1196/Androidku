package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChatWallpaperStyle
import com.example.data.model.CoupleChatMessage

data class CoupleSticker(
    val id: String,
    val label: String,
    val emoji: String,
    val tagline: String,
    val badgeColorIndex: Int
)

val COUPLE_STICKER_PACK = listOf(
    CoupleSticker("warm_hug", "Peluk Hangat", "🤗", "Peluk erat dari jauh!", 0),
    CoupleSticker("i_love_you", "Sayang Selalu", "❤️", "I love you, sayang", 1),
    CoupleSticker("miss_you_much", "Kangen Berat", "🥺", "Lagi kangen kamu nih", 0),
    CoupleSticker("spirit_boost", "Semangat Kerja", "💪", "Semangat ya pahlawanku!", 2),
    CoupleSticker("alshamira_cute", "Alshamira Gemes", "👶", "Alshamira lagi lucu banget", 1),
    CoupleSticker("dinner_time", "Makan Bareng", "🍽️", "Jangan lupa makan ya", 2),
    CoupleSticker("best_prayer", "Doa Terbaik", "🤲", "Selalu dalam doa terbaik", 0),
    CoupleSticker("good_night", "Selamat Tidur", "🌙", "Mimpi indah sayang", 2)
)

@Composable
fun CoupleStickerVisual(
    stickerId: String?,
    fallbackText: String,
    isMine: Boolean,
    modifier: Modifier = Modifier
) {
    val sticker = COUPLE_STICKER_PACK.firstOrNull { it.id == stickerId }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val accentColor = when (sticker?.badgeColorIndex ?: 0) {
        0 -> secondary
        1 -> primary
        else -> tertiary
    }
    val cardBg = if (isMine) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f)),
        tonalElevation = 3.dp,
        modifier = modifier.width(172.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(92.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            accentColor.copy(alpha = 0.24f),
                            accentColor.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension * 0.5f
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.28f),
                    radius = size.minDimension * 0.43f,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawMiniStickerStar(Offset(size.width * 0.16f, size.height * 0.2f), 6.dp.toPx(), secondary.copy(alpha = 0.7f))
                drawMiniStickerStar(Offset(size.width * 0.84f, size.height * 0.24f), 5.dp.toPx(), primary.copy(alpha = 0.7f))
                drawMiniStickerStar(Offset(size.width * 0.82f, size.height * 0.78f), 6.dp.toPx(), accentColor.copy(alpha = 0.65f))
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = sticker?.emoji ?: "💕",
                    fontSize = 46.sp
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = sticker?.tagline ?: fallbackText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CoupleStickerPickerDrawer(
    onSelectSticker: (CoupleSticker) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        tonalElevation = 5.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stiker Romantis Rumah Kecil Kita ✨",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sticker_drawer_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup panel stiker")
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
            ) {
                items(COUPLE_STICKER_PACK, key = { it.id }) { sticker ->
                    Surface(
                        onClick = {
                            CelebrationHaptics.triggerSoftTap(context)
                            onSelectSticker(sticker)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .height(86.dp)
                            .testTag("sticker_item_${sticker.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(text = sticker.emoji, fontSize = 28.sp)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = sticker.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

fun Modifier.chatWallpaperBackground(
    style: ChatWallpaperStyle,
    primaryTint: Color,
    secondaryTint: Color,
    tertiaryTint: Color,
    bgTop: Color,
    bgBottom: Color
): Modifier = this.drawBehind {
    when (style) {
        ChatWallpaperStyle.ROMANTIC_HEARTS -> {
            drawRect(brush = Brush.verticalGradient(listOf(bgTop, bgBottom)))
            val cols = 4
            val rows = 7
            val stepX = size.width / cols
            val stepY = size.height / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val offsetX = if (r % 2 == 0) stepX * 0.35f else stepX * 0.65f
                    val cx = c * stepX + offsetX
                    val cy = r * stepY + stepY * 0.5f
                    val heartRadius = 11.dp.toPx()
                    val heartColor = if ((r + c) % 2 == 0) {
                        primaryTint.copy(alpha = 0.058f)
                    } else {
                        secondaryTint.copy(alpha = 0.068f)
                    }
                    drawWallpaperHeart(center = Offset(cx, cy), sizePx = heartRadius, color = heartColor)
                }
            }
        }

        ChatWallpaperStyle.WARM_CLASSIC -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        bgTop,
                        tertiaryTint.copy(alpha = 0.07f),
                        bgBottom
                    )
                )
            )
            val cols = 5
            val rows = 8
            val stepX = size.width / cols
            val stepY = size.height / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val cx = c * stepX + stepX * 0.5f + if (r % 2 == 1) stepX * 0.22f else 0f
                    val cy = r * stepY + stepY * 0.5f
                    val color = primaryTint.copy(alpha = 0.07f)
                    when ((r + c) % 3) {
                        0 -> drawWallpaperHeart(Offset(cx, cy), 9.dp.toPx(), secondaryTint.copy(alpha = 0.07f))
                        1 -> drawCircle(color = color, radius = 6.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 1.6.dp.toPx()))
                        else -> drawMiniStickerStar(Offset(cx, cy), 7.dp.toPx(), tertiaryTint.copy(alpha = 0.08f))
                    }
                }
            }
        }

        ChatWallpaperStyle.STARRY_NIGHT -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        primaryTint.copy(alpha = 0.14f),
                        bgTop,
                        secondaryTint.copy(alpha = 0.12f)
                    )
                )
            )
            val cols = 6
            val rows = 9
            val stepX = size.width / cols
            val stepY = size.height / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val jitterX = (((r * 7 + c * 13) % 5) - 2) * 8.dp.toPx()
                    val jitterY = (((r * 11 + c * 3) % 5) - 2) * 7.dp.toPx()
                    val cx = (c + 0.5f) * stepX + jitterX
                    val cy = (r + 0.5f) * stepY + jitterY
                    val alpha = if ((r + c) % 2 == 0) 0.14f else 0.08f
                    if ((r * cols + c) % 4 == 0) {
                        drawMiniStickerStar(Offset(cx, cy), 6.5.dp.toPx(), secondaryTint.copy(alpha = alpha))
                    } else {
                        drawCircle(color = primaryTint.copy(alpha = alpha), radius = 2.4.dp.toPx(), center = Offset(cx, cy))
                    }
                }
            }
        }

        ChatWallpaperStyle.MINIMAL_CLEAN -> {
            drawRect(brush = Brush.verticalGradient(listOf(bgTop, bgTop)))
            val step = 28.dp.toPx()
            var y = step * 0.5f
            while (y < size.height) {
                var x = step * 0.5f
                while (x < size.width) {
                    drawCircle(
                        color = primaryTint.copy(alpha = 0.045f),
                        radius = 1.4.dp.toPx(),
                        center = Offset(x, y)
                    )
                    x += step
                }
                y += step
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperPickerBottomSheet(
    currentStyle: ChatWallpaperStyle,
    onSelectStyle: (ChatWallpaperStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Pilih Wallpaper Chat Berdua",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChatWallpaperStyle.entries.forEach { style ->
                    val selected = style == currentStyle
                    val pTint = MaterialTheme.colorScheme.primary
                    val sTint = MaterialTheme.colorScheme.secondary
                    val tTint = MaterialTheme.colorScheme.tertiary
                    val bgA = MaterialTheme.colorScheme.background
                    val bgB = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                CelebrationHaptics.triggerSoftTap(context)
                                onSelectStyle(style)
                                onDismiss()
                            }
                            .testTag("wallpaper_option_${style.name}")
                            .padding(vertical = 4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .chatWallpaperBackground(style, pTint, sTint, tTint, bgA, bgB)
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Terpilih",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = style.labelId,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatAttachmentBottomSheet(
    isLoveModeActive: Boolean,
    onPickGallery: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onOpenDateInvite: () -> Unit,
    onOpenDailyQuestion: () -> Unit,
    onToggleQuickPhrases: () -> Unit,
    onToggleLoveMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Kirim Momen ke Pasangan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AttachmentTile(
                    icon = Icons.Filled.PhotoLibrary,
                    label = "Galeri Foto",
                    tint = MaterialTheme.colorScheme.primary,
                    tag = "couple_chat_photo_action",
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onDismiss()
                        onPickGallery()
                    }
                )
                AttachmentTile(
                    icon = Icons.Filled.CameraAlt,
                    label = "Kamera",
                    tint = MaterialTheme.colorScheme.secondary,
                    tag = "couple_chat_sheet_camera_action",
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onDismiss()
                        onTakeCameraPhoto()
                    }
                )
                AttachmentTile(
                    icon = Icons.Filled.Favorite,
                    label = "Ajak Kencan",
                    tint = MaterialTheme.colorScheme.secondary,
                    tag = "couple_chat_date_invite_action",
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onDismiss()
                        onOpenDateInvite()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AttachmentTile(
                    icon = Icons.Filled.Quiz,
                    label = "Tanya Harian",
                    tint = MaterialTheme.colorScheme.tertiary,
                    tag = "couple_chat_question_action",
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onDismiss()
                        onOpenDailyQuestion()
                    }
                )
                AttachmentTile(
                    icon = Icons.Filled.FavoriteBorder,
                    label = "Kalimat Manis",
                    tint = MaterialTheme.colorScheme.primary,
                    tag = "couple_chat_quick_phrase_toggle",
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onDismiss()
                        onToggleQuickPhrases()
                    }
                )
                AttachmentTile(
                    icon = Icons.Filled.AutoAwesome,
                    label = if (isLoveModeActive) "Mode Normal" else "Surat Cinta",
                    tint = if (isLoveModeActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                    tag = "couple_chat_love_sheet_toggle",
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onDismiss()
                        onToggleLoveMode()
                    }
                )
            }
        }
    }
}

@Composable
private fun AttachmentTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(vertical = 6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionsBottomSheet(
    message: CoupleChatMessage,
    isMine: Boolean,
    clockLabel: String,
    reactions: List<String>,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onTogglePin: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${message.senderName} • $clockLabel",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // WhatsApp-style floating quick emoji reaction bar
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    reactions.forEach { emoji ->
                        val selected = message.reaction == emoji
                        Surface(
                            onClick = {
                                CelebrationHaptics.triggerSoftTap(context)
                                onReact(emoji)
                                onDismiss()
                            },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reaction_pill_$emoji")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            MessageActionRow(
                icon = Icons.AutoMirrored.Filled.Reply,
                label = "Balas Pesan Ini",
                tint = MaterialTheme.colorScheme.primary,
                tag = "msg_action_reply",
                onClick = {
                    onDismiss()
                    onReply()
                }
            )

            MessageActionRow(
                icon = Icons.Filled.PushPin,
                label = if (message.pinned) "Lepas Sematan" else "Sematkan ke Atas",
                tint = MaterialTheme.colorScheme.secondary,
                tag = "msg_action_pin",
                onClick = {
                    onDismiss()
                    onTogglePin()
                }
            )

            MessageActionRow(
                icon = Icons.Filled.ContentCopy,
                label = "Salin Teks",
                tint = MaterialTheme.colorScheme.onSurface,
                tag = "msg_action_copy",
                onClick = {
                    onDismiss()
                    onCopy()
                }
            )

            if (isMine) {
                MessageActionRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = "Hapus Pesan Saya",
                    tint = MaterialTheme.colorScheme.error,
                    tag = "msg_action_delete",
                    onClick = {
                        onDismiss()
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun MessageActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWallpaperHeart(
    center: Offset,
    sizePx: Float,
    color: Color
) {
    val path = Path().apply {
        val x = center.x
        val y = center.y
        moveTo(x, y + sizePx * 0.45f)
        cubicTo(
            x - sizePx * 0.9f, y - sizePx * 0.15f,
            x - sizePx * 0.45f, y - sizePx * 0.95f,
            x, y - sizePx * 0.35f
        )
        cubicTo(
            x + sizePx * 0.45f, y - sizePx * 0.95f,
            x + sizePx * 0.9f, y - sizePx * 0.15f,
            x, y + sizePx * 0.45f
        )
        close()
    }
    drawPath(path = path, color = color)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMiniStickerStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.28f, center.y - radius * 0.28f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.28f, center.y + radius * 0.28f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.28f, center.y + radius * 0.28f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.28f, center.y - radius * 0.28f)
        close()
    }
    drawPath(path = path, color = color)
}
