package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RiceBowl
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.EducationData
import com.example.model.ActivityLevel
import com.example.ui.components.NutriCard
import com.example.ui.components.WeightProjectionChart
import com.example.ui.theme.NutriHydration
import com.example.ui.theme.NutriHydrationContainer
import com.example.ui.theme.NutriProtein
import com.example.ui.theme.NutriProteinContainer
import com.example.ui.theme.tabular
import com.example.utils.NutritionEngine
import com.example.viewmodel.NutriPopUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimulationScreen(
    uiState: NutriPopUiState,
    onApplyToProfile: (
        currentWeightKg: Double,
        targetWeightKg: Double,
        heightCm: Int,
        age: Int,
        activityLevel: ActivityLevel,
        dailyDeficitKcal: Int,
        extraWorkoutsPerWeek: Int
    ) -> Unit
) {
    val initialProfile = uiState.appState.profile

    var currentWeight by remember(initialProfile.currentWeightKg) {
        mutableFloatStateOf(initialProfile.currentWeightKg.toFloat().coerceIn(40f, 100f))
    }
    var targetWeight by remember(initialProfile.targetWeightKg) {
        mutableFloatStateOf(initialProfile.targetWeightKg.toFloat().coerceIn(38f, 95f))
    }
    var heightCm by remember(initialProfile.heightCm) {
        mutableFloatStateOf(initialProfile.heightCm.toFloat().coerceIn(140f, 185f))
    }
    var age by remember(initialProfile.age) {
        mutableFloatStateOf(initialProfile.age.toFloat().coerceIn(16f, 45f))
    }
    var dailyDeficit by remember(initialProfile.dailyDeficitKcal) {
        mutableFloatStateOf(initialProfile.dailyDeficitKcal.toFloat().coerceIn(200f, 600f))
    }
    var activityLevel by remember(initialProfile.activityLevel) {
        mutableStateOf(initialProfile.activityLevel)
    }
    var extraWorkouts by remember(uiState.appState.extraWorkoutSessionsPerWeek) {
        mutableIntStateOf(uiState.appState.extraWorkoutSessionsPerWeek.coerceIn(0, 6))
    }

    // Cheat meal simulator state
    var selectedCheatId by remember { mutableStateOf(EducationData.cheatMealPresets.first().id) }
    var customCheatCaloriesText by remember { mutableStateOf(EducationData.cheatMealPresets.first().calories.toString()) }

    val roundedCurrW = (currentWeight * 2f).roundToInt() / 2.0
    val roundedTargetW = (targetWeight * 2f).roundToInt() / 2.0
    val roundedHeight = heightCm.roundToInt()
    val roundedAge = age.roundToInt()
    val roundedDeficit = ((dailyDeficit / 50f).roundToInt() * 50).coerceIn(200, 600)

    val targets = remember(roundedCurrW, roundedTargetW, roundedHeight, roundedAge, activityLevel, roundedDeficit) {
        NutritionEngine.calculateTargets(
            currentWeightKg = roundedCurrW,
            targetWeightKg = roundedTargetW,
            heightCm = roundedHeight,
            age = roundedAge,
            activityLevel = activityLevel,
            dailyDeficitKcal = roundedDeficit
        )
    }

    val comboWeeks = remember(roundedCurrW, roundedTargetW, targets, extraWorkouts) {
        NutritionEngine.estimatedWeeksWithWorkout(roundedCurrW, roundedTargetW, targets, extraWorkouts)
    }
    val projectionPoints = remember(roundedCurrW, roundedTargetW, targets, extraWorkouts) {
        NutritionEngine.generateWeightProjection(roundedCurrW, roundedTargetW, targets, extraWorkouts)
    }

    val cheatCalories = customCheatCaloriesText.toIntOrNull()?.coerceIn(0, 2500) ?: 0
    val cheatAdjustment = remember(cheatCalories) {
        NutritionEngine.calculateCheatMealAdjustment(cheatCalories)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Simulasi What-If",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Geser slider untuk melihat dampak defisit & olahraga secara real-time",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // KPI Strip + Apply button
        item {
            NutriCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiPill(
                        label = "Target/Hari",
                        value = "${NutritionEngine.formatNumber(targets.targetCalories)}",
                        sub = "kkal aman",
                        modifier = Modifier.weight(1f)
                    )
                    KpiPill(
                        label = "Estimasi",
                        value = if (comboWeeks > 0) "$comboWeeks mgg" else "0 mgg",
                        sub = NutritionEngine.estimatedTargetDateText(comboWeeks),
                        modifier = Modifier.weight(1.1f)
                    )
                    val combinedLoss = targets.weeklyLossKg +
                        (extraWorkouts * NutritionEngine.KCAL_PER_EXTRA_WORKOUT) / 7700.0
                    KpiPill(
                        label = "Laju Turun",
                        value = "${NutritionEngine.formatDecimal(combinedLoss, 2)}",
                        sub = "kg / minggu",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (targets.clampedToMinimum) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NutriProteinContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = NutriProtein,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Target otomatis dijaga minimal 1.200 kkal/hari agar metabolisme tetap sehat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NutriProtein
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onApplyToProfile(
                            roundedCurrW,
                            roundedTargetW,
                            roundedHeight,
                            roundedAge,
                            activityLevel,
                            roundedDeficit,
                            extraWorkouts
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sim_apply_profile_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Terapkan ke Profil Saya")
                }
            }
        }

        // Dual-line Projection Chart Card
        item {
            NutriCard {
                Text(
                    text = "Proyeksi Penurunan Berat Badan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Perbandingan defisit makan saja vs. tambah $extraWorkouts sesi olahraga/minggu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                WeightProjectionChart(
                    points = projectionPoints,
                    targetWeightKg = roundedTargetW
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Defisit saja: ${targets.estimatedWeeks} minggu",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = NutriHydration
                    )
                    Text(
                        text = "Dengan olahraga: $comboWeeks minggu",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Interactive Sliders Card
        item {
            NutriCard {
                Text(
                    text = "Atur Parameter Simulasi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                SimSliderRow(
                    label = "BB Sekarang",
                    valueText = "${NutritionEngine.formatDecimal(roundedCurrW)} kg",
                    value = currentWeight,
                    range = 40f..100f,
                    onValueChange = { currentWeight = it }
                )
                SimSliderRow(
                    label = "Target BB",
                    valueText = "${NutritionEngine.formatDecimal(roundedTargetW)} kg",
                    value = targetWeight,
                    range = 38f..95f,
                    onValueChange = { targetWeight = it }
                )
                SimSliderRow(
                    label = "Tinggi Badan",
                    valueText = "$roundedHeight cm",
                    value = heightCm,
                    range = 140f..185f,
                    onValueChange = { heightCm = it }
                )
                SimSliderRow(
                    label = "Usia",
                    valueText = "$roundedAge th",
                    value = age,
                    range = 16f..45f,
                    onValueChange = { age = it }
                )
                SimSliderRow(
                    label = "Defisit Harian",
                    valueText = "$roundedDeficit kkal",
                    value = dailyDeficit,
                    range = 200f..600f,
                    steps = 7,
                    onValueChange = { dailyDeficit = it }
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tingkat Aktivitas (BMR ${targets.bmr} · TDEE ${targets.tdee} kkal)",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActivityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = activityLevel == level,
                            onClick = { activityLevel = level },
                            label = { Text(level.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SimSliderRow(
                    label = "Olahraga Tambahan (~200 kkal/sesi)",
                    valueText = "$extraWorkouts sesi/mgg",
                    value = extraWorkouts.toFloat(),
                    range = 0f..6f,
                    steps = 5,
                    onValueChange = { extraWorkouts = it.roundToInt() }
                )
            }
        }

        // Cheat Meal / Tukar Kalori Simulator
        item {
            NutriCard {
                Text(
                    text = "Simulator Tukar Kalori / Cheat Meal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ingin jajan favorit? Lihat penyesuaian santainya—tanpa rasa bersalah!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EducationData.cheatMealPresets.forEach { preset ->
                        FilterChip(
                            selected = selectedCheatId == preset.id,
                            onClick = {
                                selectedCheatId = preset.id
                                customCheatCaloriesText = preset.calories.toString()
                            },
                            label = {
                                Text("${preset.name} (${preset.calories})")
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = customCheatCaloriesText,
                    onValueChange = {
                        selectedCheatId = "custom"
                        customCheatCaloriesText = it.filter(Char::isDigit).take(4)
                    },
                    label = { Text("Atau masukkan kalori custom (kkal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cheat_meal_custom_input")
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Penyesuaian praktis untuk $cheatCalories kkal (pilih salah satu):",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CheatOptionTile(
                        icon = Icons.Rounded.DirectionsWalk,
                        title = "${cheatAdjustment.briskWalkMinutes} mnt",
                        subtitle = "Jalan Cepat",
                        bgColor = MaterialTheme.colorScheme.primaryContainer,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    CheatOptionTile(
                        icon = Icons.Rounded.DirectionsRun,
                        title = "${cheatAdjustment.lightJogMinutes} mnt",
                        subtitle = "Jogging",
                        bgColor = NutriHydrationContainer,
                        accentColor = NutriHydration,
                        modifier = Modifier.weight(1f)
                    )
                    CheatOptionTile(
                        icon = Icons.Rounded.RiceBowl,
                        title = "${NutritionEngine.formatDecimal(cheatAdjustment.riceScoopsReduced)} ctg",
                        subtitle = "Kurangi Nasi",
                        bgColor = NutriProteinContainer,
                        accentColor = NutriProtein,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun KpiPill(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SimSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.tabular(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps
        )
    }
}

@Composable
private fun CheatOptionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    bgColor: androidx.compose.ui.graphics.Color,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor.copy(alpha = 0.85f)
            )
        }
    }
}
