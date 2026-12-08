package com.example.model

import com.squareup.moshi.JsonClass

enum class ActivityLevel(
    val factor: Double,
    val label: String,
    val description: String
) {
    LIGHT(1.375, "Ringan", "Aktivitas harian santai, olahraga 1–2x/mgg"),
    MODERATE(1.55, "Sedang", "Aktif kuliah/kerja, olahraga 3–4x/mgg"),
    ACTIVE(1.725, "Aktif", "Banyak gerak harian, olahraga 5–6x/mgg")
}

enum class MealSlot(val label: String, val shortLabel: String) {
    BREAKFAST("Sarapan", "Sarapan"),
    LUNCH("Makan Siang", "Siang"),
    DINNER("Makan Malam", "Malam"),
    SNACK("Camilan", "Camilan")
}

enum class PrepMode(val label: String, val shortLabel: String) {
    COOK("Masak Cepat <15 mnt", "Masak Cepat"),
    WARTEG("Beli Warteg", "Warteg"),
    NO_COOK("Tanpa Kompor", "Tanpa Kompor")
}

enum class ShoppingCategory(val label: String) {
    PROTEIN("Protein"),
    CARBS_VEGGIES("Karbo & Sayur"),
    FRUITS_SNACKS("Buah & Camilan"),
    OTHERS("Lainnya")
}

@JsonClass(generateAdapter = true)
data class UserProfile(
    val name: String = "Poppy",
    val age: Int = 20,
    val heightCm: Int = 158,
    val startWeightKg: Double = 62.0,
    val currentWeightKg: Double = 62.0,
    val targetWeightKg: Double = 55.0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val dailyDeficitKcal: Int = 400,
    val waterTargetMl: Int = 2250,
    val preferredModes: List<PrepMode> = listOf(PrepMode.COOK, PrepMode.WARTEG, PrepMode.NO_COOK)
)

data class MenuItem(
    val id: String,
    val name: String,
    val slot: MealSlot,
    val mode: PrepMode,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val estPriceIdr: Int,
    val prepMinutes: Int,
    val tags: List<String>,
    val ingredients: List<String>,
    val tips: String
)

@JsonClass(generateAdapter = true)
data class DayPlan(
    val dayIndex: Int, // 0 = Senin .. 6 = Minggu
    val breakfastId: String,
    val lunchId: String,
    val dinnerId: String,
    val snackId: String
) {
    fun menuIdFor(slot: MealSlot): String = when (slot) {
        MealSlot.BREAKFAST -> breakfastId
        MealSlot.LUNCH -> lunchId
        MealSlot.DINNER -> dinnerId
        MealSlot.SNACK -> snackId
    }

    fun withMenuId(slot: MealSlot, menuId: String): DayPlan = when (slot) {
        MealSlot.BREAKFAST -> copy(breakfastId = menuId)
        MealSlot.LUNCH -> copy(lunchId = menuId)
        MealSlot.DINNER -> copy(dinnerId = menuId)
        MealSlot.SNACK -> copy(snackId = menuId)
    }
}

@JsonClass(generateAdapter = true)
data class WeeklyPlan(
    val days: List<DayPlan> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LoggedMeal(
    val id: String,
    val name: String,
    val slot: MealSlot,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val sourceMenuId: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class DailyLog(
    val dateIso: String,
    val waterMl: Int = 0,
    val meals: List<LoggedMeal> = emptyList()
) {
    val totalCalories: Int get() = meals.sumOf { it.calories }
    val totalProteinG: Int get() = meals.sumOf { it.proteinG }
    val totalCarbsG: Int get() = meals.sumOf { it.carbsG }
    val totalFatG: Int get() = meals.sumOf { it.fatG }
}

@JsonClass(generateAdapter = true)
data class WeightEntry(
    val id: String,
    val dateIso: String,
    val weightKg: Double,
    val waistCm: Double? = null
)

@JsonClass(generateAdapter = true)
data class AppState(
    val hasCompletedOnboarding: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val weeklyPlan: WeeklyPlan = WeeklyPlan(),
    val dailyLogs: Map<String, DailyLog> = emptyMap(),
    val weightEntries: List<WeightEntry> = emptyList(),
    val checkedShoppingKeys: List<String> = emptyList(),
    val completedWorkoutsByWeek: Map<String, List<Int>> = emptyMap(),
    val extraWorkoutSessionsPerWeek: Int = 2
)

data class NutritionTargets(
    val bmr: Int,
    val tdee: Int,
    val targetCalories: Int,
    val actualDeficit: Int,
    val weeklyLossKg: Double,
    val estimatedWeeks: Int,
    val proteinTargetG: Int,
    val carbsTargetG: Int,
    val fatTargetG: Int,
    val clampedToMinimum: Boolean
)

data class ProjectionPoint(
    val week: Int,
    val dietOnlyWeightKg: Double,
    val dietAndWorkoutWeightKg: Double
)

data class ShoppingItem(
    val key: String,
    val name: String,
    val category: ShoppingCategory,
    val occurrences: Int
)

data class WorkoutScheduleItem(
    val dayIndex: Int,
    val dayShort: String,
    val dayFull: String,
    val title: String,
    val duration: String,
    val category: String,
    val detail: String,
    val isRest: Boolean = false
)

data class FoodSwapItem(
    val id: String,
    val category: String,
    val fromName: String,
    val fromCalories: Int,
    val toName: String,
    val toCalories: Int,
    val tip: String
) {
    val savedCalories: Int get() = (fromCalories - toCalories).coerceAtLeast(0)
}

data class MythFactItem(
    val myth: String,
    val fact: String
)

data class CheatMealPreset(
    val id: String,
    val name: String,
    val calories: Int,
    val subtitle: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class ScannedFoodResult(
    val name: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val portionTip: String
)
