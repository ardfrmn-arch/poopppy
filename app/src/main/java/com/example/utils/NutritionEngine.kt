package com.example.utils

import com.example.data.MenuCatalog
import com.example.model.ActivityLevel
import com.example.model.DayPlan
import com.example.model.MealSlot
import com.example.model.MenuItem
import com.example.model.NutritionTargets
import com.example.model.PrepMode
import com.example.model.ProjectionPoint
import com.example.model.ShoppingCategory
import com.example.model.ShoppingItem
import com.example.model.UserProfile
import com.example.model.WeeklyPlan
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

object NutritionEngine {

    const val MIN_SAFE_CALORIES = 1200
    const val KCAL_PER_EXTRA_WORKOUT = 200
    private val indonesiaLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()

    val dayShortNames = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val dayFullNames = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    /**
     * Rumus Mifflin-St Jeor Wanita (aman dari NaN, pembagian nol, dan selalu >= 1.200 kkal/hari).
     */
    fun calculateTargets(
        currentWeightKg: Double,
        targetWeightKg: Double,
        heightCm: Int,
        age: Int,
        activityLevel: ActivityLevel,
        dailyDeficitKcal: Int
    ): NutritionTargets {
        val safeWeight = currentWeightKg.coerceIn(30.0, 200.0)
        val safeTarget = targetWeightKg.coerceIn(30.0, 200.0)
        val safeHeight = heightCm.coerceIn(120, 220)
        val safeAge = age.coerceIn(14, 90)
        val safeDeficit = dailyDeficitKcal.coerceIn(0, 1000)

        val bmr = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) - 161.0
        val tdee = (bmr * activityLevel.factor).coerceAtLeast(MIN_SAFE_CALORIES.toDouble())
        val rawTarget = (tdee - safeDeficit).roundToInt()
        val clamped = rawTarget < MIN_SAFE_CALORIES
        val targetCalories = max(MIN_SAFE_CALORIES, rawTarget)
        val actualDeficit = max(0.0, tdee - targetCalories)
        val weeklyLossKg = (actualDeficit * 7.0) / 7700.0

        val estimatedWeeks = if (safeWeight > safeTarget && weeklyLossKg > 0.001) {
            ceil((safeWeight - safeTarget) / weeklyLossKg).toInt().coerceIn(1, 260)
        } else {
            0
        }

        val proteinTargetG = ((targetCalories * 0.30) / 4.0).roundToInt().coerceAtLeast(1)
        val carbsTargetG = ((targetCalories * 0.45) / 4.0).roundToInt().coerceAtLeast(1)
        val fatTargetG = ((targetCalories * 0.25) / 9.0).roundToInt().coerceAtLeast(1)

        return NutritionTargets(
            bmr = bmr.roundToInt(),
            tdee = tdee.roundToInt(),
            targetCalories = targetCalories,
            actualDeficit = actualDeficit.roundToInt(),
            weeklyLossKg = weeklyLossKg,
            estimatedWeeks = estimatedWeeks,
            proteinTargetG = proteinTargetG,
            carbsTargetG = carbsTargetG,
            fatTargetG = fatTargetG,
            clampedToMinimum = clamped
        )
    }

    fun calculateTargets(profile: UserProfile): NutritionTargets = calculateTargets(
        currentWeightKg = profile.currentWeightKg,
        targetWeightKg = profile.targetWeightKg,
        heightCm = profile.heightCm,
        age = profile.age,
        activityLevel = profile.activityLevel,
        dailyDeficitKcal = profile.dailyDeficitKcal
    )

    /**
     * Menghasilkan titik grafik proyeksi berat badan Minggu 0 s.d. mencapai Target BB:
     * (1) Defisit Makan Saja vs. (2) Defisit Makan + Olahraga Tambahan (sesi/minggu @ ~200 kkal).
     */
    fun generateWeightProjection(
        currentWeightKg: Double,
        targetWeightKg: Double,
        targets: NutritionTargets,
        extraWorkoutsPerWeek: Int
    ): List<ProjectionPoint> {
        val safeStart = currentWeightKg.coerceIn(30.0, 200.0)
        val safeTarget = targetWeightKg.coerceIn(30.0, 200.0)
        val dietWeeklyLoss = targets.weeklyLossKg.coerceAtLeast(0.0)
        val extraWeeklyLoss = (extraWorkoutsPerWeek.coerceIn(0, 7) * KCAL_PER_EXTRA_WORKOUT) / 7700.0
        val combinedWeeklyLoss = dietWeeklyLoss + extraWeeklyLoss

        if (safeStart <= safeTarget || (dietWeeklyLoss <= 0.0001 && combinedWeeklyLoss <= 0.0001)) {
            return (0..8).map { week ->
                ProjectionPoint(week, safeStart, safeStart)
            }
        }

        val maxWeeksDiet = if (dietWeeklyLoss > 0.001) {
            ceil((safeStart - safeTarget) / dietWeeklyLoss).toInt()
        } else {
            ceil((safeStart - safeTarget) / combinedWeeklyLoss).toInt()
        }
        val totalWeeks = maxWeeksDiet.coerceIn(4, 52)

        return (0..totalWeeks).map { week ->
            val dietWeight = (safeStart - dietWeeklyLoss * week).coerceAtLeast(safeTarget)
            val comboWeight = (safeStart - combinedWeeklyLoss * week).coerceAtLeast(safeTarget)
            ProjectionPoint(
                week = week,
                dietOnlyWeightKg = (dietWeight * 10.0).roundToInt() / 10.0,
                dietAndWorkoutWeightKg = (comboWeight * 10.0).roundToInt() / 10.0
            )
        }
    }

    fun estimatedWeeksWithWorkout(
        currentWeightKg: Double,
        targetWeightKg: Double,
        targets: NutritionTargets,
        extraWorkoutsPerWeek: Int
    ): Int {
        if (currentWeightKg <= targetWeightKg) return 0
        val combinedWeeklyLoss = targets.weeklyLossKg +
            (extraWorkoutsPerWeek.coerceIn(0, 7) * KCAL_PER_EXTRA_WORKOUT) / 7700.0
        return if (combinedWeeklyLoss > 0.001) {
            ceil((currentWeightKg - targetWeightKg) / combinedWeeklyLoss).toInt().coerceIn(1, 260)
        } else {
            0
        }
    }

    data class CheatMealAdjustment(
        val briskWalkMinutes: Int,
        val lightJogMinutes: Int,
        val riceScoopsReduced: Double
    )

    fun calculateCheatMealAdjustment(calories: Int): CheatMealAdjustment {
        val safeCal = calories.coerceIn(0, 3000)
        val walkMin = (safeCal / 4.2).roundToInt()
        val jogMin = (safeCal / 8.5).roundToInt()
        val riceScoops = ((safeCal / 130.0) * 10.0).roundToInt() / 10.0
        return CheatMealAdjustment(
            briskWalkMinutes = walkMin,
            lightJogMinutes = jogMin,
            riceScoopsReduced = riceScoops
        )
    }

    /**
     * Membuat jadwal makan 7 hari menyesuaikan target kalori & mode masak preferensi pengguna.
     */
    fun generateWeeklyPlan(
        targetCalories: Int,
        preferredModes: List<PrepMode> = PrepMode.entries,
        seed: Long = System.currentTimeMillis()
    ): WeeklyPlan {
        val random = Random(seed)
        val activeModes = preferredModes.ifEmpty { PrepMode.entries }.toSet()

        fun poolFor(slot: MealSlot): List<MenuItem> {
            val filtered = MenuCatalog.bySlot(slot).filter { it.mode in activeModes }
            return filtered.ifEmpty { MenuCatalog.bySlot(slot) }
        }

        val breakfasts = poolFor(MealSlot.BREAKFAST)
        val lunches = poolFor(MealSlot.LUNCH)
        val dinners = poolFor(MealSlot.DINNER)
        val snacks = poolFor(MealSlot.SNACK)

        val idealBf = (targetCalories * 0.25).roundToInt()
        val idealLn = (targetCalories * 0.34).roundToInt()
        val idealDn = (targetCalories * 0.29).roundToInt()
        val idealSn = (targetCalories * 0.12).roundToInt()

        val usedBf = mutableSetOf<String>()
        val usedLn = mutableSetOf<String>()
        val usedDn = mutableSetOf<String>()
        val usedSn = mutableSetOf<String>()

        fun pickFor(pool: List<MenuItem>, idealCal: Int, used: MutableSet<String>): MenuItem {
            val unused = pool.filter { it.id !in used }.ifEmpty {
                used.clear()
                pool
            }
            val sorted = unused.sortedBy { abs(it.calories - idealCal) }
            val topCandidates = sorted.take(minOf(4, sorted.size))
            val picked = topCandidates[random.nextInt(topCandidates.size)]
            used.add(picked.id)
            return picked
        }

        val days = (0..6).map { dayIndex ->
            val bf = pickFor(breakfasts, idealBf, usedBf)
            val ln = pickFor(lunches, idealLn, usedLn)
            val dn = pickFor(dinners, idealDn, usedDn)
            val remaining = (targetCalories - (bf.calories + ln.calories + dn.calories)).coerceAtLeast(90)
            val sn = pickFor(snacks, minOf(idealSn + 40, remaining), usedSn)
            DayPlan(
                dayIndex = dayIndex,
                breakfastId = bf.id,
                lunchId = ln.id,
                dinnerId = dn.id,
                snackId = sn.id
            )
        }
        return WeeklyPlan(days)
    }

    /**
     * Tukar menu 1-klik: mengganti slot dengan menu lain dalam slot yang sama yang kalorinya setara (±70 kkal).
     */
    fun pickSwapMenu(
        currentMenuId: String,
        slot: MealSlot,
        preferredModes: List<PrepMode> = PrepMode.entries
    ): MenuItem {
        val current = MenuCatalog.findById(currentMenuId)
        val activeModes = preferredModes.ifEmpty { PrepMode.entries }.toSet()
        val allInSlot = MenuCatalog.bySlot(slot).filter { it.id != currentMenuId }
        if (allInSlot.isEmpty()) {
            return current ?: MenuCatalog.allMenus.first()
        }

        val refCalories = current?.calories ?: 350
        val within70Preferred = allInSlot.filter {
            it.mode in activeModes && abs(it.calories - refCalories) <= 70
        }
        if (within70Preferred.isNotEmpty()) {
            return within70Preferred.random()
        }

        val within70Any = allInSlot.filter { abs(it.calories - refCalories) <= 70 }
        if (within70Any.isNotEmpty()) {
            return within70Any.random()
        }

        return allInSlot.minBy { abs(it.calories - refCalories) }
    }

    /**
     * Menggabungkan seluruh bahan dari WeeklyPlan aktif ke daftar belanja mingguan berkategori.
     */
    fun buildShoppingList(weeklyPlan: WeeklyPlan): List<ShoppingItem> {
        val counts = linkedMapOf<String, Pair<String, Int>>()
        weeklyPlan.days.forEach { day ->
            listOf(day.breakfastId, day.lunchId, day.dinnerId, day.snackId).forEach { id ->
                val menu = MenuCatalog.findById(id) ?: return@forEach
                menu.ingredients.forEach { rawIngredient ->
                    val normalized = cleanIngredientName(rawIngredient)
                    val key = normalized.lowercase(indonesiaLocale)
                    val existing = counts[key]
                    if (existing == null) {
                        counts[key] = normalized to 1
                    } else {
                        counts[key] = existing.first to (existing.second + 1)
                    }
                }
            }
        }

        return counts.map { (key, pair) ->
            ShoppingItem(
                key = key,
                name = pair.first,
                category = categorizeIngredient(pair.first),
                occurrences = pair.second
            )
        }.sortedWith(compareBy<ShoppingItem> { it.category.ordinal }.thenBy { it.name })
    }

    private fun cleanIngredientName(raw: String): String {
        val trimmed = raw.trim()
        // Keep friendly ingredient label without verbose parentheticals if long
        return trimmed.replace(Regex("\\s+"), " ")
    }

    private fun categorizeIngredient(name: String): ShoppingCategory {
        val lower = name.lowercase(indonesiaLocale)
        return when {
            listOf(
                "telur", "ayam", "ikan", "tongkol", "kembung", "tuna", "udang",
                "tempe", "tahu", "bakso", "yogurt", "susu", "keju", "edamame", "sate", "pepes"
            ).any { it in lower } -> ShoppingCategory.PROTEIN

            listOf(
                "nasi", "beras", "bubur", "lontong", "oat", "roti", "ubi", "kentang",
                "tortilla", "soun", "bihun", "onigiri", "bayam", "kangkung", "brokoli",
                "wortel", "buncis", "selada", "timun", "tomat", "sayur", "capcay",
                "pakcoy", "sawi", "tauge", "kol", "oyong", "jamur", "jagung", "lalapan", "pecel"
            ).any { it in lower } -> ShoppingCategory.CARBS_VEGGIES

            listOf(
                "pisang", "mangga", "apel", "pepaya", "stroberi", "anggur", "semangka",
                "melon", "almond", "chia", "granola", "cincau", "selai", "kacang"
            ).any { it in lower } -> ShoppingCategory.FRUITS_SNACKS

            else -> ShoppingCategory.OTHERS
        }
    }

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    /** Returns 0 for Senin .. 6 for Minggu */
    fun todayDayIndex(): Int {
        val cal = Calendar.getInstance()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    /** Returns ISO week key like "2026-W49" */
    fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun estimatedTargetDateText(weeksFromNow: Int): String {
        if (weeksFromNow <= 0) return "Target sudah tercapai!"
        val cal = Calendar.getInstance()
        cal.add(Calendar.WEEK_OF_YEAR, weeksFromNow)
        val sdf = SimpleDateFormat("d MMM yyyy", indonesiaLocale)
        return sdf.format(cal.time)
    }

    fun formatShortDate(dateIso: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("d MMM", indonesiaLocale)
            val date = parser.parse(dateIso)
            if (date != null) formatter.format(date) else dateIso
        } catch (_: Exception) {
            dateIso
        }
    }

    fun formatIdr(amount: Int): String {
        val nf = NumberFormat.getNumberInstance(indonesiaLocale)
        return "Rp${nf.format(amount)}"
    }

    fun formatNumber(value: Int): String {
        val nf = NumberFormat.getNumberInstance(indonesiaLocale)
        return nf.format(value)
    }

    fun formatDecimal(value: Double, decimals: Int = 1): String {
        return String.format(indonesiaLocale, "%.${decimals}f", value)
    }
}
