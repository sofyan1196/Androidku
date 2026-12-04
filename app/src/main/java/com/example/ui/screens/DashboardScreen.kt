package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.UiState
import com.example.core.calculateBabyAgeLabel
import com.example.core.formatDateId
import com.example.core.formatRupiahCompact
import com.example.data.local.PendingUploadEntity
import com.example.data.local.UploadQueueStatus
import com.example.data.model.AlshamiraTimeCapsule
import com.example.data.model.BabyGrowth
import com.example.data.model.BabyProfile
import com.example.data.model.BabyVaccination
import com.example.data.model.BabyVoiceMemory
import com.example.data.model.CoupleChatMessage
import com.example.data.model.EventCategory
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.model.FamilySavingsGoal
import com.example.data.model.FinanceTransaction
import com.example.data.model.LoveMessage
import com.example.data.model.MemberRole
import com.example.data.model.PlannerEvent
import com.example.data.model.PlannerTask
import com.example.data.model.TaskStatus
import com.example.data.model.TransactionType
import com.example.data.model.VaccineStatus
import com.example.notifications.FamilyAlarmManager
import com.example.ui.components.AddSpecialMomentDialog
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.AnimatedSpecialCountdownSection
import com.example.ui.components.CelebrationHaptics
import com.example.ui.components.DashboardVoiceSoundboardCard
import com.example.ui.components.PulsingHeartIcon
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.SpecialCountdownItem
import com.example.ui.components.StatusPill
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SoftSageContainer
import kotlinx.coroutines.delay
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class AppRoute(val route: String, val titleId: String) {
    DASHBOARD("dashboard", "Beranda"),
    PLANNER("planner", "Planner"),
    FINANCE("finance", "Keuangan"),
    BABY_JOURNAL("baby_journal", "Alshamira"),
    MEMORIES("memories", "Memori"),
    MY_HOME("my_home", "My Home"),
    COUPLE_CHAT("couple_chat", "Chat Berdua"),
    LOVE_CORNER("love_corner", "Love Corner"),
    MY_JOURNAL("my_journal", "My Journal"),
    EMERGENCY_CONTACTS("emergency_contacts", "Darurat Medis"),
    ALSHAMIRA_RECAP("alshamira_recap", "Rekap & PDF"),
    TIME_CAPSULE("time_capsule", "Kapsul Waktu"),
    SETTINGS("settings", "Pengaturan"),
    CLOUD_STORAGE("cloud_storage", "Penyimpanan Cloud")
}

private data class HubShortcut(
    val route: AppRoute,
    val subtitle: String,
    val icon: ImageVector,
    val tag: String
)

private data class QuickActionChip(
    val label: String,
    val icon: ImageVector,
    val route: AppRoute
)

private sealed interface HeroSlide {
    data class Bundled(val drawableRes: Int, val caption: String) : HeroSlide
    data class CustomFile(val filePath: String, val caption: String) : HeroSlide
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    member: FamilyMember,
    family: Family?,
    eventsState: UiState<List<PlannerEvent>>,
    tasksState: UiState<List<PlannerTask>>,
    transactionsState: UiState<List<FinanceTransaction>>,
    savingsGoalsState: UiState<List<FamilySavingsGoal>>,
    babyProfilesState: UiState<List<BabyProfile>>,
    growthState: UiState<List<BabyGrowth>>,
    vaccinationsState: UiState<List<BabyVaccination>>,
    loveMessagesState: UiState<List<LoveMessage>>,
    coupleChatsState: UiState<List<CoupleChatMessage>> = UiState.Success(emptyList()),
    timeCapsulesState: UiState<List<AlshamiraTimeCapsule>> = UiState.Success(emptyList()),
    voiceMemoriesState: UiState<List<BabyVoiceMemory>> = UiState.Success(emptyList()),
    uploadQueue: List<PendingUploadEntity>,
    unreadNotifications: Int,
    isNightMode: Boolean,
    customHeroPhotoPaths: List<String>,
    onToggleNightMode: () -> Unit,
    onAddHeroPhoto: (android.net.Uri) -> Unit,
    onAddSpecialMoment: (title: String, targetMillis: Long, withAlarm: Boolean) -> Unit,
    onResolveVoiceFile: suspend (BabyVoiceMemory) -> File? = { null },
    onOpenVoiceTab: () -> Unit = {},
    onNavigate: (AppRoute) -> Unit,
    onOpenNotifications: () -> Unit
) {
    val context = LocalContext.current
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val savingsGoals = (savingsGoalsState as? UiState.Success)?.data.orEmpty()
    val baby = (babyProfilesState as? UiState.Success)?.data?.firstOrNull()
    val latestGrowth = (growthState as? UiState.Success)?.data?.lastOrNull()
    val nextVaccine = (vaccinationsState as? UiState.Success)?.data
        ?.firstOrNull { it.status == VaccineStatus.TERJADWAL.name }
    val latestLove = (loveMessagesState as? UiState.Success)?.data?.firstOrNull()
    val coupleChats = (coupleChatsState as? UiState.Success)?.data.orEmpty()
    val latestChat = coupleChats.lastOrNull()
    val unreadChatsCount = coupleChats.count { it.createdBy != member.uid && !it.readByPartner }

    val pendingUploadsCount = uploadQueue.count { it.status != UploadQueueStatus.SELESAI.name }
    val totalIncome = transactions.filter { it.txType == TransactionType.PEMASUKAN.name }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.txType == TransactionType.PENGELUARAN.name }.sumOf { it.amount }
    val openTasksCount = tasks.count { it.status != TaskStatus.SELESAI.name }

    var showAddCountdownDialog by remember { mutableStateOf(false) }
    var hasNotifPermission by remember {
        mutableStateOf(FamilyAlarmManager.hasNotificationPermission(context))
    }
    var dismissNotifCard by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val heroPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAddHeroPhoto(uri)
    }

    val heroSlides = remember(customHeroPhotoPaths) {
        buildList {
            customHeroPhotoPaths.forEachIndexed { idx, path ->
                if (File(path).exists()) {
                    add(HeroSlide.CustomFile(path, "Foto Pilihan Keluarga #${idx + 1}"))
                }
            }
            add(HeroSlide.Bundled(R.drawable.img_family_real_1, "Sofyan, Himmatul & Alshamira"))
            add(HeroSlide.Bundled(R.drawable.img_family_real_2, "Ayah Sofyan & Alshamira"))
            add(HeroSlide.Bundled(R.drawable.img_family_real_3, "Putri Kecil Kita, Alshamira"))
        }
    }

    val pagerState = rememberPagerState(pageCount = { heroSlides.size })
    LaunchedEffect(heroSlides.size) {
        while (true) {
            delay(4500L)
            if (heroSlides.size > 1 && !pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % heroSlides.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    val countdowns = remember(events, baby, nextVaccine) {
        buildCountdowns(events, baby, nextVaccine)
    }

    val quickChips = listOf(
        QuickActionChip("Chat Berdua", Icons.AutoMirrored.Filled.Chat, AppRoute.COUPLE_CHAT),
        QuickActionChip("Kapsul Waktu", Icons.Filled.CardGiftcard, AppRoute.TIME_CAPSULE),
        QuickActionChip("Jadwal", Icons.Filled.CalendarMonth, AppRoute.PLANNER),
        QuickActionChip("Menu Minggu", Icons.Filled.RestaurantMenu, AppRoute.MY_HOME),
        QuickActionChip("Alshamira", Icons.Filled.ChildCare, AppRoute.BABY_JOURNAL),
        QuickActionChip("Unggah Foto", Icons.Filled.PhotoLibrary, AppRoute.MEMORIES),
        QuickActionChip("Pesan Cinta", Icons.Filled.Favorite, AppRoute.LOVE_CORNER),
        QuickActionChip("Catat Kas", Icons.Filled.AccountBalanceWallet, AppRoute.FINANCE),
        QuickActionChip("Darurat", Icons.Filled.LocalHospital, AppRoute.EMERGENCY_CONTACTS),
        QuickActionChip("Rekap PDF", Icons.Filled.PictureAsPdf, AppRoute.ALSHAMIRA_RECAP),
        QuickActionChip("Belanja", Icons.Filled.ShoppingBag, AppRoute.MY_HOME),
        QuickActionChip("Jurnal", Icons.Filled.AutoStories, AppRoute.MY_JOURNAL)
    )

    val shortcuts = listOf(
        HubShortcut(AppRoute.COUPLE_CHAT, "Chat Romantis Berdua", Icons.AutoMirrored.Filled.Chat, "hub_couple_chat"),
        HubShortcut(AppRoute.TIME_CAPSULE, "Surat Masa Depan", Icons.Filled.CardGiftcard, "hub_time_capsule"),
        HubShortcut(AppRoute.LOVE_CORNER, "Catatan Cinta", Icons.Filled.Favorite, "hub_love_corner"),
        HubShortcut(AppRoute.PLANNER, "Jadwal & Alarm", Icons.Filled.CalendarMonth, "hub_planner"),
        HubShortcut(AppRoute.FINANCE, "Kas & Tabungan", Icons.Filled.AccountBalanceWallet, "hub_finance"),
        HubShortcut(AppRoute.BABY_JOURNAL, "Tumbuh, Suara & Vaksin", Icons.Filled.ChildCare, "hub_baby"),
        HubShortcut(AppRoute.EMERGENCY_CONTACTS, "Dokter & IGD Cepat", Icons.Filled.LocalHospital, "hub_emergency"),
        HubShortcut(AppRoute.ALSHAMIRA_RECAP, "Poster & Ekspor PDF", Icons.Filled.PictureAsPdf, "hub_recap"),
        HubShortcut(AppRoute.MEMORIES, "Galeri Keluarga", Icons.Filled.PhotoLibrary, "hub_memories"),
        HubShortcut(AppRoute.MY_HOME, "Menu & Belanja", Icons.Filled.Home, "hub_my_home"),
        HubShortcut(AppRoute.MY_JOURNAL, "Catatan Pribadi", Icons.Filled.AutoStories, "hub_my_journal"),
        HubShortcut(AppRoute.SETTINGS, "Tema, Widget & Drive", Icons.Filled.Settings, "hub_settings")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = family?.name ?: "Our Little Home",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Halo, ${member.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            actions = {
                IconButton(
                    onClick = onToggleNightMode,
                    modifier = Modifier.testTag("dashboard_night_mode_button")
                ) {
                    Icon(
                        imageVector = if (isNightMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = if (isNightMode) "Mode Siang Hangat" else "Mode Malam Lembut",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge { Text(unreadNotifications.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notifikasi Keluarga"
                        )
                    }
                }
                IconButton(
                    onClick = { onNavigate(AppRoute.SETTINGS) },
                    modifier = Modifier.testTag("dashboard_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Pengaturan"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !hasNotifPermission &&
                !dismissNotifCard
            ) {
                item {
                    SoftBlushCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_notif_permission_card"),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Aktifkan Notifikasi",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notifikasi Chat Berdua Seperti WhatsApp",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Izinkan notifikasi agar pesan, sinyal rindu, dan kabar Alshamira langsung muncul di layar kunci.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { dismissNotifCard = true },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Nanti")
                            }
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dashboard_enable_notif_button")
                            ) {
                                Text("Aktifkan Notifikasi")
                            }
                        }
                    }
                }
            }

            // Real Family Photos Carousel Banner
            item {
                AnimatedEntranceItem(index = 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .height(216.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val slide = heroSlides[page]
                            Box(modifier = Modifier.fillMaxSize()) {
                                when (slide) {
                                    is HeroSlide.Bundled -> Image(
                                        painter = painterResource(id = slide.drawableRes),
                                        contentDescription = slide.caption,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    is HeroSlide.CustomFile -> AsyncImage(
                                        model = File(slide.filePath),
                                        contentDescription = slide.caption,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Black.copy(alpha = 0.25f),
                                                    Color.Transparent,
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                                                )
                                            )
                                        )
                                )
                            }
                        }

                        // Top status pills + Add photo button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .align(Alignment.TopCenter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val isAdmin = member.role == MemberRole.ADMIN.name
                                StatusPill(
                                    label = if (isAdmin) MemberRole.ADMIN.labelId else MemberRole.FAMILY_MEMBER.labelId,
                                    icon = if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Person
                                )
                                val driveConnected = family?.driveConnected == true
                                StatusPill(
                                    label = if (driveConnected) "Drive Aktif" else "Lokal Aman",
                                    containerColor = if (driveConnected) SoftSageContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    contentColor = if (driveConnected) SageSuccess else MaterialTheme.colorScheme.onSurface,
                                    icon = if (driveConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff
                                )
                            }
                            Surface(
                                onClick = {
                                    heroPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                modifier = Modifier.testTag("dashboard_add_hero_photo")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddAPhoto,
                                        contentDescription = "Tambah Foto Beranda",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Foto",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Bottom caption + pager dots
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val activeCaption = when (val s = heroSlides.getOrNull(pagerState.currentPage)) {
                                    is HeroSlide.Bundled -> s.caption
                                    is HeroSlide.CustomFile -> s.caption
                                    null -> "Rumah Kecil Kita"
                                }
                                Text(
                                    text = activeCaption,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${events.size} agenda • $openTasksCount tugas aktif",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                repeat(heroSlides.size) { idx ->
                                    val active = idx == pagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .height(7.dp)
                                            .width(if (active) 18.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Quick Actions Strip
            item {
                AnimatedEntranceItem(index = 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickChips) { chip ->
                            AssistChip(
                                onClick = { onNavigate(chip.route) },
                                label = { Text(chip.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = chip.icon,
                                        contentDescription = chip.label,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    }
                }
            }

            // Special Moments Animated Countdown Carousel
            item {
                AnimatedEntranceItem(index = 2) {
                    AnimatedSpecialCountdownSection(
                        countdowns = countdowns,
                        onAddClick = { showAddCountdownDialog = true },
                        onCardClick = { item ->
                            if (item.isPlaceholder) {
                                showAddCountdownDialog = true
                            } else {
                                onNavigate(AppRoute.PLANNER)
                            }
                        }
                    )
                }
            }

            if (pendingUploadsCount > 0) {
                item {
                    AnimatedEntranceItem(index = 3) {
                        SoftBlushCard(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            onClick = { onNavigate(AppRoute.CLOUD_STORAGE) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = "Antrean Unggah",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$pendingUploadsCount media dalam antrean sinkronisasi",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Foto lokal tersimpan aman dan siap diunggah ke Google Drive.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Summary Row: Finance + Baby Alshamira
            item {
                AnimatedEntranceItem(index = 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SoftBlushCard(
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppRoute.FINANCE) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = "Keuangan",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Keuangan",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = formatRupiahCompact(totalIncome - totalExpense),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Keluar ${formatRupiahCompact(totalExpense)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        SoftBlushCard(
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(AppRoute.BABY_JOURNAL) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_baby_alshamira),
                                    contentDescription = "Alshamira",
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = baby?.nickname ?: "Alshamira",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (latestGrowth != null) "${latestGrowth.weightKg} kg • ${latestGrowth.heightCm} cm"
                                else calculateBabyAgeLabel(baby?.birthDateMillis ?: 0L),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Vaccines,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = nextVaccine?.vaccineName ?: "Tumbuh & Kesehatan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Dream Savings & Education Fund Highlight
            item {
                AnimatedEntranceItem(index = 4) {
                    val primaryGoal = savingsGoals.firstOrNull()
                    val totalSavedAll = savingsGoals.sumOf { it.savedAmount }
                    val totalTargetAll = savingsGoals.sumOf { it.targetAmount }
                    val overallProgress = if (totalTargetAll > 0.0) {
                        (totalSavedAll / totalTargetAll).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    SoftBlushCard(
                        containerColor = SoftSageContainer.copy(alpha = 0.65f),
                        onClick = { onNavigate(AppRoute.FINANCE) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Savings,
                                    contentDescription = "Tabungan Impian",
                                    tint = SageSuccess,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = primaryGoal?.title ?: "Target Tabungan & Pendidikan",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                label = if (savingsGoals.isEmpty()) "Atur Target" else "${(overallProgress * 100f).roundToInt()}%",
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = SageSuccess
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        if (savingsGoals.isEmpty()) {
                            Text(
                                text = "Ketuk untuk mulai menabung Dana Pendidikan Alshamira & Dana Darurat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Terkumpul ${formatRupiahCompact(totalSavedAll)} dari ${formatRupiahCompact(totalTargetAll)} (${savingsGoals.size} impian)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { overallProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                color = SageSuccess
                            )
                        }
                    }
                }
            }

            // Chat Berdua (Suami & Istri) spotlight card
            item {
                AnimatedEntranceItem(index = 5) {
                    SoftBlushCard(
                        modifier = Modifier.testTag("dashboard_couple_chat_card"),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        onClick = { onNavigate(AppRoute.COUPLE_CHAT) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Chat Berdua",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Chat Berdua (Suami & Istri)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusPill(
                                label = if (unreadChatsCount > 0) "$unreadChatsCount Baru 💕" else "Buka Chat",
                                containerColor = if (unreadChatsCount > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                contentColor = if (unreadChatsCount > 0) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.primary,
                                icon = Icons.Filled.Favorite
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = latestChat?.let { "${it.senderName}: \"${it.message}\"" }
                                ?: "Ruang chat romantis privat seperti WA khusus Anda & pasangan. Ketuk untuk menyapa 💕",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (member.isAdmin && family != null && family.memberUids.size < 2) {
                item {
                    AnimatedEntranceItem(index = 5) {
                        SoftBlushCard(
                            modifier = Modifier.testTag("dashboard_invite_partner_card"),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            onClick = { onNavigate(AppRoute.SETTINGS) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ajak Istri Bergabung 💕",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Ketuk untuk buat kode undangan & kirim langsung ke WhatsApp Himmatul.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(
                                    label = "Undang",
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Latest Love Corner spotlight with pulsing heart
            item {
                AnimatedEntranceItem(index = 5) {
                    SoftBlushCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        onClick = { onNavigate(AppRoute.LOVE_CORNER) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PulsingHeartIcon(modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Love Corner",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            StatusPill(
                                label = "Kirim Pesan",
                                icon = Icons.Filled.AutoAwesome
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = latestLove?.let { "\"${it.message}\" — ${it.senderName}" }
                                ?: "Tulis catatan kasih sayang pertama untuk pasangan Anda hari ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Kotak Suara & Tawa Lucu Alshamira
            item {
                AnimatedEntranceItem(index = 5) {
                    DashboardVoiceSoundboardCard(
                        familyId = family?.id.orEmpty(),
                        voiceMemoriesState = voiceMemoriesState,
                        onResolveVoiceFile = onResolveVoiceFile,
                        onOpenVoiceTab = onOpenVoiceTab,
                        onQuickRecordVoice = onOpenVoiceTab
                    )
                }
            }

            // Kapsul Waktu Alshamira Spotlight
            item {
                AnimatedEntranceItem(index = 6) {
                    val capsules = (timeCapsulesState as? UiState.Success)?.data.orEmpty()
                    val now = System.currentTimeMillis()
                    val readyCount = capsules.count { it.unlockAtMillis <= now }
                    SoftBlushCard(
                        modifier = Modifier.testTag("dashboard_time_capsule_card"),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        onClick = {
                            CelebrationHaptics.triggerSoftTap(context)
                            onNavigate(AppRoute.TIME_CAPSULE)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.CardGiftcard,
                                    contentDescription = "Kapsul Waktu Alshamira",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Kapsul Waktu Alshamira",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusPill(
                                label = when {
                                    readyCount > 0 -> "$readyCount Siap Dibuka!"
                                    capsules.isNotEmpty() -> "${capsules.size} Tersimpan"
                                    else -> "Tulis Surat"
                                }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (capsules.isEmpty()) {
                                "Segel surat, foto, video, suara & dokumen untuk dibuka Alshamira di masa depan. Tersimpan permanen di Cloud."
                            } else {
                                val nextCap = capsules.first()
                                "Terbaru: \"${nextCap.title}\" (${nextCap.targetAgeLabel}) • Ketuk untuk lihat seluruh slide."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 9-Module Hub Grid
            item {
                AnimatedEntranceItem(index = 6) {
                    SectionHeader(
                        title = "Semua Modul Keluarga",
                        icon = Icons.Filled.AutoAwesome,
                        actionLabel = "Cloud Drive",
                        onActionClick = { onNavigate(AppRoute.CLOUD_STORAGE) }
                    )
                }
            }

            items(shortcuts.chunked(2).size) { rowIndex ->
                val pair = shortcuts.chunked(2)[rowIndex]
                AnimatedEntranceItem(index = 6 + rowIndex) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (item in pair) {
                            SoftBlushCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(item.tag),
                                onClick = { onNavigate(item.route) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.route.titleId,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.route.titleId,
                                            style = MaterialTheme.typography.titleSmall,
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
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Upcoming Event preview
            if (events.isNotEmpty()) {
                item {
                    AnimatedEntranceItem(index = 10) {
                        Column {
                            SectionHeader(
                                title = "Agenda Terdekat",
                                icon = Icons.Filled.EventAvailable,
                                actionLabel = "Lihat Semua",
                                onActionClick = { onNavigate(AppRoute.PLANNER) }
                            )
                            val nextEvent = events.first()
                            SoftBlushCard(onClick = { onNavigate(AppRoute.PLANNER) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(nextEvent.title, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${formatDateId(nextEvent.eventDateMillis)} • ${nextEvent.location ?: "Rumah"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (showAddCountdownDialog) {
        AddSpecialMomentDialog(
            onDismiss = { showAddCountdownDialog = false },
            onSave = { title, targetMillis, withAlarm ->
                onAddSpecialMoment(title, targetMillis, withAlarm)
            }
        )
    }
}

private fun buildCountdowns(
    events: List<PlannerEvent>,
    baby: BabyProfile?,
    nextVaccine: BabyVaccination?
): List<SpecialCountdownItem> {
    val now = System.currentTimeMillis()
    val list = mutableListOf<SpecialCountdownItem>()

    events
        .filter { it.eventDateMillis >= now - 86_400_000L }
        .sortedBy { it.eventDateMillis }
        .take(3)
        .forEach { ev ->
            val icon = if (ev.category == EventCategory.SPESIAL.name) Icons.Filled.Celebration else Icons.Filled.EventAvailable
            list.add(
                SpecialCountdownItem(
                    id = "ev_${ev.id}_${ev.eventDateMillis}",
                    title = ev.title,
                    subtitle = formatDateId(ev.eventDateMillis),
                    targetMillis = ev.eventDateMillis,
                    icon = icon
                )
            )
        }

    if (nextVaccine != null && nextVaccine.scheduledAtMillis >= now - 86_400_000L) {
        list.add(
            SpecialCountdownItem(
                id = "vac_${nextVaccine.id}",
                title = "Vaksin ${nextVaccine.vaccineName}",
                subtitle = formatDateId(nextVaccine.scheduledAtMillis),
                targetMillis = nextVaccine.scheduledAtMillis,
                icon = Icons.Filled.Vaccines
            )
        )
    }

    if (baby != null && baby.birthDateMillis > 0L) {
        val nextBday = nextAnnualOccurrence(baby.birthDateMillis)
        list.add(
            SpecialCountdownItem(
                id = "bday_${baby.id}",
                title = "Ulang Tahun ${baby.nickname}",
                subtitle = formatDateId(nextBday),
                targetMillis = nextBday,
                icon = Icons.Filled.ChildCare
            )
        )
    }

    if (list.isEmpty()) {
        list.add(
            SpecialCountdownItem(
                id = "placeholder_anniv",
                title = "Anniversary & Momen Keluarga",
                subtitle = "Ketuk + Momen untuk atur tanggal",
                targetMillis = now + TimeUnit.DAYS.toMillis(30L),
                icon = Icons.Filled.Favorite,
                isPlaceholder = true
            )
        )
        list.add(
            SpecialCountdownItem(
                id = "placeholder_milad",
                title = "Milad Alshamira",
                subtitle = "Lengkapi tanggal lahir di tab Alshamira",
                targetMillis = now + TimeUnit.DAYS.toMillis(90L),
                icon = Icons.Filled.Celebration,
                isPlaceholder = true
            )
        )
    }
    return list.distinctBy { it.title }.take(5)
}

private fun nextAnnualOccurrence(originMillis: Long): Long {
    val nowCal = Calendar.getInstance()
    val originCal = Calendar.getInstance().apply { timeInMillis = originMillis }
    val next = Calendar.getInstance().apply {
        set(Calendar.MONTH, originCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, originCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
    }
    if (next.timeInMillis < nowCal.timeInMillis) {
        next.add(Calendar.YEAR, 1)
    }
    return next.timeInMillis
}
