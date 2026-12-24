package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class WorkoutCategory(
    val label: String,
    val estimatedCalPerMin: Int,
) {
    STRENGTH("Strength", 7),
    CARDIO("Cardio", 10),
    HIIT("HIIT", 12),
    MOBILITY("Mobility", 4),
    OTHER("Other", 6);

    companion object {
        fun fromRaw(raw: String?): WorkoutCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack");

    companion object {
        fun fromRaw(raw: String?): MealType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SNACK
    }
}

enum class WeightUnit(val label: String) {
    KG("kg"),
    LB("lb");

    fun formatFromKg(weightKg: Double): String {
        val value = fromKg(weightKg)
        return String.format(Locale.US, "%.1f %s", value, label)
    }

    fun fromKg(weightKg: Double): Double =
        if (this == KG) weightKg else weightKg * 2.2046226218

    fun toKg(displayValue: Double): Double =
        if (this == KG) displayValue else displayValue / 2.2046226218

    companion object {
        fun fromRaw(raw: String?): WeightUnit =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: KG
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val displayName: String = "Athlete",
    val dailyMinutesGoal: Long = 45L,
    val dailyCaloriesGoal: Long = 500L,
    val dailyCalorieIntakeGoal: Long = 2000L,
    val dailyWaterGoalMl: Long = 2500L,
    val weeklyWorkoutsGoal: Long = 5L,
    val weightUnit: String = WeightUnit.KG.name,
    val ageYears: Long? = null,
    val biologicalSex: String? = null,
    val heightCm: Double? = null,
    val bodyWeightKg: Double? = null,
    val activityLevel: String? = null,
    val goalType: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedWeightUnit: WeightUnit get() = WeightUnit.fromRaw(weightUnit)
    val resolvedSex: BiologicalSex get() = BiologicalSex.fromRaw(biologicalSex)
    val resolvedActivityLevel: ActivityLevel get() = ActivityLevel.fromRaw(activityLevel)
    val resolvedGoalType: CalorieGoalType get() = CalorieGoalType.fromRaw(goalType)
    val hasMaintenanceDetails: Boolean
        get() = ageYears != null && heightCm != null && bodyWeightKg != null
}

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = WorkoutCategory.STRENGTH.name,
    val durationMinutes: Long = 0L,
    val caloriesBurned: Long = 0L,
    val completedDate: String = DateUtils.todayKey(),
    val setsCount: Long? = null,
    val repsCount: Long? = null,
    val distanceKm: Double? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedCategory: WorkoutCategory get() = WorkoutCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class MealLog(
    @DocumentId val id: String = "",
    val name: String = "",
    val mealType: String = MealType.LUNCH.name,
    val calories: Long = 0L,
    val loggedDate: String = DateUtils.todayKey(),
    val proteinG: Long? = null,
    val carbsG: Long? = null,
    val fatG: Long? = null,
    val fiberG: Double? = null,
    val sugarG: Double? = null,
    val sodiumMg: Long? = null,
    val potassiumMg: Long? = null,
    val calciumMg: Long? = null,
    val ironMg: Double? = null,
    val vitaminCMg: Double? = null,
    val vitaminDMcg: Double? = null,
    val quantityGrams: Double? = null,
    val quantityLabel: String? = null,
    val servings: Double? = null,
    val nutrientHighlights: List<String> = emptyList(),
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedMealType: MealType get() = MealType.fromRaw(mealType)
}

@Keep
@IgnoreExtraProperties
data class HydrationLog(
    @DocumentId val id: String = "",
    val date: String = DateUtils.todayKey(),
    val amountMl: Long = 0L,
    val goalMl: Long = 2500L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BodyMetric(
    @DocumentId val id: String = "",
    val weightKg: Double = 70.0,
    val recordedDate: String = DateUtils.todayKey(),
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class FoodPreset(
    val id: String,
    val name: String,
    val servingLabel: String,
    val defaultMealType: MealType,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
)

data class WorkoutTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WorkoutCategory,
    val durationMinutes: Int,
    val estimatedCalories: Int,
    val defaultWorkSec: Int = 45,
    val defaultRestSec: Int = 15,
    val defaultRounds: Int = 8,
    val difficulty: String = "Intermediate",
)

data class DailyChartPoint(
    val dateKey: String,
    val dayLabel: String,
    val minutes: Int,
    val caloriesBurned: Int,
    val caloriesEaten: Int,
    val isToday: Boolean,
)

object FoodPresets {
    val all: List<FoodPreset> = listOf(
        FoodPreset("egg_boiled", "Boiled Eggs (2)", "2 large", MealType.BREAKFAST, 155, 13, 1, 11),
        FoodPreset("oatmeal", "Oatmeal & Berries", "1 bowl", MealType.BREAKFAST, 300, 10, 52, 6),
        FoodPreset("greek_yogurt", "Greek Yogurt Cup", "170 g", MealType.SNACK, 130, 17, 7, 3),
        FoodPreset("protein_shake", "Whey Protein Shake", "1 scoop", MealType.SNACK, 140, 25, 4, 2),
        FoodPreset("banana", "Banana", "1 medium", MealType.SNACK, 105, 1, 27, 0),
        FoodPreset("chicken_rice", "Grilled Chicken & Rice", "1 plate", MealType.LUNCH, 480, 42, 52, 10),
        FoodPreset("salmon_veg", "Salmon & Veggies", "1 plate", MealType.DINNER, 460, 38, 16, 26),
        FoodPreset("paneer_roti", "Paneer Curry & 2 Roti", "1 plate", MealType.LUNCH, 520, 24, 54, 22),
        FoodPreset("dal_rice", "Dal & Steamed Rice", "1 bowl", MealType.DINNER, 390, 14, 68, 6),
        FoodPreset("avocado_toast", "Avocado Toast", "2 slices", MealType.BREAKFAST, 340, 9, 34, 19),
        FoodPreset("mixed_salad", "Chicken Caesar Salad", "1 bowl", MealType.LUNCH, 360, 30, 14, 20),
        FoodPreset("almonds", "Roasted Almonds", "28 g", MealType.SNACK, 165, 6, 6, 14),
        FoodPreset("apple", "Apple", "1 medium", MealType.SNACK, 95, 0, 25, 0),
        FoodPreset("peanut_butter", "Peanut Butter Toast", "1 slice", MealType.BREAKFAST, 210, 8, 18, 12),
    )
}

object CuratedTemplates {
    val all: List<WorkoutTemplate> = listOf(
        WorkoutTemplate(
            id = "tpl_upper_power",
            title = "Upper Body Power",
            subtitle = "Compound press, rows, and core stability",
            category = WorkoutCategory.STRENGTH,
            durationMinutes = 40,
            estimatedCalories = 290,
            defaultWorkSec = 45,
            defaultRestSec = 20,
            defaultRounds = 12,
            difficulty = "Intermediate",
        ),
        WorkoutTemplate(
            id = "tpl_track_intervals",
            title = "Sunrise Track Intervals",
            subtitle = "Fast 400m repeats with active jog recovery",
            category = WorkoutCategory.CARDIO,
            durationMinutes = 30,
            estimatedCalories = 340,
            defaultWorkSec = 60,
            defaultRestSec = 30,
            defaultRounds = 10,
            difficulty = "All Levels",
        ),
        WorkoutTemplate(
            id = "tpl_volt_hiit",
            title = "Volt 20 HIIT Burn",
            subtitle = "High-output bodyweight metabolic conditioning",
            category = WorkoutCategory.HIIT,
            durationMinutes = 20,
            estimatedCalories = 260,
            defaultWorkSec = 40,
            defaultRestSec = 20,
            defaultRounds = 10,
            difficulty = "Intense",
        ),
        WorkoutTemplate(
            id = "tpl_lower_strength",
            title = "Lower Body Foundations",
            subtitle = "Squats, hinges, lunges, and calf strength",
            category = WorkoutCategory.STRENGTH,
            durationMinutes = 45,
            estimatedCalories = 330,
            defaultWorkSec = 50,
            defaultRestSec = 25,
            defaultRounds = 12,
            difficulty = "Intermediate",
        ),
        WorkoutTemplate(
            id = "tpl_evening_mobility",
            title = "Full-Body Mobility Flow",
            subtitle = "Hip openers, thoracic rotation, and decompression",
            category = WorkoutCategory.MOBILITY,
            durationMinutes = 18,
            estimatedCalories = 85,
            defaultWorkSec = 45,
            defaultRestSec = 10,
            defaultRounds = 8,
            difficulty = "Recovery",
        ),
    )
}

object DateUtils {
    private val keyFormatter: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val displayFormatter: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.US)

    private val shortMonthFormatter: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US)

    private val dayLetterFormatter: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.US)

    fun todayKey(): String = keyFormatter.format(Date())

    fun todayDisplay(): String = displayFormatter.format(Date())

    fun formatShortDate(dateKey: String): String {
        val parsed = runCatching { keyFormatter.parse(dateKey) }.getOrNull() ?: return dateKey
        return shortMonthFormatter.format(parsed)
    }

    fun isValidDateKey(dateKey: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey)) return false
        return runCatching {
            val fmt = keyFormatter.apply { isLenient = false }
            fmt.parse(dateKey) != null
        }.getOrDefault(false)
    }

    fun lastSevenDaysKeys(): List<Pair<String, String>> {
        val cal = Calendar.getInstance()
        val result = mutableListOf<Pair<String, String>>()
        for (offset in 6 downTo 0) {
            val dayCal = cal.clone() as Calendar
            dayCal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = keyFormatter.format(dayCal.time)
            val label = dayLetterFormatter.format(dayCal.time).take(1)
            result.add(key to label)
        }
        return result
    }

    fun computeStreakDays(completedDates: Set<String>): Int {
        if (completedDates.isEmpty()) return 0
        val cal = Calendar.getInstance()
        val today = keyFormatter.format(cal.time)
        if (!completedDates.contains(today)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterday = keyFormatter.format(cal.time)
            if (!completedDates.contains(yesterday)) return 0
        }
        var streak = 0
        while (true) {
            val key = keyFormatter.format(cal.time)
            if (completedDates.contains(key)) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    fun estimateCalories(category: WorkoutCategory, durationMinutes: Int): Int =
        (category.estimatedCalPerMin * durationMinutes).coerceIn(0, 10000)

    fun calculateCaloriesFromMacros(proteinG: Int, carbsG: Int, fatG: Int): Int =
        (proteinG * 4 + carbsG * 4 + fatG * 9).coerceIn(0, 5000)

    fun formatDurationMinutes(totalMinutes: Long): String {
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours == 0L -> "${mins}m"
            mins == 0L -> "${hours}h"
            else -> "${hours}h ${mins}m"
        }
    }

    fun formatTimer(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun roundOneDecimal(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
