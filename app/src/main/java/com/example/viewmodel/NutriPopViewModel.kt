package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiNutritionService
import com.example.data.MenuCatalog
import com.example.data.StateRepository
import com.example.model.AppState
import com.example.model.ChatMessage
import com.example.model.DailyLog
import com.example.model.LoggedMeal
import com.example.model.MealSlot
import com.example.model.MenuItem
import com.example.model.NutritionTargets
import com.example.model.ScannedFoodResult
import com.example.model.UserProfile
import com.example.model.WeightEntry
import com.example.utils.NutritionEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "NutriPopViewModel"

sealed interface PhotoScanUiState {
    data object Idle : PhotoScanUiState
    data object Analyzing : PhotoScanUiState
    data class Success(val result: ScannedFoodResult) : PhotoScanUiState
    data class Error(val message: String) : PhotoScanUiState
}

data class NutriPopUiState(
    val isLoaded: Boolean = false,
    val appState: AppState = AppState(),
    val todayIso: String = NutritionEngine.todayIso(),
    val todayDayIndex: Int = NutritionEngine.todayDayIndex(),
    val currentWeekKey: String = NutritionEngine.currentWeekKey(),
    val chatMessages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "welcome_msg",
            isUser = false,
            text = "Halo Poppy! Aku NutriPop, teman diet personalmu. Mau tanya ide menu warteg, camilan manis yang aman, atau tips atur porsi hari ini?"
        )
    ),
    val isChatSending: Boolean = false,
    val chatError: String? = null,
    val photoScanState: PhotoScanUiState = PhotoScanUiState.Idle
) {
    val targets: NutritionTargets
        get() = NutritionEngine.calculateTargets(appState.profile)

    val todayLog: DailyLog
        get() = appState.dailyLogs[todayIso] ?: DailyLog(dateIso = todayIso)

    val todayCompletedWorkouts: Set<Int>
        get() = appState.completedWorkoutsByWeek[currentWeekKey].orEmpty().toSet()
}

class NutriPopViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StateRepository(application.applicationContext)
    private val geminiService = GeminiNutritionService()

    private val _uiState = MutableStateFlow(NutriPopUiState())
    val uiState: StateFlow<NutriPopUiState> = _uiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val loaded = repository.loadInitialState()
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    appState = loaded,
                    todayIso = NutritionEngine.todayIso(),
                    todayDayIndex = NutritionEngine.todayDayIndex(),
                    currentWeekKey = NutritionEngine.currentWeekKey()
                )
            }
        }
    }

    private fun updateAppState(transform: (AppState) -> AppState) {
        val updated = transform(_uiState.value.appState)
        _uiState.update { it.copy(appState = updated) }
        viewModelScope.launch {
            repository.saveState(updated)
        }
    }

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    // ==================== PROFIL & ONBOARDING ====================

    fun completeOnboarding(profile: UserProfile) {
        val targets = NutritionEngine.calculateTargets(profile)
        val newPlan = NutritionEngine.generateWeeklyPlan(targets.targetCalories, profile.preferredModes)
        val today = NutritionEngine.todayIso()
        updateAppState { state ->
            val updatedEntries = if (state.weightEntries.isEmpty() ||
                (state.weightEntries.size == 1 && state.weightEntries.first().id == "initial_weight")
            ) {
                listOf(
                    WeightEntry(
                        id = "initial_weight",
                        dateIso = today,
                        weightKg = profile.currentWeightKg,
                        waistCm = null
                    )
                )
            } else {
                state.weightEntries
            }
            state.copy(
                hasCompletedOnboarding = true,
                profile = profile,
                weeklyPlan = newPlan,
                weightEntries = updatedEntries
            )
        }
        emitMessage("Profil siap! Semangat jalanin hari ini, ${profile.name}!")
    }

    fun skipOnboarding() {
        updateAppState { it.copy(hasCompletedOnboarding = true) }
    }

    fun updateProfile(profile: UserProfile, regeneratePlan: Boolean = false) {
        updateAppState { state ->
            val targets = NutritionEngine.calculateTargets(profile)
            val plan = if (regeneratePlan) {
                NutritionEngine.generateWeeklyPlan(targets.targetCalories, profile.preferredModes)
            } else {
                state.weeklyPlan
            }
            state.copy(profile = profile, weeklyPlan = plan)
        }
        emitMessage("Profil berhasil diperbarui")
    }

    fun applySimulationToProfile(
        currentWeightKg: Double,
        targetWeightKg: Double,
        heightCm: Int,
        age: Int,
        activityLevel: com.example.model.ActivityLevel,
        dailyDeficitKcal: Int,
        extraWorkoutsPerWeek: Int
    ) {
        updateAppState { state ->
            val updatedProfile = state.profile.copy(
                currentWeightKg = currentWeightKg,
                targetWeightKg = targetWeightKg,
                heightCm = heightCm,
                age = age,
                activityLevel = activityLevel,
                dailyDeficitKcal = dailyDeficitKcal
            )
            val targets = NutritionEngine.calculateTargets(updatedProfile)
            state.copy(
                profile = updatedProfile,
                weeklyPlan = NutritionEngine.generateWeeklyPlan(targets.targetCalories, updatedProfile.preferredModes),
                extraWorkoutSessionsPerWeek = extraWorkoutsPerWeek
            )
        }
        emitMessage("Pengaturan simulasi diterapkan ke profilmu!")
    }

    // ==================== HARI INI: HIDRASI & LOG MAKAN ====================

    fun adjustWater(deltaMl: Int) {
        val today = _uiState.value.todayIso
        updateAppState { state ->
            val currentLog = state.dailyLogs[today] ?: DailyLog(dateIso = today)
            val nextWater = (currentLog.waterMl + deltaMl).coerceIn(0, 6000)
            val updatedLogs = state.dailyLogs + (today to currentLog.copy(waterMl = nextWater))
            state.copy(dailyLogs = updatedLogs)
        }
    }

    fun logMenuToday(menu: MenuItem) {
        val today = _uiState.value.todayIso
        val newMeal = LoggedMeal(
            id = UUID.randomUUID().toString(),
            name = menu.name,
            slot = menu.slot,
            calories = menu.calories,
            proteinG = menu.proteinG,
            carbsG = menu.carbsG,
            fatG = menu.fatG,
            sourceMenuId = menu.id
        )
        updateAppState { state ->
            val currentLog = state.dailyLogs[today] ?: DailyLog(dateIso = today)
            val updatedLogs = state.dailyLogs + (today to currentLog.copy(meals = currentLog.meals + newMeal))
            state.copy(dailyLogs = updatedLogs)
        }
        emitMessage("${menu.name} dicatat (+${menu.calories} kkal)")
    }

    fun togglePlannedMealEaten(slot: MealSlot, menu: MenuItem) {
        val today = _uiState.value.todayIso
        val currentMeals = _uiState.value.todayLog.meals
        val existing = currentMeals.lastOrNull { it.sourceMenuId == menu.id && it.slot == slot }
        if (existing != null) {
            removeLoggedMeal(existing.id)
        } else {
            logMenuToday(menu)
        }
    }

    fun addManualMeal(
        name: String,
        slot: MealSlot,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int
    ) {
        val cleanName = name.trim().ifBlank { "Makanan Tambahan" }
        val today = _uiState.value.todayIso
        val newMeal = LoggedMeal(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            slot = slot,
            calories = calories.coerceIn(0, 4000),
            proteinG = proteinG.coerceIn(0, 300),
            carbsG = carbsG.coerceIn(0, 500),
            fatG = fatG.coerceIn(0, 250)
        )
        updateAppState { state ->
            val currentLog = state.dailyLogs[today] ?: DailyLog(dateIso = today)
            val updatedLogs = state.dailyLogs + (today to currentLog.copy(meals = currentLog.meals + newMeal))
            state.copy(dailyLogs = updatedLogs)
        }
        emitMessage("$cleanName dicatat ke hari ini")
    }

    fun removeLoggedMeal(mealId: String) {
        val today = _uiState.value.todayIso
        updateAppState { state ->
            val currentLog = state.dailyLogs[today] ?: return@updateAppState state
            val updatedMeals = currentLog.meals.filterNot { it.id == mealId }
            val updatedLogs = state.dailyLogs + (today to currentLog.copy(meals = updatedMeals))
            state.copy(dailyLogs = updatedLogs)
        }
        emitMessage("Catatan makanan dihapus")
    }

    // ==================== MENU: JADWAL 7 HARI & BELANJA ====================

    fun reshuffleWeeklyPlan() {
        updateAppState { state ->
            val targets = NutritionEngine.calculateTargets(state.profile)
            val newPlan = NutritionEngine.generateWeeklyPlan(
                targetCalories = targets.targetCalories,
                preferredModes = state.profile.preferredModes,
                seed = System.nanoTime()
            )
            state.copy(weeklyPlan = newPlan)
        }
        emitMessage("Jadwal 7 hari baru siap sesuai target kalorimu!")
    }

    fun swapPlannedMenu(dayIndex: Int, slot: MealSlot) {
        var swappedName = ""
        updateAppState { state ->
            val days = state.weeklyPlan.days.toMutableList()
            val idx = days.indexOfFirst { it.dayIndex == dayIndex }
            if (idx == -1) return@updateAppState state
            val currentDay = days[idx]
            val currentMenuId = currentDay.menuIdFor(slot)
            val replacement = NutritionEngine.pickSwapMenu(
                currentMenuId = currentMenuId,
                slot = slot,
                preferredModes = state.profile.preferredModes
            )
            swappedName = replacement.name
            days[idx] = currentDay.withMenuId(slot, replacement.id)
            state.copy(weeklyPlan = state.weeklyPlan.copy(days = days))
        }
        if (swappedName.isNotEmpty()) {
            emitMessage("Ditukar ke: $swappedName")
        }
    }

    fun toggleShoppingItem(key: String) {
        updateAppState { state ->
            val next = state.checkedShoppingKeys.toMutableSet()
            if (key in next) next.remove(key) else next.add(key)
            state.copy(checkedShoppingKeys = next.toList())
        }
    }

    fun resetShoppingChecks() {
        updateAppState { it.copy(checkedShoppingKeys = emptyList()) }
        emitMessage("Centang belanja direset")
    }

    // ==================== PROGRES: BERAT BADAN, OLAHRAGA, BACKUP ====================

    fun addWeightEntry(dateIso: String, weightKg: Double, waistCm: Double?) {
        val safeWeight = weightKg.coerceIn(30.0, 200.0)
        val safeWaist = waistCm?.coerceIn(40.0, 180.0)
        updateAppState { state ->
            val existingWithoutSameDate = state.weightEntries.filterNot { it.dateIso == dateIso }
            val newEntry = WeightEntry(
                id = UUID.randomUUID().toString(),
                dateIso = dateIso,
                weightKg = (safeWeight * 10.0).toInt() / 10.0,
                waistCm = safeWaist?.let { (it * 10.0).toInt() / 10.0 }
            )
            val sorted = (existingWithoutSameDate + newEntry).sortedBy { it.dateIso }
            val latestWeight = sorted.last().weightKg
            state.copy(
                weightEntries = sorted,
                profile = state.profile.copy(currentWeightKg = latestWeight)
            )
        }
        emitMessage("Progres berat badan tersimpan (${NutritionEngine.formatDecimal(safeWeight)} kg)")
    }

    fun deleteWeightEntry(entryId: String) {
        updateAppState { state ->
            val remaining = state.weightEntries.filterNot { it.id == entryId }
            val latestWeight = remaining.lastOrNull()?.weightKg ?: state.profile.startWeightKg
            state.copy(
                weightEntries = remaining,
                profile = state.profile.copy(currentWeightKg = latestWeight)
            )
        }
        emitMessage("Data berat badan dihapus")
    }

    fun toggleWorkoutCompleted(dayIndex: Int) {
        val weekKey = _uiState.value.currentWeekKey
        updateAppState { state ->
            val current = state.completedWorkoutsByWeek[weekKey].orEmpty().toMutableSet()
            if (dayIndex in current) current.remove(dayIndex) else current.add(dayIndex)
            val updatedMap = state.completedWorkoutsByWeek + (weekKey to current.sorted())
            state.copy(completedWorkoutsByWeek = updatedMap)
        }
    }

    fun exportStateJson(): String = repository.exportToJson(_uiState.value.appState)

    fun importStateJson(rawJson: String): Boolean {
        val result = repository.parseImportedJson(rawJson)
        return result.fold(
            onSuccess = { imported ->
                _uiState.update { it.copy(appState = imported) }
                viewModelScope.launch { repository.saveState(imported) }
                emitMessage("Data NutriPop berhasil diimpor!")
                true
            },
            onFailure = {
                emitMessage("File JSON tidak valid atau rusak. Pastikan file berasal dari ekspor NutriPop.")
                false
            }
        )
    }

    fun resetToDefault() {
        val fresh = repository.createDefaultState().copy(hasCompletedOnboarding = true)
        _uiState.update { it.copy(appState = fresh) }
        viewModelScope.launch { repository.saveState(fresh) }
        emitMessage("Data berhasil direset ke setelan awal")
    }

    // ==================== AI & INFO: CHAT & SCAN FOTO ====================

    fun sendChatMessage(rawText: String) {
        val prompt = rawText.trim()
        if (prompt.isEmpty() || _uiState.value.isChatSending) return

        val snapshot = _uiState.value
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = prompt)
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAiMsg = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg + placeholderAiMsg,
                isChatSending = true,
                chatError = null
            )
        }

        viewModelScope.launch {
            try {
                val reply = geminiService.streamDietChat(
                    userMessage = prompt,
                    historyMessages = snapshot.chatMessages,
                    profile = snapshot.appState.profile,
                    targets = snapshot.targets,
                    todayLog = snapshot.todayLog
                ) { partial ->
                    _uiState.update { state ->
                        val updated = state.chatMessages.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                        state.copy(chatMessages = updated)
                    }
                }

                if (reply.isBlank()) {
                    throw IllegalStateException("Respons asisten kosong.")
                }

                _uiState.update { state ->
                    val updated = state.chatMessages.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(text = reply, isStreaming = false) else msg
                    }
                    state.copy(chatMessages = updated, isChatSending = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diet chat failed", e)
                val friendly = geminiService.toFriendlyIndonesianError(e)
                _uiState.update { state ->
                    val cleaned = state.chatMessages.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                        .map { if (it.id == assistantMsgId) it.copy(isStreaming = false) else it }
                    state.copy(
                        chatMessages = cleaned,
                        isChatSending = false,
                        chatError = friendly
                    )
                }
            }
        }
    }

    fun clearChatError() {
        _uiState.update { it.copy(chatError = null) }
    }

    fun analyzeFoodPhoto(bitmap: Bitmap) {
        _uiState.update { it.copy(photoScanState = PhotoScanUiState.Analyzing) }
        viewModelScope.launch {
            try {
                val result = geminiService.analyzeFoodPhoto(bitmap)
                _uiState.update { it.copy(photoScanState = PhotoScanUiState.Success(result)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Food photo scan failed", e)
                _uiState.update {
                    it.copy(photoScanState = PhotoScanUiState.Error(geminiService.toFriendlyIndonesianError(e)))
                }
            }
        }
    }

    fun resetPhotoScan() {
        _uiState.update { it.copy(photoScanState = PhotoScanUiState.Idle) }
    }
}
