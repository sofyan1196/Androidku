package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.core.calculateBabyAgeLabel
import com.example.core.formatDateId
import com.example.core.formatRupiahCompact
import com.example.data.local.PendingUploadEntity
import com.example.data.local.UploadQueueStatus
import com.example.data.model.BabyGrowth
import com.example.data.model.BabyProfile
import com.example.data.model.BabyVaccination
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.model.FinanceTransaction
import com.example.data.model.LoveMessage
import com.example.data.model.MemberRole
import com.example.data.model.PlannerEvent
import com.example.data.model.PlannerTask
import com.example.data.model.TaskStatus
import com.example.data.model.TransactionType
import com.example.data.model.VaccineStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SoftSageContainer

enum class AppRoute(val route: String, val titleId: String) {
    DASHBOARD("dashboard", "Beranda"),
    PLANNER("planner", "Planner"),
    FINANCE("finance", "Keuangan"),
    BABY_JOURNAL("baby_journal", "Alshamira"),
    MEMORIES("memories", "Memori"),
    MY_HOME("my_home", "My Home"),
    LOVE_CORNER("love_corner", "Love Corner"),
    MY_JOURNAL("my_journal", "My Journal"),
    SETTINGS("settings", "Pengaturan"),
    CLOUD_STORAGE("cloud_storage", "Penyimpanan Cloud")
}

private data class HubShortcut(
    val route: AppRoute,
    val subtitle: String,
    val icon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    member: FamilyMember,
    family: Family?,
    eventsState: UiState<List<PlannerEvent>>,
    tasksState: UiState<List<PlannerTask>>,
    transactionsState: UiState<List<FinanceTransaction>>,
    babyProfilesState: UiState<List<BabyProfile>>,
    growthState: UiState<List<BabyGrowth>>,
    vaccinationsState: UiState<List<BabyVaccination>>,
    loveMessagesState: UiState<List<LoveMessage>>,
    uploadQueue: List<PendingUploadEntity>,
    unreadNotifications: Int,
    onNavigate: (AppRoute) -> Unit,
    onOpenNotifications: () -> Unit
) {
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val baby = (babyProfilesState as? UiState.Success)?.data?.firstOrNull()
    val latestGrowth = (growthState as? UiState.Success)?.data?.lastOrNull()
    val nextVaccine = (vaccinationsState as? UiState.Success)?.data
        ?.firstOrNull { it.status == VaccineStatus.TERJADWAL.name }
    val latestLove = (loveMessagesState as? UiState.Success)?.data?.firstOrNull()

    val pendingUploadsCount = uploadQueue.count { it.status != UploadQueueStatus.SELESAI.name }
    val totalIncome = transactions.filter { it.txType == TransactionType.PEMASUKAN.name }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.txType == TransactionType.PENGELUARAN.name }.sumOf { it.amount }
    val openTasksCount = tasks.count { it.status != TaskStatus.SELESAI.name }

    val shortcuts = listOf(
        HubShortcut(AppRoute.PLANNER, "Jadwal & Tugas", Icons.Filled.CalendarMonth, "hub_planner"),
        HubShortcut(AppRoute.FINANCE, "Anggaran & Kas", Icons.Filled.AccountBalanceWallet, "hub_finance"),
        HubShortcut(AppRoute.BABY_JOURNAL, "Jurnal Alshamira", Icons.Filled.ChildCare, "hub_baby"),
        HubShortcut(AppRoute.MEMORIES, "Galeri Keluarga", Icons.Filled.PhotoLibrary, "hub_memories"),
        HubShortcut(AppRoute.MY_HOME, "Belanja & Resep", Icons.Filled.Home, "hub_my_home"),
        HubShortcut(AppRoute.LOVE_CORNER, "Pesan Pasangan", Icons.Filled.Favorite, "hub_love_corner"),
        HubShortcut(AppRoute.MY_JOURNAL, "Catatan Pribadi", Icons.Filled.AutoStories, "hub_my_journal"),
        HubShortcut(AppRoute.SETTINGS, "Akun & Drive", Icons.Filled.Settings, "hub_settings")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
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
            },
            actions = {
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
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_banner),
                        contentDescription = "Banner Rumah Kecil Kita",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val roleLabel = if (member.role == MemberRole.ADMIN.name) {
                                    MemberRole.ADMIN.labelId
                                } else {
                                    MemberRole.FAMILY_MEMBER.labelId
                                }
                                StatusPill(label = roleLabel)

                                val driveConnected = family?.driveConnected == true
                                StatusPill(
                                    label = if (driveConnected) "Drive Terhubung" else "Drive Belum Terhubung",
                                    containerColor = if (driveConnected) SoftSageContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (driveConnected) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column {
                                Text(
                                    text = "Rumah Kecil Kita",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${events.size} agenda • $openTasksCount tugas aktif",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (pendingUploadsCount > 0) {
                item {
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
                                    text = "Foto lokal tetap aman sampai Google Drive mengonfirmasi unggahan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Summary Row: Finance + Baby Alshamira
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SoftBlushCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppRoute.FINANCE) }
                    ) {
                        Text(
                            text = "Keuangan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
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
                                    .size(34.dp)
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
                        Text(
                            text = nextVaccine?.let { "Vaksin: ${it.vaccineName}" } ?: "Tumbuh kembang aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Latest Love Corner spotlight
            item {
                SoftBlushCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { onNavigate(AppRoute.LOVE_CORNER) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Love Corner",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Love Corner",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = latestLove?.let { "\"${it.message}\" — ${it.senderName}" }
                            ?: "Tulis catatan kasih sayang pertama untuk pasangan Anda hari ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 9-Module Hub Grid
            item {
                SectionHeader(
                    title = "Semua Modul Keluarga",
                    actionLabel = "Penyimpanan Drive",
                    onActionClick = { onNavigate(AppRoute.CLOUD_STORAGE) }
                )
            }

            items(shortcuts.chunked(2).size) { rowIndex ->
                val pair = shortcuts.chunked(2)[rowIndex]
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
                                Column {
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
                            }
                        }
                    }
                }
            }

            // Upcoming Event preview
            if (events.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Agenda Terdekat",
                        actionLabel = "Lihat Semua",
                        onActionClick = { onNavigate(AppRoute.PLANNER) }
                    )
                    val nextEvent = events.first()
                    SoftBlushCard(onClick = { onNavigate(AppRoute.PLANNER) }) {
                        Text(nextEvent.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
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
