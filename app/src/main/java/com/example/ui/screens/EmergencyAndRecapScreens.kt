package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.core.currentMonthKey
import com.example.core.formatDateId
import com.example.core.monthLabelId
import com.example.core.safeEnumValue
import com.example.data.model.BabyGrowth
import com.example.data.model.BabyHealthCategory
import com.example.data.model.BabyHealthLog
import com.example.data.model.BabyMilestone
import com.example.data.model.BabyProfile
import com.example.data.model.BabyVaccination
import com.example.data.model.EmergencyContact
import com.example.data.model.EmergencyContactCategory
import com.example.data.model.Family
import com.example.data.model.LoveMessage
import com.example.export.AlshamiraRecapExporter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftBlushCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SoftSageContainer
import com.example.ui.viewmodel.BabyJournalViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun normalizeWhatsappNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("0") -> "62" + digits.drop(1)
        digits.startsWith("62") -> digits
        else -> digits
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmergencyContactsScreen(
    family: Family,
    profilesState: UiState<List<BabyProfile>>,
    contactsState: UiState<List<EmergencyContact>>,
    viewModel: BabyJournalViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    val profile = (profilesState as? UiState.Success)?.data?.firstOrNull()
    val contacts = (contactsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "Darurat & Medis",
                subtitle = "Kontak cepat dokter anak, IGD & info medis keluarga",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("emergency_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Kontak Darurat")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Medical ID Summary Card
            item {
                SoftBlushCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocalHospital,
                            contentDescription = "Info Medis",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Kartu Medis ${profile?.fullName?.ifBlank { "Alshamira" } ?: "Alshamira"}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Gol. Darah: ${profile?.bloodType?.ifBlank { "Belum diisi" } ?: "Belum diisi"} • " +
                                    "Berat Lahir: ${profile?.birthWeightKg?.let { "$it kg" } ?: "-"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!profile?.notes.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Catatan/Alergi: ${profile?.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // One-tap Template Button
            item {
                OutlinedButton(
                    onClick = {
                        viewModel.applyEmergencyContactTemplates(
                            familyId = family.id,
                            memberUids = family.memberUids,
                            existingContacts = contacts
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("emergency_template_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Isi Template Kontak Darurat Siap Pakai")
                }
            }

            when (contactsState) {
                is UiState.Loading -> item { LoadingStateBox("Memuat kontak darurat...") }
                is UiState.Error -> item { ErrorStateCard(contactsState.message) }
                is UiState.Success -> {
                    if (contacts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Belum ada kontak darurat",
                                description = "Tekan tombol template di atas atau + untuk menambahkan nomor Dokter Anak, Bidan, dan IGD terdekat."
                            )
                        }
                    } else {
                        items(contacts, key = { it.id }) { contact ->
                            val category = safeEnumValue(contact.roleCategory, EmergencyContactCategory.DOKTER_ANAK)
                            val waTarget = contact.whatsappNumber?.takeIf { it.isNotBlank() }
                                ?: if (contact.phoneNumber.length >= 8) contact.phoneNumber else null

                            SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(label = category.labelId)
                                        if (contact.primaryContact) {
                                            StatusPill(label = "Prioritas")
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteEmergencyContact(contact.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus kontak")
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = contact.phoneNumber,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (!contact.addressOrNote.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = contact.addressOrNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val clean = contact.phoneNumber.filter { it.isDigit() || it == '+' }
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
                                                )
                                            }.onFailure {
                                                Toast.makeText(context, "Aplikasi telepon tidak tersedia", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dial_contact_${contact.id}")
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Telepon")
                                    }
                                    if (waTarget != null) {
                                        OutlinedButton(
                                            onClick = {
                                                val normalizedWa = normalizeWhatsappNumber(waTarget)
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalizedWa"))
                                                    )
                                                }.onFailure {
                                                    Toast.makeText(context, "Tidak dapat membuka WhatsApp", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("WhatsApp")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(EmergencyContactCategory.DOKTER_ANAK) }
        var phone by remember { mutableStateOf("") }
        var whatsapp by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var isPrimary by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Kontak Darurat") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nama Dokter / RS / Keluarga") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Kategori", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EmergencyContactCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = role == cat,
                                    onClick = { role = cat },
                                    label = { Text(cat.labelId) }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Nomor Telepon") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = { Text("Nomor WhatsApp (opsional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Alamat Klinik / Catatan Jam Praktik") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tandai sebagai Kontak Prioritas")
                            Switch(checked = isPrimary, onCheckedChange = { isPrimary = it })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addEmergencyContact(
                            familyId = family.id,
                            memberUids = family.memberUids,
                            name = name,
                            roleCategory = role,
                            phoneNumber = phone,
                            whatsappNumber = whatsapp,
                            addressOrNote = note,
                            primaryContact = isPrimary
                        )
                        showAddDialog = false
                    },
                    enabled = name.isNotBlank() && phone.trim().length >= 3
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun AlshamiraRecapScreen(
    profilesState: UiState<List<BabyProfile>>,
    growthState: UiState<List<BabyGrowth>>,
    vaccinationsState: UiState<List<BabyVaccination>>,
    milestonesState: UiState<List<BabyMilestone>>,
    healthLogsState: UiState<List<BabyHealthLog>>,
    loveMessagesState: UiState<List<LoveMessage>>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val recentMonths = remember {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        (0..5).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
            sdf.format(cal.time)
        }
    }
    var selectedMonthKey by remember { mutableStateOf(recentMonths.firstOrNull() ?: currentMonthKey()) }
    var isExporting by remember { mutableStateOf(false) }

    val profile = (profilesState as? UiState.Success)?.data?.firstOrNull()
    val growthList = (growthState as? UiState.Success)?.data.orEmpty()
    val vaccinations = (vaccinationsState as? UiState.Success)?.data.orEmpty()
    val milestones = (milestonesState as? UiState.Success)?.data.orEmpty()
    val healthLogs = (healthLogsState as? UiState.Success)?.data.orEmpty()
    val latestQuote = (loveMessagesState as? UiState.Success)?.data
        ?.firstOrNull { it.pinned }?.message
        ?: (loveMessagesState as? UiState.Success)?.data?.firstOrNull()?.message

    val summary = remember(selectedMonthKey, profile, growthList, vaccinations, milestones, healthLogs, latestQuote) {
        AlshamiraRecapExporter.buildSummary(
            monthKey = selectedMonthKey,
            profile = profile,
            growthList = growthList,
            vaccinations = vaccinations,
            milestones = milestones,
            healthLogs = healthLogs,
            familyQuote = latestQuote
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ModuleTopBar(
                title = "Rekap Bulanan & PDF",
                subtitle = "Poster kenangan tumbuh kembang Alshamira",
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
                Text("Pilih Bulan Rekap", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentMonths) { key ->
                        FilterChip(
                            selected = selectedMonthKey == key,
                            onClick = { selectedMonthKey = key },
                            label = { Text(monthLabelId(key)) },
                            modifier = Modifier.testTag("recap_month_$key")
                        )
                    }
                }
            }

            // Live Compose Poster Preview Card
            item {
                SoftBlushCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.img_baby_alshamira),
                            contentDescription = "Foto Alshamira",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(label = "Edisi ${summary.monthLabel}")
                            Spacer(Modifier.height(4.dp))
                            Text(summary.babyName, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Usia: ${summary.ageLabel} • Gol. Darah: ${summary.bloodType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecapStatChip(
                            label = "Berat",
                            value = summary.latestWeightKg?.let { String.format(Locale.US, "%.1f kg", it) } ?: "-",
                            modifier = Modifier.weight(1f)
                        )
                        RecapStatChip(
                            label = "Tinggi",
                            value = summary.latestHeightCm?.let { String.format(Locale.US, "%.1f cm", it) } ?: "-",
                            modifier = Modifier.weight(1f)
                        )
                        RecapStatChip(
                            label = "Vaksin",
                            value = "${summary.completedVaccinesTotal} Selesai",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Milestone Bulan ${summary.monthLabel} (${summary.milestonesThisMonth.size})")
                    if (summary.milestonesThisMonth.isEmpty()) {
                        Text(
                            text = "Belum ada milestone baru tercatat di bulan ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        summary.milestonesThisMonth.forEach { ms ->
                            Text("• ${ms.title}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${formatDateId(ms.achievedAtMillis)} — ${ms.story ?: ms.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }

            item {
                SoftBlushCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(title = "Catatan Kesehatan Bulan Ini (${summary.healthLogsThisMonth.size})")
                    if (summary.healthLogsThisMonth.isEmpty()) {
                        Text(
                            text = "Alhamdulillah Alshamira sehat dan tidak ada keluhan tercatat bulan ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        summary.healthLogsThisMonth.take(5).forEach { log ->
                            val cat = safeEnumValue(log.category, BabyHealthCategory.SUHU)
                            val valText = log.valueLabel?.let { " • $it" } ?: ""
                            Text("• [${cat.labelId}] ${log.title}$valText", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                SoftBlushCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = SoftSageContainer.copy(alpha = 0.65f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Pesan Cinta di Poster", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "\"${summary.familyQuote}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic
                    )
                }
            }

            // Export Actions: PDF & PNG Poster
            item {
                if (isExporting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Menyiapkan berkas kenangan Alshamira...")
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Button(
                    onClick = {
                        scope.launch {
                            isExporting = true
                            runCatching {
                                val pdf = AlshamiraRecapExporter.generatePdfFile(context, summary)
                                AlshamiraRecapExporter.shareFile(
                                    context = context,
                                    file = pdf,
                                    mimeType = "application/pdf",
                                    chooserTitle = "Simpan atau Bagikan Rekap PDF Alshamira"
                                )
                            }.onFailure {
                                Toast.makeText(context, "Gagal membuat PDF: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                            isExporting = false
                        }
                    },
                    enabled = !isExporting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_recap_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Buat & Bagikan PDF Rekap Bulanan")
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isExporting = true
                            runCatching {
                                val png = AlshamiraRecapExporter.generatePosterPngFile(context, summary)
                                AlshamiraRecapExporter.shareFile(
                                    context = context,
                                    file = png,
                                    mimeType = "image/png",
                                    chooserTitle = "Bagikan Poster Kenangan Alshamira"
                                )
                            }.onFailure {
                                Toast.makeText(context, "Gagal membuat poster: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                            isExporting = false
                        }
                    },
                    enabled = !isExporting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_recap_png_button"),
                    colors = ButtonDefaults.outlinedButtonColors()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Bagikan Poster Gambar ke WhatsApp")
                }
            }
        }
    }
}

@Composable
private fun RecapStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    SoftBlushCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
