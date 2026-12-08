package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MenuCatalog
import com.example.model.MealSlot
import com.example.model.MenuItem
import com.example.model.PrepMode
import com.example.model.ShoppingCategory
import com.example.ui.components.NutriBadge
import com.example.ui.components.NutriCard
import com.example.ui.components.SubTabSegmentedBar
import com.example.ui.theme.NutriProtein
import com.example.ui.theme.NutriProteinContainer
import com.example.ui.theme.tabular
import com.example.utils.NutritionEngine
import com.example.viewmodel.NutriPopUiState

@Composable
fun MenuScreen(
    uiState: NutriPopUiState,
    onReshufflePlan: () -> Unit,
    onSwapMenu: (dayIndex: Int, slot: MealSlot) -> Unit,
    onOpenMenuDetail: (MenuItem) -> Unit,
    onLogMenuToday: (MenuItem) -> Unit,
    onToggleShoppingKey: (String) -> Unit,
    onResetShoppingChecks: () -> Unit
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Menu & Jadwal Makan",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "44 menu lokal Indonesia ramah kantong & mudah dibuat",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        SubTabSegmentedBar(
            tabs = listOf("Jadwal 7 Hari", "Katalog Menu", "Belanja"),
            selectedIndex = selectedSubTab,
            onSelect = { selectedSubTab = it },
            tagPrefix = "menu_subtab"
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (selectedSubTab) {
            0 -> WeeklyPlanSubTab(
                uiState = uiState,
                onReshufflePlan = onReshufflePlan,
                onSwapMenu = onSwapMenu,
                onOpenMenuDetail = onOpenMenuDetail,
                onLogMenuToday = onLogMenuToday
            )
            1 -> CatalogSubTab(
                onOpenMenuDetail = onOpenMenuDetail,
                onLogMenuToday = onLogMenuToday
            )
            2 -> ShoppingSubTab(
                uiState = uiState,
                onToggleShoppingKey = onToggleShoppingKey,
                onResetShoppingChecks = onResetShoppingChecks
            )
        }
    }
}

@Composable
private fun WeeklyPlanSubTab(
    uiState: NutriPopUiState,
    onReshufflePlan: () -> Unit,
    onSwapMenu: (Int, MealSlot) -> Unit,
    onOpenMenuDetail: (MenuItem) -> Unit,
    onLogMenuToday: (MenuItem) -> Unit
) {
    var selectedDay by rememberSaveable { mutableIntStateOf(uiState.todayDayIndex) }
    val dayPlan = uiState.appState.weeklyPlan.days.firstOrNull { it.dayIndex == selectedDay }
        ?: uiState.appState.weeklyPlan.days.firstOrNull()

    val dayMenus = remember(dayPlan) {
        if (dayPlan == null) emptyList() else MealSlot.entries.mapNotNull { slot ->
            MenuCatalog.findById(dayPlan.menuIdFor(slot))?.let { slot to it }
        }
    }
    val totalCal = dayMenus.sumOf { it.second.calories }
    val totalP = dayMenus.sumOf { it.second.proteinG }
    val totalC = dayMenus.sumOf { it.second.carbsG }
    val totalF = dayMenus.sumOf { it.second.fatG }
    val totalPrice = dayMenus.sumOf { it.second.estPriceIdr }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Day Selector Row (Sen - Min)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NutritionEngine.dayShortNames.forEachIndexed { idx, label ->
                    val isSelected = idx == selectedDay
                    val isToday = idx == uiState.todayDayIndex
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("day_chip_$idx")
                            .clickable { selectedDay = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            if (isToday) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Totals + Reshuffle CTA
        item {
            NutriCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = NutritionEngine.dayFullNames.getOrElse(selectedDay) { "Hari" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${NutritionEngine.formatNumber(totalCal)} kkal · P ${totalP}g · K ${totalC}g · L ${totalF}g",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Est. budget harian: ${NutritionEngine.formatIdr(totalPrice)}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    FilledTonalButton(
                        onClick = onReshufflePlan,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("reshuffle_weekly_plan_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Acak Ulang", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 4 Meal Slots
        items(dayMenus, key = { "${selectedDay}_${it.first.name}_${it.second.id}" }) { (slot, menu) ->
            NutriCard(onClick = { onOpenMenuDetail(menu) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "P ${menu.proteinG}g · K ${menu.carbsG}g · L ${menu.fatG}g · ${NutritionEngine.formatIdr(menu.estPriceIdr)}",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSwapMenu(selectedDay, slot) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("plan_swap_${slot.name.lowercase()}"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tukar Menu", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = { onLogMenuToday(menu) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Catat Hari Ini", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogSubTab(
    onOpenMenuDetail: (MenuItem) -> Unit,
    onLogMenuToday: (MenuItem) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedSlot by remember { mutableStateOf<MealSlot?>(null) }
    var selectedMode by remember { mutableStateOf<PrepMode?>(null) }
    var onlyHighProtein by rememberSaveable { mutableStateOf(false) }
    var onlyBudget by rememberSaveable { mutableStateOf(false) }

    val filteredMenus = remember(query, selectedSlot, selectedMode, onlyHighProtein, onlyBudget) {
        val q = query.trim().lowercase()
        MenuCatalog.allMenus.filter { item ->
            val matchText = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.ingredients.any { it.lowercase().contains(q) } ||
                item.tags.any { it.lowercase().contains(q) }
            val matchSlot = selectedSlot == null || item.slot == selectedSlot
            val matchMode = selectedMode == null || item.mode == selectedMode
            val matchProtein = !onlyHighProtein || "Tinggi Protein" in item.tags || item.proteinG >= 20
            val matchBudget = !onlyBudget || item.estPriceIdr <= 15000
            matchText && matchSlot && matchMode && matchProtein && matchBudget
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari menu atau bahan (mis. telur, warteg, oat)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input")
            )
        }

        // Slot Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedSlot == null,
                    onClick = { selectedSlot = null },
                    label = { Text("Semua") }
                )
                MealSlot.entries.forEach { slot ->
                    FilterChip(
                        selected = selectedSlot == slot,
                        onClick = { selectedSlot = if (selectedSlot == slot) null else slot },
                        label = { Text(slot.shortLabel) }
                    )
                }
            }
        }

        // Mode & Tag Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrepMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = if (selectedMode == mode) null else mode },
                        label = { Text(mode.shortLabel) }
                    )
                }
                FilterChip(
                    selected = onlyHighProtein,
                    onClick = { onlyHighProtein = !onlyHighProtein },
                    label = { Text("Tinggi Protein") }
                )
                FilterChip(
                    selected = onlyBudget,
                    onClick = { onlyBudget = !onlyBudget },
                    label = { Text("Hemat <Rp15rb") }
                )
            }
        }

        item {
            Text(
                text = "Menampilkan ${filteredMenus.size} dari ${MenuCatalog.allMenus.size} menu",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (filteredMenus.isEmpty()) {
            item {
                NutriCard {
                    Text(
                        text = "Belum ada menu yang cocok dengan filter tersebut. Coba longgarkan pilihan filtermu ya!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredMenus, key = { it.id }) { menu ->
                NutriCard(onClick = { onOpenMenuDetail(menu) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NutriBadge(text = menu.slot.shortLabel)
                            NutriBadge(
                                text = menu.mode.shortLabel,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if ("Tinggi Protein" in menu.tags) {
                                NutriBadge(
                                    text = "Tinggi Protein",
                                    containerColor = NutriProteinContainer,
                                    contentColor = NutriProtein
                                )
                            }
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "P ${menu.proteinG}g · K ${menu.carbsG}g · L ${menu.fatG}g",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${menu.prepMinutes} mnt",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = NutritionEngine.formatIdr(menu.estPriceIdr),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { onLogMenuToday(menu) },
                            modifier = Modifier.heightIn(min = 40.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Catat", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingSubTab(
    uiState: NutriPopUiState,
    onToggleShoppingKey: (String) -> Unit,
    onResetShoppingChecks: () -> Unit
) {
    val itemsList = remember(uiState.appState.weeklyPlan) {
        NutritionEngine.buildShoppingList(uiState.appState.weeklyPlan)
    }
    val checkedSet = remember(uiState.appState.checkedShoppingKeys) {
        uiState.appState.checkedShoppingKeys.toSet()
    }
    val checkedCount = itemsList.count { it.key in checkedSet }
    val grouped = remember(itemsList) {
        itemsList.groupBy { it.category }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NutriCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daftar Belanja Mingguan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$checkedCount dari ${itemsList.size} bahan sudah dibeli",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = onResetShoppingChecks,
                        enabled = checkedCount > 0,
                        modifier = Modifier.testTag("reset_shopping_checks_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Centang")
                    }
                }
            }
        }

        ShoppingCategory.entries.forEach { category ->
            val catItems = grouped[category].orEmpty()
            if (catItems.isNotEmpty()) {
                item(key = "cat_header_${category.name}") {
                    Text(
                        text = "${category.label} (${catItems.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                item(key = "cat_card_${category.name}") {
                    NutriCard {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            catItems.forEach { item ->
                                val isChecked = item.key in checkedSet
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp)
                                        .clickable { onToggleShoppingKey(item.key) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { onToggleShoppingKey(item.key) }
                                    )
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (item.occurrences > 1) {
                                        Box(modifier = Modifier.padding(start = 6.dp)) {
                                            NutriBadge(
                                                text = "×${item.occurrences}",
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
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
    }
}
