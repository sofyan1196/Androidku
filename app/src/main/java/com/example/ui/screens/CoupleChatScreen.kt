package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.data.local.ChatWallpaperStyle
import com.example.data.model.ChatMessageType
import com.example.data.model.CoupleChatMessage
import com.example.data.model.CouplePresence
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.notifications.FamilyAlarmManager
import com.example.notifications.FamilyChatNotificationManager
import com.example.ui.components.CelebrationHaptics
import com.example.ui.components.ChatAttachmentBottomSheet
import com.example.ui.components.ChatAudioPlayer
import com.example.ui.components.ChatAudioRecorder
import com.example.ui.components.CoupleChatRichBubbleBody
import com.example.ui.components.CoupleMoodPickerDialog
import com.example.ui.components.CoupleStickerPickerDrawer
import com.example.ui.components.DailyQuestionPickerDialog
import com.example.ui.components.DateInviteComposerDialog
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FullscreenChatPhotoDialog
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MessageActionsBottomSheet
import com.example.ui.components.PhotoCaptionConfirmDialog
import com.example.ui.components.PulsingHeartIcon
import com.example.ui.components.RomanticBurstKind
import com.example.ui.components.RomanticParticleOverlay
import com.example.ui.components.TypingDotsIndicator
import com.example.ui.components.WallpaperPickerBottomSheet
import com.example.ui.components.chatWallpaperBackground
import com.example.ui.components.triggerHeartbeatVibration
import com.example.ui.theme.SageSuccess
import com.example.ui.viewmodel.MediaHomeJournalViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    couplePresenceState: UiState<List<CouplePresence>>,
    viewModel: MediaHomeJournalViewModel,
    onOpenLoveCorner: () -> Unit,
    onBack: () -> Unit,
    chatWallpaperStyle: ChatWallpaperStyle = ChatWallpaperStyle.ROMANTIC_HEARTS,
    onChangeWallpaperStyle: (ChatWallpaperStyle) -> Unit = {}
) {
    val context = LocalContext.current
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
    var showStickerDrawer by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeMatchPos by remember { mutableIntStateOf(0) }
    var showMoodPicker by remember { mutableStateOf(false) }
    var showDateInviteDialog by remember { mutableStateOf(false) }
    var showDailyQuestionDialog by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var fullscreenPhotoModel by remember { mutableStateOf<Any?>(null) }
    var replyTarget by remember { mutableStateOf<CoupleChatMessage?>(null) }
    var selectedMessageForMenu by remember { mutableStateOf<CoupleChatMessage?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }
    var hasNotifPermission by remember {
        mutableStateOf(FamilyAlarmManager.hasNotificationPermission(context))
    }
    var dismissNotifBanner by remember { mutableStateOf(false) }

    // Voice hold-to-record + drag-left state
    var isHoldRecording by remember { mutableStateOf(false) }
    var holdDragLeftPx by remember { mutableFloatStateOf(0f) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    LaunchedEffect(Unit) {
        FamilyChatNotificationManager.clearChatNotifications(context)
    }

    LaunchedEffect(family.id, member.uid) {
        viewModel.touchMyPresence(family, member)
    }

    // Festive particle state
    var burstTrigger by remember { mutableIntStateOf(0) }
    var burstKind by remember { mutableStateOf(RomanticBurstKind.LOVE_RAIN) }
    var missYouBannerName by remember { mutableStateOf<String?>(null) }

    // Presence & live timers
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastTypingPingMillis by remember { mutableLongStateOf(0L) }
    var lastSeenPartnerMissYouMillis by remember { mutableLongStateOf(-1L) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    val audioRecorder = remember(context) { ChatAudioRecorder(context) }
    val audioPlayer = remember { ChatAudioPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            audioRecorder.stopAndDiscard()
            audioPlayer.stop()
        }
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPhotoUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            pendingPhotoUri = captured
        }
        pendingCameraUri = null
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            if (audioRecorder.startRecording()) {
                recordingSeconds = 0
                CelebrationHaptics.triggerSoftTap(context)
            } else {
                permissionNotice = "Mikrofon tidak dapat dibuka pada perangkat ini."
            }
        } else {
            permissionNotice = "Izin mikrofon diperlukan untuk merekam pesan suara."
        }
    }

    val launchCamera: () -> Unit = {
        runCatching {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            permissionNotice = "Kamera tidak tersedia pada perangkat ini."
        }
    }

    val primaryTint = MaterialTheme.colorScheme.primary
    val secondaryTint = MaterialTheme.colorScheme.secondary
    val tertiaryTint = MaterialTheme.colorScheme.tertiary
    val bgTop = MaterialTheme.colorScheme.background
    val bgBottom = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    val messages = (coupleChatsState as? UiState.Success)?.data.orEmpty()
    val pinnedMessage = remember(messages) { messages.lastOrNull { it.pinned } }

    val matchedIndices = remember(messages, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) emptyList()
        else messages.indices.filter { idx ->
            val m = messages[idx]
            m.message.contains(q, ignoreCase = true) ||
                (m.inviteTitle?.contains(q, ignoreCase = true) == true) ||
                m.senderName.contains(q, ignoreCase = true)
        }
    }
    val activeMatchedMessageId = matchedIndices.getOrNull(activeMatchPos)?.let { messages.getOrNull(it)?.id }

    LaunchedEffect(matchedIndices, activeMatchPos) {
        val targetMsgIdx = matchedIndices.getOrNull(activeMatchPos)
        if (targetMsgIdx != null && showSearchBar) {
            listState.animateScrollToItem(targetMsgIdx + 1)
        }
    }

    val presences = (couplePresenceState as? UiState.Success)?.data.orEmpty()
    val myPresence = remember(presences, member.uid) { presences.firstOrNull { it.uid == member.uid } }
    val partnerPresence = remember(presences, member.uid) { presences.firstOrNull { it.uid != member.uid } }

    // Live 1s clock + periodic presence heartbeat (35s)
    LaunchedEffect(family.id, member.uid) {
        var tick = 0
        while (true) {
            nowMillis = System.currentTimeMillis()
            if (tick > 0 && tick % 35 == 0) {
                viewModel.touchMyPresence(family, member)
            }
            if (audioRecorder.isRecording) {
                recordingSeconds += 1
                if (recordingSeconds >= 45) {
                    val result = audioRecorder.stopAndReturn()
                    if (result != null) {
                        val (file, sec) = result
                        viewModel.sendCoupleVoiceNote(file, sec, family, member, myRoleLabel, replyTarget)
                        replyTarget = null
                    }
                    isHoldRecording = false
                    holdDragLeftPx = 0f
                    recordingSeconds = 0
                }
            }
            audioPlayer.refreshProgress()
            delay(1000L)
            tick++
        }
    }

    // Detect partner incoming "Kirim Rindu" pulse
    LaunchedEffect(partnerPresence?.missYouPulseAtMillis) {
        val pulseTs = partnerPresence?.missYouPulseAtMillis ?: 0L
        if (lastSeenPartnerMissYouMillis < 0L) {
            lastSeenPartnerMissYouMillis = pulseTs
        } else if (pulseTs > lastSeenPartnerMissYouMillis) {
            lastSeenPartnerMissYouMillis = pulseTs
            triggerHeartbeatVibration(context)
            burstKind = RomanticBurstKind.HEARTBEAT_EXPLOSION
            burstTrigger++
            missYouBannerName = partnerPresence?.missYouSenderName ?: partnerName
            delay(4200L)
            missYouBannerName = null
        }
    }

    // Celebrate romantic incoming messages
    var lastSeenMessageId by remember { mutableStateOf<String?>(null) }
    var unreadBelowCount by remember { mutableIntStateOf(0) }
    val isAtBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total <= 1) true
            else !listState.canScrollForward
        }
    }

    LaunchedEffect(isAtBottom) {
        if (isAtBottom) unreadBelowCount = 0
    }

    LaunchedEffect(messages.lastOrNull()?.id) {
        val newest = messages.lastOrNull() ?: return@LaunchedEffect
        if (lastSeenMessageId == null) {
            lastSeenMessageId = newest.id
        } else if (newest.id != lastSeenMessageId) {
            lastSeenMessageId = newest.id
            if (!isAtBottom && newest.createdBy != member.uid) {
                unreadBelowCount += 1
            }
            val lower = newest.message.lowercase()
            val isRomantic = newest.messageType == ChatMessageType.LOVE_NOTE.name ||
                newest.messageType == ChatMessageType.DATE_INVITE.name ||
                newest.messageType == ChatMessageType.STICKER.name ||
                "❤️" in newest.message ||
                "💕" in newest.message ||
                "kangen" in lower ||
                "sayang" in lower ||
                "cinta" in lower ||
                "love" in lower
            if (isRomantic) {
                burstKind = RomanticBurstKind.LOVE_RAIN
                burstTrigger++
            }
        }
    }

    // Auto-mark incoming partner messages as read & clear system tray badge
    LaunchedEffect(messages, member.uid) {
        val unreadPartnerIds = messages
            .filter { it.createdBy != member.uid && !it.readByPartner && it.id.isNotBlank() }
            .map { it.id }
        if (unreadPartnerIds.isNotEmpty()) {
            viewModel.markCoupleChatsRead(unreadPartnerIds)
            FamilyChatNotificationManager.clearChatNotifications(context)
        }
    }

    // Auto-scroll to newest message only when user is already near bottom or on initial load
    var initialScrollDone by remember { mutableStateOf(false) }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            if (!initialScrollDone || isAtBottom || messages.lastOrNull()?.createdBy == member.uid) {
                listState.animateScrollToItem(messages.size)
                initialScrollDone = true
            }
        }
    }

    val isPartnerTyping = partnerPresence != null &&
        partnerPresence.typingUpdatedAtMillis > 0L &&
        (nowMillis - partnerPresence.typingUpdatedAtMillis) in 0L..5500L

    val partnerLastActive = partnerPresence?.lastActiveAtMillis ?: 0L
    val isPartnerOnline = isPartnerTyping || (partnerLastActive > 0L && (nowMillis - partnerLastActive) in 0L..70_000L)

    val missYouPulseScale by rememberInfiniteTransition(label = "rindu_btn_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rindu_scale"
    )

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
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isPartnerOnline) SageSuccess else MaterialTheme.colorScheme.secondary
                                ),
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
                                    .size(15.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isPartnerOnline) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(SageSuccess)
                                        )
                                    } else {
                                        PulsingHeartIcon(modifier = Modifier.size(10.dp))
                                    }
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
                            if (isPartnerTyping) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    TypingDotsIndicator(dotColor = MaterialTheme.colorScheme.secondary)
                                    Text(
                                        text = "sedang mengetik...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                val statusLine = when {
                                    isPartnerOnline -> "Online • ${partnerPresence?.moodEmoji ?: "🥰"} ${partnerPresence?.moodLabel ?: "Kangen Kamu"}"
                                    partnerLastActive > 0L -> "Terakhir dilihat ${formatChatClock(partnerLastActive)}"
                                    partnerPresence != null -> "${partnerPresence.moodEmoji} ${partnerPresence.moodLabel}"
                                    else -> "$partnerRole • Khusus Berdua"
                                }
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPartnerOnline) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isPartnerOnline) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    Surface(
                        onClick = {
                            triggerHeartbeatVibration(context)
                            burstKind = RomanticBurstKind.HEARTBEAT_EXPLOSION
                            burstTrigger++
                            viewModel.sendMissYouPulse(family, member)
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .scale(missYouPulseScale)
                            .padding(end = 2.dp)
                            .testTag("couple_chat_miss_you_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Kirim Rindu",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Rindu",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) {
                                searchQuery = ""
                                activeMatchPos = 0
                            }
                        },
                        modifier = Modifier.testTag("couple_chat_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari pesan",
                            tint = if (showSearchBar) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { showWallpaperSheet = true },
                        modifier = Modifier.testTag("couple_chat_wallpaper_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wallpaper,
                            contentDescription = "Ubah wallpaper chat",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .chatWallpaperBackground(
                        style = chatWallpaperStyle,
                        primaryTint = primaryTint,
                        secondaryTint = secondaryTint,
                        tertiaryTint = tertiaryTint,
                        bgTop = bgTop,
                        bgBottom = bgBottom
                    )
            ) {
                // Collapsible In-Chat Search Bar
                AnimatedVisibility(visible = showSearchBar) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    activeMatchPos = 0
                                },
                                placeholder = { Text("Cari isi obrolan...", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("couple_chat_search_input"),
                                shape = RoundedCornerShape(20.dp)
                            )
                            if (searchQuery.isNotBlank()) {
                                Text(
                                    text = if (matchedIndices.isEmpty()) "0" else "${activeMatchPos + 1}/${matchedIndices.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (matchedIndices.isNotEmpty()) {
                                        activeMatchPos = (activeMatchPos - 1 + matchedIndices.size) % matchedIndices.size
                                    }
                                },
                                enabled = matchedIndices.isNotEmpty(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("couple_chat_search_prev")
                            ) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Hasil sebelumnya")
                            }
                            IconButton(
                                onClick = {
                                    if (matchedIndices.isNotEmpty()) {
                                        activeMatchPos = (activeMatchPos + 1) % matchedIndices.size
                                    }
                                },
                                enabled = matchedIndices.isNotEmpty(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("couple_chat_search_next")
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Hasil berikutnya")
                            }
                            IconButton(
                                onClick = {
                                    showSearchBar = false
                                    searchQuery = ""
                                    activeMatchPos = 0
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Tutup pencarian")
                            }
                        }
                    }
                }

                // Live Mood Strip + Love Corner Shortcut
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { showMoodPicker = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.testTag("couple_chat_my_mood_pill")
                        ) {
                            Text(
                                text = "Moodku: ${myPresence?.moodEmoji ?: "🥰"} ${myPresence?.moodLabel ?: "Kangen"} ▾",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (partnerPresence != null) {
                            Text(
                                text = "${partnerName.substringBefore(" ")}: ${partnerPresence.moodEmoji}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Surface(
                            onClick = onOpenLoveCorner,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.testTag("couple_chat_love_corner_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Buka Love Corner",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Love Corner",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                // Incoming "Kirim Rindu" Heartbeat Toast Banner
                AnimatedVisibility(visible = missYouBannerName != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PulsingHeartIcon(
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${missYouBannerName.orEmpty()} baru saja mengirim detak rindu untukmu! 💕",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                    }
                }

                // Notification Permission Prompt (Android 13+)
                AnimatedVisibility(
                    visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !hasNotifPermission &&
                        !dismissNotifBanner
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aktifkan izin notifikasi agar chat pasangan muncul di layar kunci seperti WhatsApp.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("couple_chat_enable_notif_button")
                            ) {
                                Text("Aktifkan", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { dismissNotifBanner = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Tutup pengingat notifikasi",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Permission Feedback Notice
                AnimatedVisibility(visible = permissionNotice != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = permissionNotice.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { permissionNotice = null },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Tutup", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Sticky Pinned Romantic Message Banner
                AnimatedVisibility(visible = pinnedMessage != null) {
                    pinnedMessage?.let { pinned ->
                        Surface(
                            onClick = {
                                val idx = messages.indexOfFirst { it.id == pinned.id }
                                if (idx >= 0) {
                                    coroutineScope.launch { listState.animateScrollToItem(idx + 1) }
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
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Lepas sematan",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Messages Stream + Scroll-to-Bottom FAB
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
                                        burstKind = RomanticBurstKind.LOVE_RAIN
                                        burstTrigger++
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
                                            val isSearchHighlighted = activeMatchedMessageId == msg.id
                                            RomanticChatBubble(
                                                message = msg,
                                                familyId = family.id,
                                                isMine = isMine,
                                                isHighlighted = isSearchHighlighted,
                                                audioPlayer = audioPlayer,
                                                resolveMediaFile = { chatMsg, ext ->
                                                    viewModel.resolveCoupleChatMediaFile(context, family.id, chatMsg, ext)
                                                },
                                                onOpenPhoto = { model -> fullscreenPhotoModel = model },
                                                onRespondDateInvite = { chatId, accept ->
                                                    viewModel.respondDateInvite(chatId, accept, member.displayName, family)
                                                    if (accept) {
                                                        burstKind = RomanticBurstKind.DATE_CELEBRATION
                                                        burstTrigger++
                                                    }
                                                },
                                                onReplyQuestion = { qMsg -> replyTarget = qMsg },
                                                onSwipeReply = {
                                                    CelebrationHaptics.triggerSoftTap(context)
                                                    replyTarget = msg
                                                },
                                                onDoubleTapHeart = {
                                                    CelebrationHaptics.triggerSoftTap(context)
                                                    viewModel.reactCoupleChat(msg.id, msg.reaction, "❤️")
                                                    burstKind = RomanticBurstKind.LOVE_RAIN
                                                    burstTrigger++
                                                },
                                                onTapOrLongPress = { selectedMessageForMenu = msg }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // WhatsApp-style Scroll-to-Bottom FAB with unread count badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 14.dp)
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = messages.isNotEmpty() && !isAtBottom,
                            enter = scaleIn() + fadeIn(),
                            exit = scaleOut() + fadeOut()
                        ) {
                            Box {
                                SmallFloatingActionButton(
                                    onClick = {
                                        unreadBelowCount = 0
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(messages.size)
                                        }
                                    },
                                    shape = CircleShape,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("couple_chat_scroll_bottom_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Gulir ke pesan terbaru"
                                    )
                                }
                                if (unreadBelowCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Text(unreadBelowCount.toString())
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
                                    modifier = Modifier.size(48.dp)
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
                                    text = "Mode Surat Cinta aktif — pesan bertabur hati romantis",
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

                // Active Voice Recording Bar OR WhatsApp-style Composer Bar
                val density = LocalDensity.current
                val cancelDragThresholdPx = with(density) { 90.dp.toPx() }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (audioRecorder.isRecording) {
                        val timeText = String.format(Locale.US, "%02d:%02d", recordingSeconds / 60, recordingSeconds % 60)
                        val isCancelling = holdDragLeftPx <= -cancelDragThresholdPx * 0.7f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    audioRecorder.stopAndDiscard()
                                    isHoldRecording = false
                                    holdDragLeftPx = 0f
                                    recordingSeconds = 0
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Batalkan rekaman",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isCancelling) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PulsingHeartIcon(
                                        tint = if (isCancelling) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when {
                                            isCancelling -> "Lepas untuk membatalkan rekaman"
                                            isHoldRecording -> "◀ Geser kiri batal • $timeText / 00:45"
                                            else -> "Merekam suara... $timeText / 00:45"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCancelling) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    val rec = audioRecorder.stopAndReturn()
                                    isHoldRecording = false
                                    holdDragLeftPx = 0f
                                    recordingSeconds = 0
                                    if (rec != null) {
                                        val (file, sec) = rec
                                        viewModel.sendCoupleVoiceNote(file, sec, family, member, myRoleLabel, replyTarget)
                                        replyTarget = null
                                    }
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("couple_chat_send_voice_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Stop,
                                        contentDescription = "Kirim pesan suara",
                                        tint = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { showAttachmentSheet = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("couple_chat_tray_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Menu lampiran chat",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = { showStickerDrawer = !showStickerDrawer },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("couple_chat_sticker_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showStickerDrawer) Icons.Filled.Keyboard else Icons.Filled.EmojiEmotions,
                                    contentDescription = "Pilih stiker romantis",
                                    tint = if (showStickerDrawer) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { updated ->
                                    if (updated.length <= 2000) {
                                        inputText = updated
                                        val now = System.currentTimeMillis()
                                        if (updated.isBlank()) {
                                            lastTypingPingMillis = 0L
                                            viewModel.notifyTyping(family, member, false)
                                        } else if (now - lastTypingPingMillis >= 2400L) {
                                            lastTypingPingMillis = now
                                            viewModel.notifyTyping(family, member, true)
                                        }
                                    }
                                },
                                placeholder = {
                                    Text(
                                        text = if (isLoveNoteMode) "Tulis surat cinta..." else "Pesan...",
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
                            if (!hasText) {
                                IconButton(
                                    onClick = launchCamera,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("couple_chat_camera_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Ambil foto kamera",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .pointerInput(family.id, member.uid, replyTarget?.id) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val downTime = System.currentTimeMillis()
                                                var holdStarted = false
                                                var dragTotalX = 0f
                                                val startX = down.position.x

                                                while (true) {
                                                    val event = withTimeoutOrNull(80L) { awaitPointerEvent() }
                                                    val elapsed = System.currentTimeMillis() - downTime
                                                    if (!holdStarted && elapsed >= 260L) {
                                                        val granted = ContextCompat.checkSelfPermission(
                                                            context,
                                                            Manifest.permission.RECORD_AUDIO
                                                        ) == PackageManager.PERMISSION_GRANTED
                                                        if (granted) {
                                                            permissionNotice = null
                                                            if (audioRecorder.startRecording()) {
                                                                holdStarted = true
                                                                isHoldRecording = true
                                                                recordingSeconds = 0
                                                                holdDragLeftPx = 0f
                                                                CelebrationHaptics.triggerSoftTap(context)
                                                            }
                                                        } else {
                                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                            break
                                                        }
                                                    }
                                                    if (event == null) continue
                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                    if (change == null || !change.pressed) {
                                                        if (holdStarted) {
                                                            val cancelled = dragTotalX <= -cancelDragThresholdPx * 0.7f
                                                            if (cancelled) {
                                                                audioRecorder.stopAndDiscard()
                                                            } else {
                                                                val rec = audioRecorder.stopAndReturn()
                                                                if (rec != null) {
                                                                    val (file, sec) = rec
                                                                    viewModel.sendCoupleVoiceNote(file, sec, family, member, myRoleLabel, replyTarget)
                                                                    replyTarget = null
                                                                }
                                                            }
                                                            isHoldRecording = false
                                                            holdDragLeftPx = 0f
                                                            recordingSeconds = 0
                                                        } else {
                                                            // Quick tap -> toggle tap-mode recording
                                                            val granted = ContextCompat.checkSelfPermission(
                                                                context,
                                                                Manifest.permission.RECORD_AUDIO
                                                            ) == PackageManager.PERMISSION_GRANTED
                                                            if (granted) {
                                                                permissionNotice = null
                                                                if (audioRecorder.startRecording()) {
                                                                    isHoldRecording = false
                                                                    recordingSeconds = 0
                                                                    CelebrationHaptics.triggerSoftTap(context)
                                                                }
                                                            } else {
                                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                            }
                                                        }
                                                        break
                                                    } else if (holdStarted) {
                                                        dragTotalX = (change.position.x - startX).coerceAtMost(0f)
                                                        holdDragLeftPx = dragTotalX
                                                        change.consume()
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("couple_chat_mic_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = "Tahan atau ketuk untuk rekam suara",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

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
                                    viewModel.notifyTyping(family, member, false)
                                    CelebrationHaptics.triggerSoftTap(context)
                                    if (!hasText || type == ChatMessageType.LOVE_NOTE) {
                                        burstKind = RomanticBurstKind.LOVE_RAIN
                                        burstTrigger++
                                    }
                                    inputText = ""
                                    lastTypingPingMillis = 0L
                                    replyTarget = null
                                    isLoveNoteMode = false
                                    showQuickPhrases = false
                                    showStickerDrawer = false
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

                // Expandable Illustrated Sticker Picker Drawer
                AnimatedVisibility(
                    visible = showStickerDrawer && !audioRecorder.isRecording,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    CoupleStickerPickerDrawer(
                        onSelectSticker = { sticker ->
                            viewModel.sendCoupleSticker(
                                family = family,
                                member = member,
                                roleLabel = myRoleLabel,
                                stickerId = sticker.id,
                                stickerLabel = "${sticker.label} — ${sticker.tagline}",
                                replyTo = replyTarget
                            )
                            replyTarget = null
                            showStickerDrawer = false
                            burstKind = RomanticBurstKind.LOVE_RAIN
                            burstTrigger++
                        },
                        onClose = { showStickerDrawer = false }
                    )
                }
            }

            // Festive Fullscreen Particle Overlay
            RomanticParticleOverlay(
                burstTrigger = burstTrigger,
                burstKind = burstKind,
                modifier = Modifier.matchParentSize()
            )
        }
    }

    // Modern WhatsApp-style Message Actions ModalBottomSheet + Floating Reaction Pill
    selectedMessageForMenu?.let { msg ->
        MessageActionsBottomSheet(
            message = msg,
            isMine = msg.createdBy == member.uid,
            clockLabel = formatChatClock(msg.sentAtMillis),
            reactions = ROMANTIC_REACTIONS,
            onReact = { emoji ->
                viewModel.reactCoupleChat(msg.id, msg.reaction, emoji)
                if (emoji == "❤️" || emoji == "😘") {
                    burstKind = RomanticBurstKind.LOVE_RAIN
                    burstTrigger++
                }
            },
            onReply = { replyTarget = msg },
            onTogglePin = { viewModel.toggleCoupleChatPin(msg) },
            onCopy = { clipboard.setText(AnnotatedString(msg.message)) },
            onDelete = { viewModel.deleteCoupleChat(msg.id) },
            onDismiss = { selectedMessageForMenu = null }
        )
    }

    if (showAttachmentSheet) {
        ChatAttachmentBottomSheet(
            isLoveModeActive = isLoveNoteMode,
            onPickGallery = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onTakeCameraPhoto = launchCamera,
            onOpenDateInvite = { showDateInviteDialog = true },
            onOpenDailyQuestion = { showDailyQuestionDialog = true },
            onToggleQuickPhrases = { showQuickPhrases = !showQuickPhrases },
            onToggleLoveMode = { isLoveNoteMode = !isLoveNoteMode },
            onDismiss = { showAttachmentSheet = false }
        )
    }

    if (showWallpaperSheet) {
        WallpaperPickerBottomSheet(
            currentStyle = chatWallpaperStyle,
            onSelectStyle = onChangeWallpaperStyle,
            onDismiss = { showWallpaperSheet = false }
        )
    }

    if (showMoodPicker) {
        CoupleMoodPickerDialog(
            currentEmoji = myPresence?.moodEmoji ?: "🥰",
            onDismiss = { showMoodPicker = false },
            onSelectMood = { emoji, label ->
                viewModel.updateMyMood(family, member, emoji, label)
            }
        )
    }

    if (showDateInviteDialog) {
        DateInviteComposerDialog(
            onDismiss = { showDateInviteDialog = false },
            onSendInvite = { title, schedule, note ->
                viewModel.sendDateInvite(family, member, myRoleLabel, title, schedule, note)
                burstKind = RomanticBurstKind.DATE_CELEBRATION
                burstTrigger++
            }
        )
    }

    if (showDailyQuestionDialog) {
        DailyQuestionPickerDialog(
            onDismiss = { showDailyQuestionDialog = false },
            onSendQuestion = { question ->
                viewModel.sendDailyQuestion(family, member, myRoleLabel, question)
            }
        )
    }

    pendingPhotoUri?.let { uri ->
        PhotoCaptionConfirmDialog(
            photoUri = uri,
            onDismiss = { pendingPhotoUri = null },
            onConfirmSend = { caption ->
                viewModel.sendCouplePhoto(context, uri, family, member, myRoleLabel, caption, replyTarget)
                replyTarget = null
            }
        )
    }

    fullscreenPhotoModel?.let { model ->
        FullscreenChatPhotoDialog(
            model = model,
            onDismiss = { fullscreenPhotoModel = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RomanticChatBubble(
    message: CoupleChatMessage,
    familyId: String,
    isMine: Boolean,
    isHighlighted: Boolean,
    audioPlayer: ChatAudioPlayer,
    resolveMediaFile: suspend (CoupleChatMessage, String) -> File?,
    onOpenPhoto: (Any) -> Unit,
    onRespondDateInvite: (chatId: String, accept: Boolean) -> Unit,
    onReplyQuestion: (CoupleChatMessage) -> Unit,
    onSwipeReply: () -> Unit,
    onDoubleTapHeart: () -> Unit,
    onTapOrLongPress: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val maxDragPx = with(density) { 68.dp.toPx() }
    val thresholdPx = with(density) { 46.dp.toPx() }

    var rawDragX by remember(message.id) { mutableFloatStateOf(0f) }
    var triggeredHaptic by remember(message.id) { mutableStateOf(false) }
    val animatedDragX by animateFloatAsState(
        targetValue = rawDragX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "swipe_reply_offset"
    )
    val swipeProgress = (animatedDragX / thresholdPx).coerceIn(0f, 1f)

    val isSticker = message.messageType == ChatMessageType.STICKER.name
    val isLoveNote = message.messageType == ChatMessageType.LOVE_NOTE.name
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }

    val bubbleColor = when {
        isHighlighted -> MaterialTheme.colorScheme.secondaryContainer
        isLoveNote && isMine -> MaterialTheme.colorScheme.secondaryContainer
        isLoveNote && !isMine -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
        isMine -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val borderStroke = when {
        isHighlighted -> BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
        isLoveNote -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
        !isMine -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        else -> null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (rawDragX >= thresholdPx) {
                            onSwipeReply()
                        }
                        rawDragX = 0f
                        triggeredHaptic = false
                    },
                    onDragCancel = {
                        rawDragX = 0f
                        triggeredHaptic = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        val next = (rawDragX + dragAmount).coerceIn(0f, maxDragPx)
                        if (next > 0f || dragAmount > 0f) {
                            change.consume()
                            rawDragX = next
                            if (!triggeredHaptic && next >= thresholdPx) {
                                triggeredHaptic = true
                                CelebrationHaptics.triggerSoftTap(context)
                            }
                        }
                    }
                )
            }
    ) {
        if (swipeProgress > 0.05f) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(34.dp)
                    .scale(0.6f + 0.45f * swipeProgress)
                    .alpha(swipeProgress)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "Balas cepat",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedDragX.roundToInt(), 0) },
            contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Column(
                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                if (isSticker) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .combinedClickable(
                                onDoubleClick = onDoubleTapHeart,
                                onLongClick = onTapOrLongPress,
                                onClick = onTapOrLongPress
                            )
                            .testTag("chat_bubble_${message.id}")
                    ) {
                        Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
                            CoupleChatRichBubbleBody(
                                message = message,
                                familyId = familyId,
                                isMine = isMine,
                                audioPlayer = audioPlayer,
                                resolveMediaFile = resolveMediaFile,
                                onOpenPhoto = onOpenPhoto,
                                onRespondDateInvite = onRespondDateInvite,
                                onReplyQuestion = onReplyQuestion
                            )
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = formatChatClock(message.sentAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isMine) {
                                    Icon(
                                        imageVector = if (message.readByPartner) Icons.Filled.DoneAll else Icons.Filled.Done,
                                        contentDescription = if (message.readByPartner) "Sudah dibaca pasangan" else "Terkirim",
                                        tint = if (message.readByPartner) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = bubbleShape,
                        color = bubbleColor,
                        border = borderStroke,
                        tonalElevation = if (isLoveNote || isHighlighted) 3.dp else 1.dp,
                        modifier = Modifier
                            .clip(bubbleShape)
                            .combinedClickable(
                                onDoubleClick = onDoubleTapHeart,
                                onLongClick = onTapOrLongPress,
                                onClick = onTapOrLongPress
                            )
                            .testTag("chat_bubble_${message.id}")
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

                            CoupleChatRichBubbleBody(
                                message = message,
                                familyId = familyId,
                                isMine = isMine,
                                audioPlayer = audioPlayer,
                                resolveMediaFile = resolveMediaFile,
                                onOpenPhoto = onOpenPhoto,
                                onRespondDateInvite = onRespondDateInvite,
                                onReplyQuestion = onReplyQuestion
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
                    text = "Geser kanan untuk balas cepat, ketuk 2x untuk beri ❤️, kirim stiker, foto kamera, pesan suara, hingga sinyal rindu bersama $partnerName.",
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

private fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "couple_chat_camera").apply { mkdirs() }
    val photoFile = File(dir, "cam_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile
    )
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
