package com.example.ui.screens

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.local.PendingUploadEntity
import com.example.data.local.UploadQueueStatus
import com.example.data.model.AppNotification
import com.example.data.model.DriveFolderKey
import com.example.data.model.Family
import com.example.data.model.FamilyInvite
import com.example.data.model.FamilyMember
import com.example.data.model.MemberRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SoftSageContainer
import com.example.ui.viewmodel.DriveStorageUiState
import com.example.ui.viewmodel.FamilyShellViewModel

@Composable
fun SettingsScreen(
    member: FamilyMember,
    family: Family,
    familyMembers: List<FamilyMember>,
    adminInvites: List<FamilyInvite>,
    uploadQueue: List<PendingUploadEntity>,
    shellViewModel: FamilyShellViewModel,
    onOpenCloudStorage: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "Pengaturan",
                subtitle = "Keluarga, peran & penyimpanan awan",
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

            if (member.isAdmin && adminInvites.isNotEmpty()) {
                item {
                    SectionHeader(title = "Kode Undangan Aktif")
                }
                items(adminInvites.filter { it.active }, key = { it.id }) { inv ->
                    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Kode: ${inv.code}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Bagikan kode ini ke Himmatul untuk bergabung sebagai Anggota Keluarga.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
fun NotificationsDialog(
    notificationsState: UiState<List<AppNotification>>,
    onMarkRead: (String) -> Unit,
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
                    items(list.take(10), key = { it.id }) { notif ->
                        SoftBlushCard(
                            onClick = {
                                if (notif.readStatus == "UNREAD") onMarkRead(notif.id)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                if (notif.readStatus == "UNREAD") {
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
