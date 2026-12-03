package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.data.model.ChatMessageType
import com.example.data.model.CoupleChatMessage
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.PulsingHeartIcon
import com.example.ui.viewmodel.MediaHomeJournalViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val ROMANTIC_REACTIONS = listOf("❤️", "🥰", "😘", "🤗", "🤲", "😂")

private val QUICK_ROMANTIC_PHRASES = listOf(
    "Aku kangen kamu 💕",
    "Peluk hangat dari jauh 🤗",
    "Terima kasih ya sayang 🌹",
    "Hati-hati di jalan 🤲",
    "Jangan lupa makan ya 🍽️",
    "Semangat terus! ✨",
    "Alshamira lagi lucu banget 🥰",
    "I love you selalu 💍"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoupleChatScreen(
    family: Family,
    member: FamilyMember,
    familyMembers: List<FamilyMember>,
    coupleChatsState: UiState<List<CoupleChatMessage>>,
    viewModel: MediaHomeJournalViewModel,
    onOpenLoveCorner: () -> Unit,
    onBack: () -> Unit
) {
    val partner = remember(familyMembers, member.uid) {
        familyMembers.firstOrNull { it.uid != member.uid }
    }
    val partnerName = partner?.displayName?.takeIf { it.isNotBlank() }
        ?: if (member.isAdmin) "Himmatul Amanah" else "Sofyan Hadi"
    val partnerRole = partner?.relationLabel?.takeIf { it.isNotBlank() }
        ?: if (member.isAdmin) "Istri Tercinta" else "Suami Tercinta"
    val myRoleLabel = member.relationLabel?.takeIf { it.isNotBlank() }
        ?: if (member.isAdmin) "Suami" else "Istri"

    var inputText by remember { mutableStateOf("") }
    var isLoveNoteMode by remember { mutableStateOf(false) }
    var showQuickPhrases by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<CoupleChatMessage?>(null) }
    var selectedMessageForMenu by remember { mutableStateOf<CoupleChatMessage?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val primaryTint = MaterialTheme.colorScheme.primary
    val secondaryTint = MaterialTheme.colorScheme.secondary
    val bgTop = MaterialTheme.colorScheme.background
    val bgBottom = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    val messages = (coupleChatsState as? UiState.Success)?.data.orEmpty()
    val pinnedMessage = remember(messages) { messages.lastOrNull { it.pinned } }

    // Auto-mark incoming partner messages as read when chat room is open
    LaunchedEffect(messages, member.uid) {
        val unreadPartnerIds = messages
            .filter { it.createdBy != member.uid && !it.readByPartner && it.id.isNotBlank() }
            .map { it.id }
        if (unreadPartnerIds.isNotEmpty()) {
            viewModel.markCoupleChatsRead(unreadPartnerIds)
        }
    }

    // Auto-scroll to newest message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("couple_chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(40.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (!partner?.photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = partner?.photoUrl,
                                            contentDescription = partnerName,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(
                                            text = partnerName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    PulsingHeartIcon(modifier = Modifier.size(11.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = partnerName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "$partnerRole • Khusus Suami & Istri",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenLoveCorner,
                        modifier = Modifier.testTag("couple_chat_love_corner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Buka Love Corner",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .drawBehind {
                    drawRect(brush = Brush.verticalGradient(listOf(bgTop, bgBottom)))
                    // Subtle romantic heart wallpaper pattern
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
                                primaryTint.copy(alpha = 0.055f)
                            } else {
                                secondaryTint.copy(alpha = 0.065f)
                            }
                            drawMiniHeart(center = Offset(cx, cy), sizePx = heartRadius, color = heartColor)
                        }
                    }
                }
        ) {
            // Sticky Pinned Romantic Message Banner
            AnimatedVisibility(visible = pinnedMessage != null) {
                pinnedMessage?.let { pinned ->
                    Surface(
                        onClick = {
                            val idx = messages.indexOfFirst { it.id == pinned.id }
                            if (idx >= 0) {
                                coroutineScope.launch { listState.animateScrollToItem(idx) }
                            }
                        },
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 2.dp,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Pesan disematkan",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pesan Spesial • ${pinned.senderName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = pinned.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleCoupleChatPin(pinned) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Lepas sematan",
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Messages Stream
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (coupleChatsState) {
                    is UiState.Loading -> LoadingStateBox("Membuka ruang obrolan berdua...")
                    is UiState.Error -> Box(Modifier.padding(16.dp)) {
                        ErrorStateCard(coupleChatsState.message)
                    }
                    is UiState.Success -> {
                        if (messages.isEmpty()) {
                            CoupleChatEmptyHero(
                                partnerName = partnerName,
                                onQuickSend = { quickText, asLoveNote ->
                                    viewModel.sendCoupleChat(
                                        familyId = family.id,
                                        memberUids = family.memberUids,
                                        senderName = member.displayName,
                                        senderRoleLabel = myRoleLabel,
                                        message = quickText,
                                        messageType = if (asLoveNote) ChatMessageType.LOVE_NOTE else ChatMessageType.TEXT
                                    )
                                }
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "privacy_banner") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Ruang chat privat khusus Suami & Istri di Our Little Home",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                items(messages.indices.toList(), key = { idx -> messages[idx].id }) { idx ->
                                    val msg = messages[idx]
                                    val prevMsg = messages.getOrNull(idx - 1)
                                    val showDateDivider = prevMsg == null ||
                                        !isSameCalendarDay(prevMsg.sentAtMillis, msg.sentAtMillis)

                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (showDateDivider) {
                                            DateDividerPill(millis = msg.sentAtMillis)
                                        }
                                        val isMine = msg.createdBy == member.uid
                                        RomanticChatBubble(
                                            message = msg,
                                            isMine = isMine,
                                            onTapOrLongPress = { selectedMessageForMenu = msg }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Romantic Quick Phrases Strip (collapsible)
            AnimatedVisibility(
                visible = showQuickPhrases,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(QUICK_ROMANTIC_PHRASES) { phrase ->
                            AssistChip(
                                onClick = {
                                    inputText = if (inputText.isBlank()) phrase else "$inputText $phrase"
                                },
                                label = { Text(phrase, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(50),
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                )
                            )
                        }
                    }
                }
            }

            // WhatsApp-style Reply Preview Bar
            AnimatedVisibility(visible = replyTarget != null) {
                replyTarget?.let { target ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Membalas ${target.senderName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = target.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { replyTarget = null },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Batalkan balasan")
                            }
                        }
                    }
                }
            }

            // Active Love Note Mode Pill
            AnimatedVisibility(visible = isLoveNoteMode) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Mode Surat Cinta aktif — pesan tampil spesial romantis",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        TextButton(
                            onClick = { isLoveNoteMode = false },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Normal", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // WhatsApp-style Bottom Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { showQuickPhrases = !showQuickPhrases },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("couple_chat_quick_phrase_toggle")
                    ) {
                        Icon(
                            imageVector = if (showQuickPhrases) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Ungkapan romantis cepat",
                            tint = if (showQuickPhrases) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = { isLoveNoteMode = !isLoveNoteMode },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("couple_chat_love_mode_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Mode Surat Cinta",
                            tint = if (isLoveNoteMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { if (it.length <= 2000) inputText = it },
                        placeholder = {
                            Text(
                                text = if (isLoveNoteMode) "Tulis surat cinta manis..." else "Ketik pesan untuk $partnerName...",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("couple_chat_input"),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            focusedBorderColor = if (isLoveNoteMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    )

                    val hasText = inputText.isNotBlank()
                    Surface(
                        onClick = {
                            val textToSend = if (hasText) inputText.trim() else "❤️"
                            val type = if (isLoveNoteMode && hasText) ChatMessageType.LOVE_NOTE else ChatMessageType.TEXT
                            viewModel.sendCoupleChat(
                                familyId = family.id,
                                memberUids = family.memberUids,
                                senderName = member.displayName,
                                senderRoleLabel = myRoleLabel,
                                message = textToSend,
                                messageType = type,
                                replyTo = replyTarget
                            )
                            inputText = ""
                            replyTarget = null
                            isLoveNoteMode = false
                            showQuickPhrases = false
                        },
                        shape = CircleShape,
                        color = if (isLoveNoteMode || !hasText) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("couple_chat_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hasText) Icons.AutoMirrored.Filled.Send else Icons.Filled.Favorite,
                                contentDescription = if (hasText) "Kirim pesan" else "Kirim hati cepat",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Message Actions Dialog (Reactions, Reply, Pin, Copy, Delete)
    selectedMessageForMenu?.let { msg ->
        AlertDialog(
            onDismissRequest = { selectedMessageForMenu = null },
            title = {
                Text(
                    text = "${msg.senderName} • ${formatChatClock(msg.sentAtMillis)}",
                    style = MaterialTheme.typography.titleSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Quick Emoji Reaction Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ROMANTIC_REACTIONS.forEach { emoji ->
                            val selected = msg.reaction == emoji
                            Surface(
                                onClick = {
                                    viewModel.reactCoupleChat(msg.id, msg.reaction, emoji)
                                    selectedMessageForMenu = null
                                },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            replyTarget = msg
                            selectedMessageForMenu = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Balas Pesan Ini", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Surface(
                        onClick = {
                            viewModel.toggleCoupleChatPin(msg)
                            selectedMessageForMenu = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (msg.pinned) "Lepas Sematan" else "Sematkan ke Atas",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            clipboard.setText(AnnotatedString(msg.message))
                            selectedMessageForMenu = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Salin Teks", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (msg.createdBy == member.uid) {
                        Surface(
                            onClick = {
                                viewModel.deleteCoupleChat(msg.id)
                                selectedMessageForMenu = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "Hapus Pesan Saya",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMessageForMenu = null }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RomanticChatBubble(
    message: CoupleChatMessage,
    isMine: Boolean,
    onTapOrLongPress: () -> Unit
) {
    val isLoveNote = message.messageType == ChatMessageType.LOVE_NOTE.name
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }

    val bubbleColor = when {
        isLoveNote && isMine -> MaterialTheme.colorScheme.secondaryContainer
        isLoveNote && !isMine -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
        isMine -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val borderStroke = when {
        isLoveNote -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
        !isMine -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        else -> null
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 304.dp)
        ) {
            Surface(
                shape = bubbleShape,
                color = bubbleColor,
                border = borderStroke,
                tonalElevation = if (isLoveNote) 3.dp else 1.dp,
                modifier = Modifier
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = onTapOrLongPress,
                        onLongClick = onTapOrLongPress
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    if (isLoveNote) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Surat Kecil Untukmu 💌",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (!isMine) {
                        Text(
                            text = "${message.senderName} • ${message.senderRoleLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    // Quoted Reply Block
                    if (!message.replyToPreview.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = message.replyToSender ?: "Pasangan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = message.replyToPreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = message.message,
                        style = if (isLoveNote) {
                            MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic)
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (message.pinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Disematkan",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = formatChatClock(message.sentAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isMine) {
                            Icon(
                                imageVector = if (message.readByPartner) Icons.Filled.DoneAll else Icons.Filled.Done,
                                contentDescription = if (message.readByPartner) "Sudah dibaca pasangan" else "Terkirim",
                                tint = if (message.readByPartner) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (!message.reaction.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = message.reaction,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DateDividerPill(millis: Long) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Text(
                text = formatChatDateDivider(millis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun CoupleChatEmptyHero(
    partnerName: String,
    onQuickSend: (text: String, asLoveNote: Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PulsingHeartIcon(modifier = Modifier.size(38.dp))
                Text(
                    text = "Ruang Obrolan Berdua 💕",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Mulai chat manis seperti WhatsApp khusus untuk Anda dan $partnerName. Kirim sapaan hangat, pelukan, atau surat cinta spesial!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AssistChip(
                        onClick = { onQuickSend("Assalamualaikum sayang, lagi ngapain? 💕", false) },
                        label = { Text("Sapa Sayang 💕", maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = { onQuickSend("Terima kasih sudah menjadi pasangan terbaik di Rumah Kecil Kita 🌹", true) },
                        label = { Text("Surat Cinta 💌", maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMiniHeart(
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

private fun formatChatClock(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")).format(Date(millis))
}

private fun isSameCalendarDay(a: Long, b: Long): Boolean {
    val calA = Calendar.getInstance().apply { timeInMillis = a }
    val calB = Calendar.getInstance().apply { timeInMillis = b }
    return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
        calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
}

private fun formatChatDateDivider(millis: Long): String {
    val today = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = millis }
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> "Hari Ini"
        yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> "Kemarin"
        else -> SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date(millis))
    }
}
