package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.core.calculateBabyAgeLabel
import com.example.core.formatDateId
import com.example.core.formatDateTimeId
import com.example.core.safeEnumValue
import com.example.data.local.AlarmToneMode
import com.example.data.model.BabyGrowth
import com.example.data.model.BabyHealthCategory
import com.example.data.model.BabyHealthLog
import com.example.data.model.BabyMilestone
import com.example.data.model.BabyProfile
import com.example.data.model.BabyVaccination
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.model.MilestoneCategory
import com.example.data.model.VaccineStatus
import com.example.ui.components.BabyVoiceMemoriesTabContent
import com.example.ui.components.CelebrationHaptics
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SoftSageContainer
import com.example.ui.viewmodel.BabyJournalViewModel
import com.example.ui.viewmodel.TimeCapsuleAndVoiceViewModel

@Composable
fun BabyJournalScreen(
    family: Family,
    member: FamilyMember,
    profilesState: UiState<List<BabyProfile>>,
    growthState: UiState<List<BabyGrowth>>,
    vaccinationsState: UiState<List<BabyVaccination>>,
    milestonesState: UiState<List<BabyMilestone>>,
    healthLogsState: UiState<List<BabyHealthLog>>,
    alarmToneMode: AlarmToneMode,
    initialTab: Int = 0,
    viewModel: BabyJournalViewModel,
    capsuleVoiceVm: TimeCapsuleAndVoiceViewModel,
    onOpenRecapPdf: () -> Unit = {},
    onOpenEmergencyContacts: () -> Unit = {},
    onOpenTimeCapsule: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var confettiTrigger by remember { mutableIntStateOf(0) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showAddGrowthDialog by remember { mutableStateOf(false) }
    var showAddVaccineDialog by remember { mutableStateOf(false) }
    var showAddMilestoneDialog by remember { mutableStateOf(false) }
    var showAddHealthDialog by remember { mutableStateOf(false) }
    var presetHealthCategory by remember { mutableStateOf(BabyHealthCategory.SUHU) }
    var presetHealthTitle by remember { mutableStateOf("") }
    var presetHealthValue by remember { mutableStateOf("") }

    val voiceMemoriesState by capsuleVoiceVm.voiceMemoriesState.collectAsStateWithLifecycle()
    val isVoiceBusy by capsuleVoiceVm.isBusy.collectAsStateWithLifecycle()

    val profile = (profilesState as? UiState.Success)?.data?.firstOrNull()
    val babyId = profile?.id?.ifBlank { "${family.id}_alshamira" } ?: "${family.id}_alshamira"

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                ModuleTopBar(
                    title = "Jurnal Alshamira",
                    subtitle = "Tumbuh kembang, suara lucu, kapsul & kesehatan"
                )
            },
            floatingActionButton = {
                if (selectedTab < 4) {
                    FloatingActionButton(
                        onClick = {
                            CelebrationHaptics.triggerSoftTap(context)
                            when (selectedTab) {
                                0 -> showAddGrowthDialog = true
                                1 -> showAddVaccineDialog = true
                                2 -> showAddMilestoneDialog = true
                                else -> {
                                    presetHealthCategory = BabyHealthCategory.SUHU
                                    presetHealthTitle = ""
                                    presetHealthValue = ""
                                    showAddHealthDialog = true
                                }
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("baby_add_fab")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Tambah catatan anak")
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            // Alshamira Profile Card with Real Photo
            SoftBlushCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_baby_alshamira),
                        contentDescription = "Alshamira",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.fullName ?: "Alshamira",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = if (profile != null) calculateBabyAgeLabel(profile.birthDateMillis)
                            else "Ketuk pensil untuk lengkapi tanggal lahir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (profile?.bloodType?.isNotBlank() == true) {
                            Spacer(Modifier.height(4.dp))
                            StatusPill(label = "Gol. Darah ${profile.bloodType}")
                        }
                    }
                    IconButton(onClick = { showProfileDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Ubah profil Alshamira")
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenRecapPdf,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("baby_open_recap_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rekap PDF", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenEmergencyContacts,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("baby_open_emergency_button")
                ) {
                    Icon(Icons.Filled.LocalHospital, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Darurat", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = {
                        CelebrationHaptics.triggerSoftTap(context)
                        onOpenTimeCapsule()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("baby_open_capsule_button")
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kapsul", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Tumbuh", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Vaksin", maxLines = 1) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Milestone", maxLines = 1) })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Kesehatan", maxLines = 1) })
                Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Suara", maxLines = 1) })
            }

            when (selectedTab) {
                0 -> {
                    when (growthState) {
                        is UiState.Loading -> LoadingStateBox()
                        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(growthState.message) }
                        is UiState.Success -> {
                            val records = growthState.data
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (records.size >= 2) {
                                    item { GrowthWeightChartCard(records) }
                                }
                                if (records.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            title = "Belum ada catatan pengukuran",
                                            description = "Catat berat badan, tinggi badan, dan lingkar kepala Alshamira setiap bulan."
                                        )
                                    }
                                } else {
                                    items(records.reversed(), key = { it.id }) { item ->
                                        SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                formatDateId(item.measuredAtMillis),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Berat: ${item.weightKg} kg", style = MaterialTheme.typography.titleSmall)
                                                Text("Tinggi: ${item.heightCm} cm", style = MaterialTheme.typography.titleSmall)
                                                Text("LK: ${item.headCircumferenceCm} cm", style = MaterialTheme.typography.titleSmall)
                                            }
                                            if (!item.notes.isNullOrBlank()) {
                                                Spacer(Modifier.height(6.dp))
                                                Text(item.notes, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    when (vaccinationsState) {
                        is UiState.Loading -> LoadingStateBox()
                        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(vaccinationsState.message) }
                        is UiState.Success -> {
                            val vaccines = vaccinationsState.data
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    SoftBlushCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Template Imunisasi IDAI", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "Isi otomatis jadwal HB-0 s/d Campak MR + pengingat alarm.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.applyIdaiVaccineTemplates(
                                                    familyId = family.id,
                                                    memberUids = family.memberUids,
                                                    babyId = babyId,
                                                    birthDateMillis = profile?.birthDateMillis ?: 0L,
                                                    existingVaccines = vaccines,
                                                    context = context,
                                                    toneMode = alarmToneMode
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("baby_vaccine_template_button")
                                        ) {
                                            Text("Isi Jadwal Imunisasi Siap Pakai")
                                        }
                                    }
                                }

                                if (vaccines.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            title = "Jadwal imunisasi masih kosong",
                                            description = "Ketuk tombol template di atas agar semua jadwal vaksin langsung terisi."
                                        )
                                    }
                                } else {
                                    items(vaccines, key = { it.id }) { vac ->
                                        val done = vac.status == VaccineStatus.SELESAI.name
                                        SoftBlushCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                if (!done) {
                                                    CelebrationHaptics.triggerCelebration(context)
                                                    confettiTrigger += 1
                                                } else {
                                                    CelebrationHaptics.triggerSoftTap(context)
                                                }
                                                viewModel.toggleVaccination(vac)
                                            }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                    contentDescription = vac.status,
                                                    tint = if (done) SageSuccess else MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "${vac.vaccineName} (${vac.doseLabel})",
                                                        style = MaterialTheme.typography.titleMedium
                                                    )
                                                    Text(
                                                        text = "Jadwal: ${formatDateId(vac.scheduledAtMillis)} • ${vac.clinicName ?: "Posyandu/Klinik"}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                StatusPill(
                                                    label = if (done) "Selesai" else "Terjadwal",
                                                    containerColor = if (done) SoftSageContainer else MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = if (done) SageSuccess else MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    when (milestonesState) {
                        is UiState.Loading -> LoadingStateBox()
                        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(milestonesState.message) }
                        is UiState.Success -> {
                            val milestones = milestonesState.data
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.applyMilestoneTemplates(
                                                familyId = family.id,
                                                memberUids = family.memberUids,
                                                babyId = babyId,
                                                existingMilestones = milestones
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("baby_milestone_template_button")
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Isi Checklist Milestone Bayi")
                                    }
                                }
                                if (milestones.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            title = "Abadikan milestone pertama Alshamira",
                                            description = "Gunakan checklist siap pakai di atas atau ketuk + untuk menulis momen baru."
                                        )
                                    }
                                } else {
                                    items(milestones, key = { it.id }) { item ->
                                        val cat = safeEnumValue(item.category, MilestoneCategory.MOTORIK)
                                        SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                StatusPill(label = cat.labelId)
                                                Text(
                                                    formatDateId(item.achievedAtMillis),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                                            if (!item.story.isNullOrBlank()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(item.story, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    when (healthLogsState) {
                        is UiState.Loading -> LoadingStateBox()
                        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(healthLogsState.message) }
                        is UiState.Success -> {
                            val logs = healthLogsState.data
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Catat Cepat Kesehatan & Rutinitas Alshamira",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            item {
                                                AssistChip(
                                                    onClick = {
                                                        presetHealthCategory = BabyHealthCategory.SUHU
                                                        presetHealthTitle = "Cek Suhu Tubuh"
                                                        presetHealthValue = "36.8 °C"
                                                        showAddHealthDialog = true
                                                    },
                                                    leadingIcon = { Icon(Icons.Filled.Thermostat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                    label = { Text("Suhu Tubuh") }
                                                )
                                            }
                                            item {
                                                AssistChip(
                                                    onClick = {
                                                        presetHealthCategory = BabyHealthCategory.OBAT
                                                        presetHealthTitle = "Minum Vitamin / Obat"
                                                        presetHealthValue = "Sudah diberikan"
                                                        showAddHealthDialog = true
                                                    },
                                                    leadingIcon = { Icon(Icons.Filled.Medication, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                    label = { Text("Obat/Vitamin") }
                                                )
                                            }
                                            item {
                                                AssistChip(
                                                    onClick = {
                                                        viewModel.addHealthLog(
                                                            familyId = family.id,
                                                            memberUids = family.memberUids,
                                                            babyId = babyId,
                                                            category = BabyHealthCategory.TIDUR,
                                                            title = "Tidur Nyenyak",
                                                            valueLabel = "Pulas",
                                                            notes = "Dicatat cepat oleh orang tua"
                                                        )
                                                    },
                                                    leadingIcon = { Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                    label = { Text("1-Klik Tidur") }
                                                )
                                            }
                                            item {
                                                AssistChip(
                                                    onClick = {
                                                        viewModel.addHealthLog(
                                                            familyId = family.id,
                                                            memberUids = family.memberUids,
                                                            babyId = babyId,
                                                            category = BabyHealthCategory.MAKAN,
                                                            title = "ASI / MPASI Lahap",
                                                            valueLabel = "Habis",
                                                            notes = "Dicatat cepat oleh orang tua"
                                                        )
                                                    },
                                                    leadingIcon = { Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                    label = { Text("1-Klik Makan/ASI") }
                                                )
                                            }
                                            item {
                                                AssistChip(
                                                    onClick = {
                                                        presetHealthCategory = BabyHealthCategory.KELUHAN
                                                        presetHealthTitle = "Keluhan / Demam"
                                                        presetHealthValue = "Perlu pantau"
                                                        showAddHealthDialog = true
                                                    },
                                                    leadingIcon = { Icon(Icons.Filled.Healing, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                    label = { Text("Keluhan") }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (logs.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            title = "Belum ada catatan kesehatan cepat",
                                            description = "Ketuk tombol cepat di atas untuk mencatat suhu badan, obat, tidur, makan, atau keluhan Alshamira."
                                        )
                                    }
                                } else {
                                    items(logs, key = { it.id }) { log ->
                                        val cat = safeEnumValue(log.category, BabyHealthCategory.SUHU)
                                        SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    StatusPill(
                                                        label = cat.labelId,
                                                        icon = healthIcon(cat)
                                                    )
                                                    if (!log.valueLabel.isNullOrBlank()) {
                                                        StatusPill(
                                                            label = log.valueLabel,
                                                            containerColor = SoftSageContainer,
                                                            contentColor = SageSuccess
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = { viewModel.deleteHealthLog(log.id) }) {
                                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus catatan")
                                                }
                                            }
                                            Text(log.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = formatDateTimeId(log.loggedAtMillis),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!log.notes.isNullOrBlank()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(log.notes, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    BabyVoiceMemoriesTabContent(
                        family = family,
                        member = member,
                        babyId = babyId,
                        voiceMemoriesState = voiceMemoriesState,
                        isBusy = isVoiceBusy,
                        onResolveVoiceFile = { voice -> capsuleVoiceVm.resolveVoiceMemoryFile(context, family.id, voice) },
                        onSaveVoiceMemory = { file, dur, title, cat, fav, onSaved ->
                            capsuleVoiceVm.saveBabyVoiceMemory(
                                family = family,
                                member = member,
                                babyId = babyId,
                                audioFile = file,
                                durationSec = dur,
                                title = title,
                                category = cat,
                                favorite = fav,
                                onSuccess = onSaved
                            )
                        },
                        onToggleFavorite = { voice -> capsuleVoiceVm.toggleVoiceFavorite(voice) },
                        onDeleteVoiceMemory = { voice -> capsuleVoiceVm.deleteVoiceMemory(voice) },
                        onCelebrationBurst = { confettiTrigger += 1 }
                    )
                }
            }
        }
        }
        ConfettiCelebrationOverlay(trigger = confettiTrigger)
    }

    if (showProfileDialog) {
        var fullName by remember { mutableStateOf(profile?.fullName ?: "Alshamira") }
        var nickname by remember { mutableStateOf(profile?.nickname ?: "Shamira") }
        var ageMonthsText by remember { mutableStateOf("6") }
        var bloodType by remember { mutableStateOf(profile?.bloodType ?: "O") }
        var notes by remember { mutableStateOf(profile?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Profil Anak") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nama Lengkap") }, singleLine = true)
                    OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Nama Panggilan") }, singleLine = true)
                    OutlinedTextField(
                        value = ageMonthsText,
                        onValueChange = { ageMonthsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Usia perkiraan saat ini (bulan)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = bloodType, onValueChange = { bloodType = it }, label = { Text("Golongan Darah") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val months = ageMonthsText.toLongOrNull() ?: 6L
                    val dobMillis = profile?.birthDateMillis?.takeIf { it > 0L }
                        ?: (System.currentTimeMillis() - months * 30L * 86_400_000L)
                    viewModel.saveAlshamiraProfile(
                        existingId = profile?.id.orEmpty(),
                        familyId = family.id,
                        memberUids = family.memberUids,
                        fullName = fullName,
                        nickname = nickname,
                        birthDateMillis = dobMillis,
                        bloodType = bloodType,
                        birthWeightKg = profile?.birthWeightKg,
                        birthHeightCm = profile?.birthHeightCm,
                        notes = notes
                    )
                    showProfileDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddGrowthDialog) {
        var weight by remember { mutableStateOf("") }
        var height by remember { mutableStateOf("") }
        var head by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddGrowthDialog = false },
            title = { Text("Catat Tumbuh Kembang") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight, onValueChange = { weight = it },
                        label = { Text("Berat Badan (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = height, onValueChange = { height = it },
                        label = { Text("Tinggi Badan (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = head, onValueChange = { head = it },
                        label = { Text("Lingkar Kepala (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan Dokter/Posyandu") })
                }
            },
            confirmButton = {
                val w = weight.toDoubleOrNull() ?: 0.0
                val h = height.toDoubleOrNull() ?: 0.0
                val hc = head.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        viewModel.addGrowth(family.id, family.memberUids, babyId, w, h, hc, notes)
                        showAddGrowthDialog = false
                    },
                    enabled = w > 0.0 && h > 0.0 && hc > 0.0
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddGrowthDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddVaccineDialog) {
        var name by remember { mutableStateOf("") }
        var dose by remember { mutableStateOf("Dosis 1") }
        var clinic by remember { mutableStateOf("Klinik Anak") }
        var daysAhead by remember { mutableStateOf("7") }

        AlertDialog(
            onDismissRequest = { showAddVaccineDialog = false },
            title = { Text("Tambah Jadwal Vaksin") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Vaksin") }, singleLine = true)
                    OutlinedTextField(value = dose, onValueChange = { dose = it }, label = { Text("Dosis") }, singleLine = true)
                    OutlinedTextField(
                        value = daysAhead, onValueChange = { daysAhead = it.filter { c -> c.isDigit() } },
                        label = { Text("Hari menuju jadwal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = clinic, onValueChange = { clinic = it }, label = { Text("Lokasi Klinik") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val days = daysAhead.toLongOrNull() ?: 7L
                        viewModel.addVaccination(
                            familyId = family.id,
                            memberUids = family.memberUids,
                            babyId = babyId,
                            vaccineName = name,
                            doseLabel = dose,
                            scheduledAtMillis = System.currentTimeMillis() + days * 86_400_000L,
                            clinicName = clinic,
                            context = context,
                            toneMode = alarmToneMode
                        )
                        showAddVaccineDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddVaccineDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddMilestoneDialog) {
        var title by remember { mutableStateOf("") }
        var story by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(MilestoneCategory.MOTORIK) }

        AlertDialog(
            onDismissRequest = { showAddMilestoneDialog = false },
            title = { Text("Catat Milestone Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Pencapaian") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MilestoneCategory.entries.take(2).forEach { m ->
                            FilterChip(selected = cat == m, onClick = { cat = m }, label = { Text(m.labelId) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MilestoneCategory.entries.drop(2).forEach { m ->
                            FilterChip(selected = cat == m, onClick = { cat = m }, label = { Text(m.labelId) })
                        }
                    }
                    OutlinedTextField(value = story, onValueChange = { story = it }, label = { Text("Cerita Momen") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addMilestone(family.id, family.memberUids, babyId, title, cat, story)
                        CelebrationHaptics.triggerCelebration(context)
                        confettiTrigger += 1
                        showAddMilestoneDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddMilestoneDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddHealthDialog) {
        var category by remember(presetHealthCategory) { mutableStateOf(presetHealthCategory) }
        var title by remember(presetHealthTitle) { mutableStateOf(presetHealthTitle) }
        var valueLabel by remember(presetHealthValue) { mutableStateOf(presetHealthValue) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddHealthDialog = false },
            title = { Text("Catatan Kesehatan Alshamira") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BabyHealthCategory.entries) { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c.labelId) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul (mis. Cek Suhu / Paracetamol)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = valueLabel,
                        onValueChange = { valueLabel = it },
                        label = { Text("Nilai / Dosis (mis. 37.9 °C atau 2.5 ml)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan tambahan untuk dokter/suami") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addHealthLog(
                            familyId = family.id,
                            memberUids = family.memberUids,
                            babyId = babyId,
                            category = category,
                            title = title,
                            valueLabel = valueLabel,
                            notes = notes
                        )
                        showAddHealthDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddHealthDialog = false }) { Text("Batal") } }
        )
    }
}

private fun healthIcon(cat: BabyHealthCategory): ImageVector = when (cat) {
    BabyHealthCategory.SUHU -> Icons.Filled.Thermostat
    BabyHealthCategory.OBAT -> Icons.Filled.Medication
    BabyHealthCategory.TIDUR -> Icons.Filled.Bedtime
    BabyHealthCategory.MAKAN -> Icons.Filled.Restaurant
    BabyHealthCategory.KELUHAN -> Icons.Filled.Healing
}

@Composable
private fun GrowthWeightChartCard(records: List<BabyGrowth>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.secondary
    SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
        Text("Kurva Berat Badan (kg)", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val minW = (records.minOf { it.weightKg } - 0.5).coerceAtLeast(0.0)
            val maxW = (records.maxOf { it.weightKg } + 0.5).coerceAtLeast(minW + 1.0)
            val stepX = if (records.size > 1) size.width / (records.size - 1) else size.width
            val path = Path()
            records.forEachIndexed { idx, rec ->
                val x = idx * stepX
                val ratio = ((rec.weightKg - minW) / (maxW - minW)).toFloat()
                val y = size.height - (ratio * (size.height - 24f) + 12f)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path = path, color = lineColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
            records.forEachIndexed { idx, rec ->
                val x = idx * stepX
                val ratio = ((rec.weightKg - minW) / (maxW - minW)).toFloat()
                val y = size.height - (ratio * (size.height - 24f) + 12f)
                drawCircle(color = dotColor, radius = 9f, center = Offset(x, y))
            }
        }
    }
}
