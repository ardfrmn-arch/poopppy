package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.MenuItem
import com.example.ui.components.ManualFoodLogDialog
import com.example.ui.components.MenuDetailBottomSheet
import com.example.ui.components.ProfileEditorDialog
import com.example.ui.screens.AiInfoScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SimulationScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.NutriPopTheme
import com.example.viewmodel.NutriPopViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            NutriPopTheme {
                NutriPopApp()
            }
        }
    }
}

private data class BottomTabDef(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val nutriPopTabs = listOf(
    BottomTabDef("Hari Ini", Icons.Rounded.Home, Icons.Outlined.Home, "nav_today"),
    BottomTabDef("Menu", Icons.Rounded.RestaurantMenu, Icons.Outlined.RestaurantMenu, "nav_menu"),
    BottomTabDef("Simulasi", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_simulation"),
    BottomTabDef("AI & Info", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_info"),
    BottomTabDef("Progres", Icons.AutoMirrored.Rounded.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp, "nav_progress")
)

@Composable
fun NutriPopApp(viewModel: NutriPopViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showManualLogDialog by remember { mutableStateOf(false) }
    var activeMenuDetail by remember { mutableStateOf<MenuItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Return to Hari Ini when pressing back on secondary tabs
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    if (!uiState.isLoaded) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        nutriPopTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        nutriPopTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                    ) {
                        when (selectedTab) {
                            0 -> TodayScreen(
                                uiState = uiState,
                                onEditProfile = { showEditProfileDialog = true },
                                onAdjustWater = viewModel::adjustWater,
                                onTogglePlannedMeal = viewModel::togglePlannedMealEaten,
                                onSwapPlannedMeal = viewModel::swapPlannedMenu,
                                onOpenMenuDetail = { activeMenuDetail = it },
                                onOpenManualLog = { showManualLogDialog = true },
                                onRemoveLoggedMeal = viewModel::removeLoggedMeal
                            )
                            1 -> MenuScreen(
                                uiState = uiState,
                                onReshufflePlan = viewModel::reshuffleWeeklyPlan,
                                onSwapMenu = viewModel::swapPlannedMenu,
                                onOpenMenuDetail = { activeMenuDetail = it },
                                onLogMenuToday = viewModel::logMenuToday,
                                onToggleShoppingKey = viewModel::toggleShoppingItem,
                                onResetShoppingChecks = viewModel::resetShoppingChecks
                            )
                            2 -> SimulationScreen(
                                uiState = uiState,
                                onApplyToProfile = viewModel::applySimulationToProfile
                            )
                            3 -> AiInfoScreen(
                                uiState = uiState,
                                onSendChat = viewModel::sendChatMessage,
                                onClearChatError = viewModel::clearChatError,
                                onAnalyzePhoto = viewModel::analyzeFoodPhoto,
                                onResetPhotoScan = viewModel::resetPhotoScan,
                                onSaveScannedMeal = { name, slot, cal, p, c, f ->
                                    viewModel.addManualMeal(name, slot, cal, p, c, f)
                                }
                            )
                            4 -> ProgressScreen(
                                uiState = uiState,
                                onAddWeightEntry = viewModel::addWeightEntry,
                                onDeleteWeightEntry = viewModel::deleteWeightEntry,
                                onToggleWorkout = viewModel::toggleWorkoutCompleted,
                                onEditProfile = { showEditProfileDialog = true },
                                onExportJson = viewModel::exportStateJson,
                                onImportJson = viewModel::importStateJson,
                                onResetDefault = viewModel::resetToDefault,
                                onNotify = viewModel::emitMessage
                            )
                        }
                    }
                }
            }
        }
    }

    // First-launch Onboarding Modal
    if (!uiState.appState.hasCompletedOnboarding) {
        ProfileEditorDialog(
            initialProfile = uiState.appState.profile,
            isOnboarding = true,
            onDismiss = { viewModel.skipOnboarding() },
            onSave = { updated -> viewModel.completeOnboarding(updated) }
        )
    }

    // Edit Profile Modal
    if (showEditProfileDialog) {
        ProfileEditorDialog(
            initialProfile = uiState.appState.profile,
            isOnboarding = false,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                viewModel.updateProfile(updated, regeneratePlan = false)
                showEditProfileDialog = false
            }
        )
    }

    // Manual Food Log Modal
    if (showManualLogDialog) {
        ManualFoodLogDialog(
            onDismiss = { showManualLogDialog = false },
            onAdd = { name, slot, cal, p, c, f ->
                viewModel.addManualMeal(name, slot, cal, p, c, f)
                showManualLogDialog = false
            }
        )
    }

    // Menu Detail Bottom Sheet
    activeMenuDetail?.let { menu ->
        MenuDetailBottomSheet(
            menu = menu,
            onDismiss = { activeMenuDetail = null },
            onLogToday = { viewModel.logMenuToday(it) }
        )
    }
}
