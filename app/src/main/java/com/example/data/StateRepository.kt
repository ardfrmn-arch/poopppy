package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppState
import com.example.model.PrepMode
import com.example.model.UserProfile
import com.example.model.WeightEntry
import com.example.utils.NutritionEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.nutriPopDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nutripop_prefs"
)

class StateRepository(private val context: Context) {

    companion object {
        const val STATE_KEY_NAME = "nutripop_state_v1"
        private val STATE_KEY = stringPreferencesKey(STATE_KEY_NAME)
    }

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(AppState::class.java).indent("  ")

    fun createDefaultState(): AppState {
        val defaultProfile = UserProfile()
        val targets = NutritionEngine.calculateTargets(defaultProfile)
        val initialPlan = NutritionEngine.generateWeeklyPlan(
            targetCalories = targets.targetCalories,
            preferredModes = defaultProfile.preferredModes,
            seed = 20260401L
        )
        val today = NutritionEngine.todayIso()
        return AppState(
            hasCompletedOnboarding = false,
            profile = defaultProfile,
            weeklyPlan = initialPlan,
            dailyLogs = emptyMap(),
            weightEntries = listOf(
                WeightEntry(
                    id = "initial_weight",
                    dateIso = today,
                    weightKg = defaultProfile.startWeightKg,
                    waistCm = null
                )
            ),
            checkedShoppingKeys = emptyList(),
            completedWorkoutsByWeek = emptyMap(),
            extraWorkoutSessionsPerWeek = 2
        )
    }

    val stateFlow: Flow<AppState> = context.nutriPopDataStore.data.map { prefs ->
        val raw = prefs[STATE_KEY]
        if (raw.isNullOrBlank()) {
            createDefaultState()
        } else {
            runCatching {
                sanitizeState(adapter.fromJson(raw) ?: createDefaultState())
            }.getOrElse {
                createDefaultState()
            }
        }
    }

    suspend fun loadInitialState(): AppState = stateFlow.first()

    suspend fun saveState(state: AppState) {
        val sanitized = sanitizeState(state)
        val json = adapter.toJson(sanitized)
        context.nutriPopDataStore.edit { prefs ->
            prefs[STATE_KEY] = json
        }
    }

    fun exportToJson(state: AppState): String = adapter.toJson(sanitizeState(state))

    fun parseImportedJson(rawJson: String): Result<AppState> {
        return runCatching {
            val parsed = adapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Format file JSON tidak valid.")
            sanitizeState(parsed).copy(hasCompletedOnboarding = true)
        }
    }

    private fun sanitizeState(state: AppState): AppState {
        val p = state.profile
        val safeProfile = p.copy(
            name = p.name.trim().ifBlank { "Poppy" },
            age = p.age.coerceIn(14, 90),
            heightCm = p.heightCm.coerceIn(120, 220),
            startWeightKg = if (p.startWeightKg.isFinite()) p.startWeightKg.coerceIn(30.0, 200.0) else 62.0,
            currentWeightKg = if (p.currentWeightKg.isFinite()) p.currentWeightKg.coerceIn(30.0, 200.0) else 62.0,
            targetWeightKg = if (p.targetWeightKg.isFinite()) p.targetWeightKg.coerceIn(30.0, 200.0) else 55.0,
            dailyDeficitKcal = p.dailyDeficitKcal.coerceIn(0, 800),
            waterTargetMl = p.waterTargetMl.coerceIn(1000, 5000),
            preferredModes = p.preferredModes.ifEmpty { PrepMode.entries }
        )
        val targets = NutritionEngine.calculateTargets(safeProfile)
        val validPlan = if (state.weeklyPlan.days.size == 7) {
            state.weeklyPlan
        } else {
            NutritionEngine.generateWeeklyPlan(targets.targetCalories, safeProfile.preferredModes)
        }
        return state.copy(
            profile = safeProfile,
            weeklyPlan = validPlan,
            extraWorkoutSessionsPerWeek = state.extraWorkoutSessionsPerWeek.coerceIn(0, 6)
        )
    }
}
