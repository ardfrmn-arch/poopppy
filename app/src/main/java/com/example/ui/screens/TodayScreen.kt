package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MenuCatalog
import com.example.model.LoggedMeal
import com.example.model.MealSlot
import com.example.model.MenuItem
import com.example.ui.components.CalorieProgressRing
import com.example.ui.components.MacroProgressBar
import com.example.ui.components.NutriBadge
import com.example.ui.components.NutriCard
import com.example.ui.theme.NutriCarbs
import com.example.ui.theme.NutriCarbsContainer
import com.example.ui.theme.NutriFat
import com.example.ui.theme.NutriFatContainer
import com.example.ui.theme.NutriHydration
import com.example.ui.theme.NutriHydrationContainer
import com.example.ui.theme.NutriProtein
import com.example.ui.theme.NutriProteinContainer
import com.example.ui.theme.tabular
import com.example.utils.NutritionEngine
import com.example.viewmodel.NutriPopUiState

@Composable
fun TodayScreen(
    uiState: NutriPopUiState,
    onEditProfile: () -> Unit,
    onAdjustWater: (Int) -> Unit,
    onTogglePlannedMeal: (MealSlot, MenuItem) -> Unit,
    onSwapPlannedMeal: (Int, MealSlot) -> Unit,
    onOpenMenuDetail: (MenuItem) -> Unit,
    onOpenManualLog: () -> Unit,
    onRemoveLoggedMeal: (String) -> Unit
) {
    val profile = uiState.appState.profile
    val targets = uiState.targets
    val todayLog = uiState.todayLog
    val todayPlan = uiState.appState.weeklyPlan.days.firstOrNull { it.dayIndex == uiState.todayDayIndex }
        ?: uiState.appState.weeklyPlan.days.firstOrNull()

    val dayName = NutritionEngine.dayFullNames.getOrElse(uiState.todayDayIndex) { "Hari Ini" }
    val dateShort = NutritionEngine.formatShortDate(uiState.todayIso)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$dayName, $dateShort",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Halo, ${profile.name}!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pelan tapi konsisten—kamu sudah di jalur yang baik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = onEditProfile,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("today_edit_profile_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Profil")
                }
            }
        }

        // 2. Calorie & Macro Summary Card
        item {
            NutriCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ringkasan Hari Ini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    NutriBadge(
                        text = "Target ${NutritionEngine.formatNumber(targets.targetCalories)} kkal"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CalorieProgressRing(
                        consumed = todayLog.totalCalories,
                        target = targets.targetCalories,
                        size = 122.dp
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Terpakai",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${NutritionEngine.formatNumber(todayLog.totalCalories)} kkal",
                                    style = MaterialTheme.typography.titleMedium.tabular(),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Defisit Aman",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "-${targets.actualDeficit} kkal",
                                    style = MaterialTheme.typography.titleSmall.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        MacroProgressBar(
                            label = "Protein",
                            currentG = todayLog.totalProteinG,
                            targetG = targets.proteinTargetG,
                            accentColor = NutriProtein,
                            trackColor = NutriProteinContainer
                        )
                        MacroProgressBar(
                            label = "Karbo",
                            currentG = todayLog.totalCarbsG,
                            targetG = targets.carbsTargetG,
                            accentColor = NutriCarbs,
                            trackColor = NutriCarbsContainer
                        )
                        MacroProgressBar(
                            label = "Lemak",
                            currentG = todayLog.totalFatG,
                            targetG = targets.fatTargetG,
                            accentColor = NutriFat,
                            trackColor = NutriFatContainer
                        )
                    }
                }
            }
        }

        // 3. Hydration Tracker Card
        item {
            HydrationCard(
                currentMl = todayLog.waterMl,
                targetMl = profile.waterTargetMl,
                onAdjustWater = onAdjustWater
            )
        }

        // 4. Today's Meal Plan Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Rencana Makan Hari Ini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ketuk menu untuk detail, atau tukar kalau lagi ingin opsi lain",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4 Planned Meal Slots
        if (todayPlan != null) {
            items(MealSlot.entries, key = { "plan_${it.name}" }) { slot ->
                val menu = MenuCatalog.findById(todayPlan.menuIdFor(slot))
                if (menu != null) {
                    val isEaten = todayLog.meals.any { it.sourceMenuId == menu.id && it.slot == slot }
                    PlannedMealSlotCard(
                        slot = slot,
                        menu = menu,
                        isEaten = isEaten,
                        onOpenDetail = { onOpenMenuDetail(menu) },
                        onToggleEaten = { onTogglePlannedMeal(slot, menu) },
                        onSwap = { onSwapPlannedMeal(todayPlan.dayIndex, slot) }
                    )
                }
            }
        }

        // 5. Quick Manual Log & Today's Logged Entries
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Catatan Masuk Hari Ini (${todayLog.meals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalButton(
                    onClick = onOpenManualLog,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("today_add_manual_log_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log Manual")
                }
            }
        }

        if (todayLog.meals.isEmpty()) {
            item {
                NutriCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                    Text(
                        text = "Belum ada makanan yang dicatat hari ini. Tekan \"Sudah Dimakan\" di rencana makan atau tambah manual kapan saja kamu siap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(todayLog.meals.reversed(), key = { it.id }) { meal ->
                LoggedMealRowCard(
                    meal = meal,
                    onDelete = { onRemoveLoggedMeal(meal.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HydrationCard(
    currentMl: Int,
    targetMl: Int,
    onAdjustWater: (Int) -> Unit
) {
    val safeTarget = targetMl.coerceAtLeast(250)
    val ratio = (currentMl.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(400),
        label = "hydration_bar"
    )
    val totalCups = (safeTarget / 250).coerceIn(4, 12)
    val filledCups = (currentMl / 250).coerceIn(0, totalCups)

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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NutriHydrationContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = "Hidrasi",
                        tint = NutriHydration,
                        modifier = Modifier.padding(7.dp).size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Hidrasi Harian",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${NutritionEngine.formatNumber(currentMl)} / ${NutritionEngine.formatNumber(targetMl)} ml ($filledCups/$totalCups gelas)",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = NutriHydration
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = { onAdjustWater(-250) },
                    enabled = currentMl > 0,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("water_minus_250"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = NutriHydrationContainer,
                        contentColor = NutriHydration
                    )
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Kurangi 250 ml")
                }
                Button(
                    onClick = { onAdjustWater(250) },
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("water_plus_250"),
                    colors = ButtonDefaults.buttonColors(containerColor = NutriHydration),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("250 ml", style = MaterialTheme.typography.labelLarge.tabular())
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(CircleShape)
                .background(NutriHydrationContainer)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animRatio)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(NutriHydration)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(totalCups) { idx ->
                    Icon(
                        imageVector = Icons.Rounded.LocalDrink,
                        contentDescription = null,
                        tint = if (idx < filledCups) NutriHydration else NutriHydrationContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = if (currentMl >= targetMl) "Target tercapai!" else "Sisa ${NutritionEngine.formatNumber((targetMl - currentMl).coerceAtLeast(0))} ml",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlannedMealSlotCard(
    slot: MealSlot,
    menu: MenuItem,
    isEaten: Boolean,
    onOpenDetail: () -> Unit,
    onToggleEaten: () -> Unit,
    onSwap: () -> Unit
) {
    NutriCard(
        onClick = onOpenDetail,
        containerColor = if (isEaten) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        borderColor = if (isEaten) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.outlineVariant
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                NutriBadge(text = slot.label)
                NutriBadge(
                    text = menu.mode.shortLabel,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${menu.calories} kkal",
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = menu.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "P ${menu.proteinG}g · K ${menu.carbsG}g · L ${menu.fatG}g · Est. ${NutritionEngine.formatIdr(menu.estPriceIdr)}",
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onToggleEaten,
                modifier = Modifier
                    .weight(1.3f)
                    .heightIn(min = 44.dp)
                    .testTag("today_mark_eaten_${slot.name.lowercase()}"),
                colors = if (isEaten) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (isEaten) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isEaten) "Tercatat" else "Sudah Dimakan",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = onSwap,
                modifier = Modifier
                    .weight(0.85f)
                    .heightIn(min = 44.dp)
                    .testTag("today_swap_${slot.name.lowercase()}"),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tukar", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun LoggedMealRowCard(
    meal: LoggedMeal,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = meal.slot.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• ${meal.calories} kkal",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = meal.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "P ${meal.proteinG}g · K ${meal.carbsG}g · L ${meal.fatG}g",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus log makanan",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
