package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.data.local.AlarmToneMode
import com.example.data.local.NotificationCategory
import com.example.data.local.PendingUploadEntity
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePalette
import com.example.data.local.UploadQueueStatus
import com.example.data.local.UserAppPreferences
import com.example.data.model.AppNotification
import com.example.data.model.DriveFolderKey
import com.example.data.model.Family
import com.example.data.model.FamilyInvite
import com.example.data.model.FamilyMember
import com.example.data.model.MemberRole
import com.example.notifications.FamilyAlarmManager
import com.example.notifications.FamilyChatNotificationManager
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SoftSageContainer
import com.example.ui.viewmodel.DriveStorageUiState
import com.example.ui.viewmodel.FamilyShellViewModel
import com.example.widget.FamilyHomeWidgetProvider
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    member: FamilyMember,
    family: Family,
    familyMembers: List<FamilyMember>,
    adminInvites: List<FamilyInvite>,
    uploadQueue: List<PendingUploadEntity>,
    preferences: UserAppPreferences,
    shellViewModel: FamilyShellViewModel,
    fcmTokenReady: Boolean = false,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateThemePalette: (ThemePalette) -> Unit,
    onUpdateAlarmSettings: (Boolean, AlarmToneMode) -> Unit,
    onToggleDailyRoutineAlarm: (Boolean, Int, Int) -> Unit,
    onUpdateNotificationCategory: (NotificationCategory, Boolean) -> Unit = { _, _ -> },
    onRemoveHeroPhoto: (String) -> Unit,
    onOpenCloudStorage: () -> Unit,
    onReplayDedication: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var hasNotifPerm by remember {
        mutableStateOf(FamilyAlarmManager.hasNotificationPermission(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            FamilyAlarmManager.stopPreviewTone()
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) {
            FamilyAlarmManager.playPreviewTone(context, preferences.alarmToneMode)
            FamilyAlarmManager.triggerImmediateNotification(
                context = context,
                alarmId = 8801,
                title = "Tes Alarm Rumah Kecil Kita",
                body = "Notifikasi & musik pengingat aktif di HP Anda.",
                toneMode = preferences.alarmToneMode
            )
            isPreviewPlaying = true
        }
    }

    val chatNotifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) {
            val partnerDemoName = if (member.isAdmin) "Himmatul Amanah" else "Sofyan Hadi"
            FamilyChatNotificationManager.showCoupleChatMessageNotification(
                context = context,
                senderName = partnerDemoName,
                body = "Sayang, notifikasi Chat Berdua gaya WhatsApp sudah aktif! 💕",
                isMissYou = false
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "Pengaturan",
                subtitle = "Tema malam, alarm musik, keluarga & cloud",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.displayName, style = MaterialTheme.typography.titleLarge)
                            Text(
                                family.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = if (member.isAdmin) MemberRole.ADMIN.labelId else MemberRole.FAMILY_MEMBER.labelId
                        )
                    }
                }
            }

            // Soft Night Mode & Pastel Palette Selector
            item {
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.DarkMode,
                            contentDescription = "Mode Malam Lembut",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Tampilan & Mode Malam Lembut", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Nyaman untuk mata saat menemani Alshamira di malam hari.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(mode.labelId) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Palet Warna",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Nuansa Warna Pastel", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemePalette.entries.forEach { palette ->
                            FilterChip(
                                selected = preferences.themePalette == palette,
                                onClick = { onUpdateThemePalette(palette) },
                                label = { Text(palette.labelId) },
                                modifier = Modifier.testTag("theme_palette_${palette.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // WhatsApp-Style Chat & Family Push Notification Settings
            item {
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MarkChatUnread,
                                contentDescription = "Notifikasi Chat dan Keluarga",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Notifikasi Chat & Keluarga", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Muncul di layar kunci seperti WhatsApp & langsung buka Chat Berdua.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            label = when {
                                !hasNotifPerm -> "Izin Belum Aktif"
                                fcmTokenReady -> "Push Siap"
                                else -> "Sinkron Aktif"
                            },
                            containerColor = if (hasNotifPerm) SoftSageContainer else MaterialTheme.colorScheme.errorContainer,
                            contentColor = if (hasNotifPerm) SageSuccess else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                chatNotifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_enable_notif_perm_button")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Izinkan Notifikasi Layar Kunci")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    NotificationToggleRow(
                        title = "Chat Berdua, Foto & Suara",
                        subtitle = "Tampilkan pesan pasangan terbaru berkelompok seperti WhatsApp.",
                        checked = preferences.notifCoupleChatEnabled,
                        testTag = "settings_notif_chat_switch",
                        onCheckedChange = { onUpdateNotificationCategory(NotificationCategory.COUPLE_CHAT, it) }
                    )
                    NotificationToggleRow(
                        title = "Sinyal Rindu & Ajakan Kencan",
                        subtitle = "Getar detak rindu & undangan kencan berdua dari pasangan.",
                        checked = preferences.notifMissYouAndDateEnabled,
                        testTag = "settings_notif_miss_date_switch",
                        onCheckedChange = { onUpdateNotificationCategory(NotificationCategory.MISS_YOU_AND_DATE, it) }
                    )
                    NotificationToggleRow(
                        title = "Love Corner & Kapsul Waktu",
                        subtitle = "Catatan cinta baru & pengingat kapsul waktu Alshamira terbuka.",
                        checked = preferences.notifLoveAndCapsuleEnabled,
                        testTag = "settings_notif_love_capsule_switch",
                        onCheckedChange = { onUpdateNotificationCategory(NotificationCategory.LOVE_AND_CAPSULE, it) }
                    )
                    NotificationToggleRow(
                        title = "Vaksin & Kabar Alshamira",
                        subtitle = "Jadwal imunisasi, tumbuh kembang, momen & catatan sehat.",
                        checked = preferences.notifAlshamiraUpdatesEnabled,
                        testTag = "settings_notif_alshamira_switch",
                        onCheckedChange = { onUpdateNotificationCategory(NotificationCategory.ALSHAMIRA_UPDATES, it) }
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !FamilyAlarmManager.hasNotificationPermission(context)
                            ) {
                                chatNotifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val partnerDemoName = if (member.isAdmin) "Himmatul Amanah" else "Sofyan Hadi"
                                FamilyChatNotificationManager.showCoupleChatMessageNotification(
                                    context = context,
                                    senderName = partnerDemoName,
                                    body = "Sayang, notifikasi Chat Berdua gaya WhatsApp sudah aktif! 💕",
                                    isMissYou = false
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_test_chat_notif_button")
                    ) {
                        Icon(Icons.Filled.MarkChatUnread, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Tes Notif Chat Berdua")
                    }
                }
            }

            // Musical Local Alarm & Daily Routine Notifications
            item {
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Alarm,
                                contentDescription = "Alarm Pengingat",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Pengingat Otomatis & Alarm HP", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Bunyi musik/nada alarm untuk imunisasi, agenda & rutinitas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.alarmEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateAlarmSettings(enabled, preferences.alarmToneMode)
                            },
                            modifier = Modifier.testTag("settings_alarm_enabled_switch")
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Pilih Suara Pengingat", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AlarmToneMode.entries.forEach { tone ->
                            FilterChip(
                                selected = preferences.alarmToneMode == tone,
                                onClick = { onUpdateAlarmSettings(preferences.alarmEnabled, tone) },
                                label = { Text(tone.labelId) },
                                modifier = Modifier.testTag("alarm_tone_${tone.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alarm Rutinitas Harian (${String.format("%02d:%02d", preferences.dailyRoutineHour, preferences.dailyRoutineMinute)} WIB)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Mengingatkan cek vitamin, menu, & jadwal Alshamira setiap hari.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.dailyRoutineAlarmEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !FamilyAlarmManager.hasNotificationPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onToggleDailyRoutineAlarm(
                                    enabled,
                                    preferences.dailyRoutineHour,
                                    preferences.dailyRoutineMinute
                                )
                            },
                            modifier = Modifier.testTag("settings_daily_alarm_switch")
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            7 to 0,
                            7 to 30,
                            19 to 30,
                            20 to 30
                        ).forEach { (h, m) ->
                            val selected = preferences.dailyRoutineHour == h && preferences.dailyRoutineMinute == m
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onToggleDailyRoutineAlarm(preferences.dailyRoutineAlarmEnabled, h, m)
                                },
                                label = { Text(String.format("%02d:%02d", h, m)) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !FamilyAlarmManager.hasNotificationPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    FamilyAlarmManager.playPreviewTone(context, preferences.alarmToneMode)
                                    FamilyAlarmManager.triggerImmediateNotification(
                                        context = context,
                                        alarmId = 8801,
                                        title = "Tes Alarm Rumah Kecil Kita",
                                        body = "Notifikasi & musik pengingat aktif di HP Anda.",
                                        toneMode = preferences.alarmToneMode
                                    )
                                    isPreviewPlaying = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_test_alarm_button")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Bunyikan Alarm Tes")
                        }
                        if (isPreviewPlaying) {
                            OutlinedButton(
                                onClick = {
                                    FamilyAlarmManager.stopPreviewTone()
                                    isPreviewPlaying = false
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.StopCircle, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Stop")
                            }
                        }
                    }
                }
            }

            // Custom Hero Photos management
            if (preferences.customHeroPhotoPaths.isNotEmpty()) {
                item {
                    SectionHeader(title = "Foto Sampul Beranda Kustom (${preferences.customHeroPhotoPaths.size})")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(preferences.customHeroPhotoPaths, key = { it }) { path ->
                            SoftBlushCard(modifier = Modifier.width(140.dp)) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Foto Beranda Kustom",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(90.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Foto Kustom", style = MaterialTheme.typography.labelSmall)
                                    IconButton(
                                        onClick = { onRemoveHeroPhoto(path) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Hapus foto beranda",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Home Screen Mini Widget Pin Card
            item {
                SoftBlushCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = SoftSageContainer.copy(alpha = 0.6f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = "Widget Layar Depan",
                            tint = SageSuccess
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Widget Mini Layar Depan HP", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Tampilkan menu harian keluarga & pesan cinta terbaru langsung di layar beranda HP.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            FamilyHomeWidgetProvider.updateAllWidgets(context)
                            val pinned = FamilyHomeWidgetProvider.requestPinWidget(context)
                            if (!pinned) {
                                Toast.makeText(
                                    context,
                                    "Tekan lama layar depan HP → Widget → pilih Rumah Kecil Kita.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_pin_widget_button")
                    ) {
                        Icon(Icons.Filled.Widgets, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pasang Widget Menu & Cinta")
                    }
                }
            }

            // Cloud Storage shortcut
            item {
                SoftBlushCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_cloud_storage_card"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    onClick = onOpenCloudStorage
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (family.driveConnected) Icons.Filled.CloudDone else Icons.Filled.CloudSync,
                            contentDescription = "Cloud Storage",
                            tint = if (family.driveConnected) SageSuccess else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Penyimpanan Cloud (Google Drive)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (family.driveConnected) "Terhubung: ${family.driveEmail ?: "Drive Keluarga"}"
                                else "Hubungkan satu akun Google Drive keluarga (OAuth 2.0)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            // Replay Husband Dedication Splash
            item {
                SoftBlushCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_replay_dedication_card"),
                    onClick = onReplayDedication
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Pesan Pembuka",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pesan Pembuka dari Sofyan Hadi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Putar ulang halaman sambutan & dedikasi untuk Himmatul dan Alshamira",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

            // Family Members Roster
            item {
                SectionHeader(
                    title = "Anggota Keluarga (${familyMembers.size})",
                    actionLabel = if (member.isAdmin) "Buat Undangan" else null,
                    onActionClick = if (member.isAdmin) {
                        { shellViewModel.createInviteCode() }
                    } else null
                )
            }

            items(familyMembers, key = { it.id }) { fm ->
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(fm.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = fm.relationLabel ?: if (fm.isAdmin) "Administrator" else "Anggota Keluarga",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = if (fm.isAdmin) "ADMIN" else "ANGGOTA"
                        )
                    }
                }
            }

            val activeInvites = adminInvites.filter { it.active }
            if (member.isAdmin && activeInvites.isEmpty() && familyMembers.size < 2) {
                item {
                    SoftBlushCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.GroupAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Undang Istri Bergabung 💕", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Buat kode unik lalu kirim ke WhatsApp Himmatul agar bisa chat berdua & sinkron data keluarga.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { shellViewModel.createInviteCode() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_create_invite_button")
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Buat Kode Undangan Istri")
                        }
                    }
                }
            }

            if (member.isAdmin && activeInvites.isNotEmpty()) {
                item {
                    SectionHeader(title = "Kode Undangan Aktif")
                }
                items(activeInvites, key = { it.id }) { inv ->
                    var copiedJustNow by remember(inv.code) { mutableStateOf(false) }
                    SoftBlushCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.GroupAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kode: ${inv.code}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Minta Himmatul login Google di aplikasinya → pilih \"Gabung dengan Kode\" → masukkan kode di atas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Kode Undangan Our Little Home", inv.code))
                                    copiedJustNow = true
                                    Toast.makeText(context, "Kode ${inv.code} disalin", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("copy_invite_code_${inv.code}")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Salin Kode", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (copiedJustNow) "Tersalin ✓" else "Salin Kode")
                            }
                            Button(
                                onClick = {
                                    val shareText = buildString {
                                        append("Sayang, ayo gabung ke aplikasi rumah tangga kita \"Our Little Home\" 💕\n\n")
                                        append("1. Login pakai akun Google kamu di aplikasi.\n")
                                        append("2. Pilih \"Gabung dengan Kode Undangan\".\n")
                                        append("3. Masukkan kode ini: ${inv.code}\n\n")
                                        append("Ditunggu di Chat Berdua ya! ❤️")
                                    }
                                    val waIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                        setPackage("com.whatsapp")
                                    }
                                    val launchedWa = runCatching {
                                        context.startActivity(waIntent)
                                        true
                                    }.getOrDefault(false)
                                    if (!launchedWa) {
                                        val fallbackIntent = Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            },
                                            "Bagikan Kode Undangan"
                                        )
                                        context.startActivity(fallbackIntent)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_invite_whatsapp_${inv.code}")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Bagikan ke WhatsApp", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bagikan WA")
                            }
                        }
                    }
                }
            }

            // Offline Queue Status
            item {
                SectionHeader(
                    title = "Antrean Unggah Offline (${uploadQueue.size})",
                    actionLabel = if (uploadQueue.any { it.status == UploadQueueStatus.SELESAI.name }) "Bersihkan" else null,
                    onActionClick = { shellViewModel.clearCompletedUploads() }
                )
                if (uploadQueue.isEmpty()) {
                    EmptyStateCard(
                        title = "Tidak ada antrean tertunda",
                        description = "Semua foto/video yang Anda pilih akan masuk antrean aman di sini sebelum diunggah ke Drive."
                    )
                }
            }

            items(uploadQueue, key = { it.id }) { item ->
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.fileName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${item.status} • Percobaan ${item.retryCount}" +
                                    (item.errorMessage?.let { " • $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (item.status == UploadQueueStatus.GAGAL.name || item.status == UploadQueueStatus.MENUNGGU.name) {
                            TextButton(onClick = { com.example.worker.MediaUploadWorker.enqueue(context) }) {
                                Text("Unggah")
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_sign_out_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Keluar dari Akun Google")
                }
            }
        }
    }
}

@Composable
fun CloudStorageScreen(
    member: FamilyMember,
    family: Family,
    driveState: DriveStorageUiState,
    shellViewModel: FamilyShellViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "Cloud Storage",
                subtitle = "Google Drive API V3 (OAuth 2.0 Web App)",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SoftBlushCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (family.driveConnected) SoftSageContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (family.driveConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = "Status Google Drive",
                            tint = if (family.driveConnected) SageSuccess else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (family.driveConnected) "Google Drive Terhubung" else "Google Drive Belum Terhubung",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = family.driveEmail?.takeIf { it.isNotBlank() }
                                    ?: "Scope aman: https://www.googleapis.com/auth/drive.file",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!driveState.backendConfigured) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Catatan konfigurasi: Isi CLOUD_RUN_DRIVE_BASE_URL pada panel Secrets/.env dengan URL backend gratis (Render.com) atau Cloud Run.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (!driveState.statusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = driveState.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 4 Required Google Drive Controls
            item {
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Kontrol Koneksi Google Drive", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Refresh token Google Drive dienkripsi AES-256-GCM di server (koleksi privat / Secret Manager) dan tidak pernah disimpan di HP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))

                    if (driveState.isLoading) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Memproses permintaan ke backend Drive...")
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    Button(
                        onClick = {
                            shellViewModel.connectGoogleDrive { authUrl ->
                                CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(authUrl))
                            }
                        },
                        enabled = !driveState.isLoading && member.isAdmin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("connect_drive_button")
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Connect Google Drive")
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { shellViewModel.checkDriveConnection() },
                        enabled = !driveState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_drive_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Check Connection")
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { shellViewModel.syncDriveStorageFolders() },
                        enabled = !driveState.isLoading && member.isAdmin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sync_storage_button")
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sync Storage")
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { shellViewModel.disconnectGoogleDrive() },
                        enabled = !driveState.isLoading && member.isAdmin,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("disconnect_drive_button")
                    ) {
                        Icon(Icons.Filled.LinkOff, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Disconnect Google Drive")
                    }

                    if (!member.isAdmin) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Hanya Administrator (Sofyan) yang dapat menghubungkan, menyinkronkan, atau memutuskan akun Drive keluarga.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 5 Drive Folders Checklist
            item {
                SectionHeader(title = "Struktur Folder Our Little Home/")
            }

            items(DriveFolderKey.entries) { key ->
                val folderId = family.driveFolderIds?.get(key.ruleKey)
                    ?: family.driveFolderIds?.get(key.folderName)
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Our Little Home/${key.folderName}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (!folderId.isNullOrBlank()) "ID: $folderId" else "Belum disinkronkan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!folderId.isNullOrBlank()) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Tersinkron", tint = SageSuccess)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun NotificationsDialog(
    notificationsState: UiState<List<AppNotification>>,
    onMarkRead: (String) -> Unit,
    onOpenModule: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val list = (notificationsState as? UiState.Success)?.data.orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notifikasi Keluarga") },
        text = {
            if (list.isEmpty()) {
                Text(
                    "Belum ada notifikasi baru saat ini.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list.take(15), key = { it.id }) { notif ->
                        SoftBlushCard(
                            onClick = {
                                if (notif.readStatus == "UNREAD") onMarkRead(notif.id)
                                onOpenModule(notif.moduleKey)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    notif.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                if (notif.readStatus == "UNREAD") {
                                    Spacer(Modifier.width(6.dp))
                                    StatusPill(label = "Baru")
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(notif.body, style = MaterialTheme.typography.bodySmall)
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
