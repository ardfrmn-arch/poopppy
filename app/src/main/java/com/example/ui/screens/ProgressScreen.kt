package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.EducationData
import com.example.ui.components.NutriBadge
import com.example.ui.components.NutriCard
import com.example.ui.components.WeightTrendChart
import com.example.ui.theme.NutriHydration
import com.example.ui.theme.NutriHydrationContainer
import com.example.ui.theme.NutriProtein
import com.example.ui.theme.NutriProteinContainer
import com.example.ui.theme.tabular
import com.example.utils.NutritionEngine
import com.example.viewmodel.NutriPopUiState

@Composable
fun ProgressScreen(
    uiState: NutriPopUiState,
    onAddWeightEntry: (dateIso: String, weightKg: Double, waistCm: Double?) -> Unit,
    onDeleteWeightEntry: (String) -> Unit,
    onToggleWorkout: (Int) -> Unit,
    onEditProfile: () -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean,
    onResetDefault: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val profile = uiState.appState.profile
    val entries = uiState.appState.weightEntries.sortedBy { it.dateIso }
    val latestWeight = entries.lastOrNull()?.weightKg ?: profile.currentWeightKg
    val diffFromStart = latestWeight - profile.startWeightKg
    val remainingToTarget = (latestWeight - profile.targetWeightKg).coerceAtLeast(0.0)

    var weightInput by remember { mutableStateOf(NutritionEngine.formatDecimal(latestWeight).replace(',', '.')) }
    var waistInput by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf(uiState.todayIso) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val completedWorkouts = uiState.todayCompletedWorkouts
    val activeWorkoutDaysCount = EducationData.defaultWorkoutSchedule.count { !it.isRest }
    val completedActiveCount = EducationData.defaultWorkoutSchedule.count { !it.isRest && it.dayIndex in completedWorkouts }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onNotify("Backup JSON NutriPop berhasil disimpan!")
            }.onFailure {
                onNotify("Gagal menyimpan file ekspor. Coba pilih lokasi lain ya.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }
            }.onSuccess { raw ->
                if (!raw.isNullOrBlank()) {
                    onImportJson(raw)
                } else {
                    onNotify("File kosong atau tidak bisa dibaca.")
                }
            }.onFailure {
                onNotify("Gagal membaca file JSON yang dipilih.")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Progres & Pengaturan",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pantau tren mingguan dengan tenang—fokus pada konsistensi jangka panjang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Weight Summary Strip + Trend Chart
        item {
            NutriCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProgressMetricTile(
                        label = "BB Sekarang",
                        value = "${NutritionEngine.formatDecimal(latestWeight)} kg",
                        sub = "Awal ${NutritionEngine.formatDecimal(profile.startWeightKg)} kg",
                        modifier = Modifier.weight(1f)
                    )
                    val diffPrefix = if (diffFromStart > 0.05) "+" else ""
                    ProgressMetricTile(
                        label = "Perubahan",
                        value = "$diffPrefix${NutritionEngine.formatDecimal(diffFromStart)} kg",
                        sub = "Dari BB awal",
                        accentColor = if (diffFromStart <= 0.0) MaterialTheme.colorScheme.primary else NutriProtein,
                        modifier = Modifier.weight(1f)
                    )
                    ProgressMetricTile(
                        label = "Menuju Target",
                        value = if (remainingToTarget <= 0.05) "Tercapai!" else "${NutritionEngine.formatDecimal(remainingToTarget)} kg",
                        sub = "Target ${NutritionEngine.formatDecimal(profile.targetWeightKg)} kg",
                        accentColor = NutriHydration,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Grafik Tren Berat Badan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                WeightTrendChart(
                    entries = entries,
                    targetWeightKg = profile.targetWeightKg
                )
            }
        }

        // 2. Weight & Waist Input Form
        item {
            NutriCard {
                Text(
                    text = "Catat Timbangan Mingguan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Saran: timbang pagi hari setelah bangun tidur untuk perbandingan paling konsisten.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = {
                            weightInput = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5)
                            inputError = null
                        },
                        label = { Text("Berat (kg) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("progress_weight_input")
                    )
                    OutlinedTextField(
                        value = waistInput,
                        onValueChange = {
                            waistInput = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5)
                        },
                        label = { Text("Pinggang (cm)") },
                        placeholder = { Text("Opsional") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it.take(10) },
                    label = { Text("Tanggal (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (inputError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = inputError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val w = weightInput.replace(',', '.').toDoubleOrNull()
                        val waist = waistInput.replace(',', '.').toDoubleOrNull()
                        val cleanDate = dateInput.trim().ifBlank { uiState.todayIso }
                        if (w == null || w < 30.0 || w > 200.0) {
                            inputError = "Masukkan berat badan yang valid (30–200 kg)."
                        } else if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDate)) {
                            inputError = "Format tanggal gunakan YYYY-MM-DD (mis. ${uiState.todayIso})."
                        } else {
                            onAddWeightEntry(cleanDate, w, waist)
                            waistInput = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("progress_save_weight_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Catatan Berat Badan")
                }

                if (entries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Riwayat Terbaru",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    entries.reversed().take(5).forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${NutritionEngine.formatDecimal(item.weightKg)} kg" +
                                        (item.waistCm?.let { " · Pinggang ${NutritionEngine.formatDecimal(it)} cm" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${NutritionEngine.formatShortDate(item.dateIso)} (${item.dateIso})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (entries.size > 1) {
                                IconButton(
                                    onClick = { onDeleteWeightEntry(item.id) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus catatan",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Weekly Workout Checklist
        item {
            NutriCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Checklist Olahraga Minggu Ini",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$completedActiveCount/$activeWorkoutDaysCount sesi aktif selesai (${uiState.currentWeekKey})",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EducationData.defaultWorkoutSchedule.forEach { workout ->
                        val checked = workout.dayIndex in completedWorkouts
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("workout_day_${workout.dayIndex}")
                                .clickable { onToggleWorkout(workout.dayIndex) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onToggleWorkout(workout.dayIndex) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = workout.dayShort,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        NutriBadge(
                                            text = "${workout.category} · ${workout.duration}",
                                            containerColor = if (workout.isRest) NutriHydrationContainer else NutriProteinContainer,
                                            contentColor = if (workout.isRest) NutriHydration else NutriProtein
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = workout.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = workout.detail,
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

        // 4. Profile Settings & Backup Data
        item {
            NutriCard {
                Text(
                    text = "Profil & Backup Data Lokal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Semua data tersimpan aman di perangkatmu. Kamu bisa ekspor atau impor kapan saja dalam format JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                FilledTonalButton(
                    onClick = onEditProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("progress_edit_profile_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Profil Lengkap (${profile.name})")
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("nutripop_backup_${uiState.todayIso}.json") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("progress_export_json_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ekspor JSON")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("progress_import_json_button")
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Impor JSON")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("progress_reset_default_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Data Default")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Data Default?") },
            text = {
                Text("Semua catatan makanan, hidrasi, belanja, dan riwayat berat badan akan dikembalikan ke profil awal Poppy. Lanjutkan?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetDefault()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Ya, Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ProgressMetricTile(
    label: String,
    value: String,
    sub: String,
    accentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
