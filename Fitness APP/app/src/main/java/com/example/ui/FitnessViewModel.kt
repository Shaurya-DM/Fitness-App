package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLevel
import com.example.data.BiologicalSex
import com.example.data.BodyMetric
import com.example.data.CalorieGoalType
import com.example.data.DailyChartPoint
import com.example.data.DateUtils
import com.example.data.FitnessRepository
import com.example.data.HydrationLog
import com.example.data.MaintenanceResult
import com.example.data.MealLog
import com.example.data.MealType
import com.example.data.NutritionCalculator
import com.example.data.UserProfile
import com.example.data.WeightUnit
import com.example.data.WorkoutCategory
import com.example.data.WorkoutLog
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardSummary(
    val todayKey: String,
    val todayMinutes: Int,
    val todayCaloriesBurned: Int,
    val todayCaloriesEaten: Int,
    val netCaloriesToday: Int,
    val todayProteinG: Int,
    val todayCarbsG: Int,
    val todayFatG: Int,
    val todayFiberG: Double,
    val todaySugarG: Double,
    val todaySodiumMg: Int,
    val todayPotassiumMg: Int,
    val todayCalciumMg: Int,
    val todayIronMg: Double,
    val todayVitaminCMg: Double,
    val todayVitaminDMcg: Double,
    val nutrientsPresentToday: List<String>,
    val todayWorkoutsCount: Int,
    val todayMealsCount: Int,
    val streakDays: Int,
    val weeklyWorkoutsCount: Int,
    val weeklyAvgEaten: Int,
    val weeklyAvgBurned: Int,
    val totalWorkoutsCount: Int,
    val totalMinutes: Long,
    val totalCaloriesBurned: Long,
    val favoriteCategory: WorkoutCategory?,
    val weeklyPoints: List<DailyChartPoint>,
    val categoryTotals: Map<WorkoutCategory, Int>,
)

class FitnessViewModel(
    private val repository: FitnessRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
) : ViewModel() {

    private val todayKey: String = DateUtils.todayKey()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(
                profile ?: UserProfile(displayName = initialDisplayName.ifBlank { "Athlete" })
            )
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val workoutsState: StateFlow<UiState<List<WorkoutLog>>> = repository.observeWorkouts(currentUserId)
        .map<List<WorkoutLog>, UiState<List<WorkoutLog>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing workouts", root)
            emit(UiState.Error(root.message ?: "Failed to load workouts"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val mealsState: StateFlow<UiState<List<MealLog>>> = repository.observeMeals(currentUserId)
        .map<List<MealLog>, UiState<List<MealLog>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing meals", root)
            emit(UiState.Error(root.message ?: "Failed to load meals"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val hydrationState: StateFlow<UiState<HydrationLog>> = repository.observeTodayHydration(currentUserId, todayKey)
        .map<HydrationLog?, UiState<HydrationLog>> { log ->
            val goal = (profileState.value as? UiState.Success)?.data?.dailyWaterGoalMl ?: 2500L
            UiState.Success(log ?: HydrationLog(date = todayKey, amountMl = 0L, goalMl = goal))
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing hydration", root)
            emit(UiState.Error(root.message ?: "Failed to load hydration"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val bodyMetricsState: StateFlow<UiState<List<BodyMetric>>> = repository.observeBodyMetrics(currentUserId)
        .map<List<BodyMetric>, UiState<List<BodyMetric>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing body metrics", root)
            emit(UiState.Error(root.message ?: "Failed to load body metrics"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, initialDisplayName)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    fun computeMaintenance(profile: UserProfile, latestMetricWeightKg: Double?): MaintenanceResult? {
        val age = profile.ageYears?.toInt() ?: return null
        val heightCm = profile.heightCm ?: return null
        val weightKg = profile.bodyWeightKg ?: latestMetricWeightKg ?: return null
        return NutritionCalculator.calculateMaintenance(
            weightKg = weightKg,
            heightCm = heightCm,
            ageYears = age,
            sex = profile.resolvedSex,
            activityLevel = profile.resolvedActivityLevel,
            goalType = profile.resolvedGoalType,
        )
    }

    fun computeSummary(workouts: List<WorkoutLog>, meals: List<MealLog>): DashboardSummary {
        val todayWorkouts = workouts.filter { it.completedDate == todayKey }
        val todayMeals = meals.filter { it.loggedDate == todayKey }
        val todayMinutes = todayWorkouts.sumOf { it.durationMinutes.toInt() }
        val todayCaloriesBurned = todayWorkouts.sumOf { it.caloriesBurned.toInt() }
        val todayCaloriesEaten = todayMeals.sumOf { it.calories.toInt() }
        val todayProteinG = todayMeals.sumOf { it.proteinG?.toInt() ?: 0 }
        val todayCarbsG = todayMeals.sumOf { it.carbsG?.toInt() ?: 0 }
        val todayFatG = todayMeals.sumOf { it.fatG?.toInt() ?: 0 }
        val todayFiberG = DateUtils.roundOneDecimal(todayMeals.sumOf { it.fiberG ?: 0.0 })
        val todaySugarG = DateUtils.roundOneDecimal(todayMeals.sumOf { it.sugarG ?: 0.0 })
        val todaySodiumMg = todayMeals.sumOf { it.sodiumMg?.toInt() ?: 0 }
        val todayPotassiumMg = todayMeals.sumOf { it.potassiumMg?.toInt() ?: 0 }
        val todayCalciumMg = todayMeals.sumOf { it.calciumMg?.toInt() ?: 0 }
        val todayIronMg = DateUtils.roundOneDecimal(todayMeals.sumOf { it.ironMg ?: 0.0 })
        val todayVitaminCMg = DateUtils.roundOneDecimal(todayMeals.sumOf { it.vitaminCMg ?: 0.0 })
        val todayVitaminDMcg = DateUtils.roundOneDecimal(todayMeals.sumOf { it.vitaminDMcg ?: 0.0 })
        val nutrientsPresentToday = todayMeals
            .flatMap { it.nutrientHighlights }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        val sevenDays = DateUtils.lastSevenDaysKeys()
        val weekKeys = sevenDays.map { it.first }.toSet()
        val weeklyLogs = workouts.filter { it.completedDate in weekKeys }

        val byDateMinutes = workouts.groupBy { it.completedDate }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes.toInt() } }
        val byDateBurned = workouts.groupBy { it.completedDate }
            .mapValues { (_, list) -> list.sumOf { it.caloriesBurned.toInt() } }
        val byDateEaten = meals.groupBy { it.loggedDate }
            .mapValues { (_, list) -> list.sumOf { it.calories.toInt() } }

        val weeklyPoints = sevenDays.map { (dateKey, label) ->
            DailyChartPoint(
                dateKey = dateKey,
                dayLabel = label,
                minutes = byDateMinutes[dateKey] ?: 0,
                caloriesBurned = byDateBurned[dateKey] ?: 0,
                caloriesEaten = byDateEaten[dateKey] ?: 0,
                isToday = dateKey == todayKey,
            )
        }

        val activeMealDays = weeklyPoints.count { it.caloriesEaten > 0 }.coerceAtLeast(1)
        val activeBurnDays = weeklyPoints.count { it.caloriesBurned > 0 }.coerceAtLeast(1)
        val weeklyAvgEaten = weeklyPoints.sumOf { it.caloriesEaten } / activeMealDays
        val weeklyAvgBurned = weeklyPoints.sumOf { it.caloriesBurned } / activeBurnDays

        val completedDates = workouts.map { it.completedDate }.toSet()
        val categoryTotals = workouts.groupBy { it.resolvedCategory }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes.toInt() } }
        val favoriteCategory = categoryTotals.maxByOrNull { it.value }?.key

        return DashboardSummary(
            todayKey = todayKey,
            todayMinutes = todayMinutes,
            todayCaloriesBurned = todayCaloriesBurned,
            todayCaloriesEaten = todayCaloriesEaten,
            netCaloriesToday = todayCaloriesEaten - todayCaloriesBurned,
            todayProteinG = todayProteinG,
            todayCarbsG = todayCarbsG,
            todayFatG = todayFatG,
            todayFiberG = todayFiberG,
            todaySugarG = todaySugarG,
            todaySodiumMg = todaySodiumMg,
            todayPotassiumMg = todayPotassiumMg,
            todayCalciumMg = todayCalciumMg,
            todayIronMg = todayIronMg,
            todayVitaminCMg = todayVitaminCMg,
            todayVitaminDMcg = todayVitaminDMcg,
            nutrientsPresentToday = nutrientsPresentToday,
            todayWorkoutsCount = todayWorkouts.size,
            todayMealsCount = todayMeals.size,
            streakDays = DateUtils.computeStreakDays(completedDates),
            weeklyWorkoutsCount = weeklyLogs.size,
            weeklyAvgEaten = weeklyAvgEaten,
            weeklyAvgBurned = weeklyAvgBurned,
            totalWorkoutsCount = workouts.size,
            totalMinutes = workouts.sumOf { it.durationMinutes },
            totalCaloriesBurned = workouts.sumOf { it.caloriesBurned },
            favoriteCategory = favoriteCategory,
            weeklyPoints = weeklyPoints,
            categoryTotals = categoryTotals,
        )
    }

    fun adjustHydration(deltaMl: Int, currentAmountMl: Long, goalMl: Long) {
        val target = (currentAmountMl + deltaMl).coerceIn(0L, 15000L).toInt()
        viewModelScope.launch {
            repository.setHydrationAmount(
                userId = currentUserId,
                dateKey = todayKey,
                newAmountMl = target,
                goalMl = goalMl.coerceIn(250L, 10000L).toInt(),
            ).onFailure { error ->
                _events.emit(error.localizedMessage ?: "Couldn't update hydration.")
            }
        }
    }

    fun addWorkout(
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        completedDate: String = todayKey,
        setsCount: Int? = null,
        repsCount: Int? = null,
        distanceKm: Double? = null,
        notes: String? = null,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.addWorkout(
                userId = currentUserId,
                title = title,
                category = category,
                durationMinutes = durationMinutes,
                caloriesBurned = caloriesBurned,
                completedDate = completedDate,
                setsCount = setsCount,
                repsCount = repsCount,
                distanceKm = distanceKm,
                notes = notes,
            ).onSuccess {
                _events.emit("Workout logged: $title ($caloriesBurned kcal burned)")
                onComplete()
            }.onFailure { error ->
                _events.emit(error.localizedMessage ?: "Couldn't save workout.")
            }
        }
    }

    fun updateWorkout(
        workoutId: String,
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        completedDate: String,
        setsCount: Int? = null,
        repsCount: Int? = null,
        distanceKm: Double? = null,
        notes: String? = null,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateWorkout(
                userId = currentUserId,
                workoutId = workoutId,
                title = title,
                category = category,
                durationMinutes = durationMinutes,
                caloriesBurned = caloriesBurned,
                completedDate = completedDate,
                setsCount = setsCount,
                repsCount = repsCount,
                distanceKm = distanceKm,
                notes = notes,
            ).onSuccess {
                _events.emit("Workout updated")
                onComplete()
            }.onFailure { error ->
                _events.emit(error.localizedMessage ?: "Couldn't update workout.")
            }
        }
    }

    fun deleteWorkout(workoutId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteWorkout(currentUserId, workoutId)
                .onSuccess {
                    _events.emit("Workout removed")
                    onComplete()
                }
                .onFailure { error ->
                    _events.emit(error.localizedMessage ?: "Couldn't delete workout.")
                }
        }
    }

    fun addMeal(
        name: String,
        mealType: MealType,
        calories: Int,
        loggedDate: String = todayKey,
        proteinG: Int? = null,
        carbsG: Int? = null,
        fatG: Int? = null,
        fiberG: Double? = null,
        sugarG: Double? = null,
        sodiumMg: Int? = null,
        potassiumMg: Int? = null,
        calciumMg: Int? = null,
        ironMg: Double? = null,
        vitaminCMg: Double? = null,
        vitaminDMcg: Double? = null,
        quantityGrams: Double? = null,
        quantityLabel: String? = null,
        servings: Double? = null,
        nutrientHighlights: List<String> = emptyList(),
        notes: String? = null,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.addMeal(
                userId = currentUserId,
                name = name,
                mealType = mealType,
                calories = calories,
                loggedDate = loggedDate,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                fiberG = fiberG,
                sugarG = sugarG,
                sodiumMg = sodiumMg,
                potassiumMg = potassiumMg,
                calciumMg = calciumMg,
                ironMg = ironMg,
                vitaminCMg = vitaminCMg,
                vitaminDMcg = vitaminDMcg,
                quantityGrams = quantityGrams,
                quantityLabel = quantityLabel,
                servings = servings,
                nutrientHighlights = nutrientHighlights,
                notes = notes,
            ).onSuccess {
                _events.emit("Meal logged: $name (+$calories kcal)")
                onComplete()
            }.onFailure { error ->
                _events.emit(error.localizedMessage ?: "Couldn't save meal.")
            }
        }
    }

    fun updateMeal(
        mealId: String,
        name: String,
        mealType: MealType,
        calories: Int,
        loggedDate: String,
        proteinG: Int? = null,
        carbsG: Int? = null,
        fatG: Int? = null,
        fiberG: Double? = null,
        sugarG: Double? = null,
        sodiumMg: Int? = null,
        potassiumMg: Int? = null,
        calciumMg: Int? = null,
        ironMg: Double? = null,
        vitaminCMg: Double? = null,
        vitaminDMcg: Double? = null,
        quantityGrams: Double? = null,
        quantityLabel: String? = null,
        servings: Double? = null,
        nutrientHighlights: List<String> = emptyList(),
        notes: String? = null,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateMeal(
                userId = currentUserId,
                mealId = mealId,
                name = name,
                mealType = mealType,
                calories = calories,
                loggedDate = loggedDate,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                fiberG = fiberG,
                sugarG = sugarG,
                sodiumMg = sodiumMg,
                potassiumMg = potassiumMg,
                calciumMg = calciumMg,
                ironMg = ironMg,
                vitaminCMg = vitaminCMg,
                vitaminDMcg = vitaminDMcg,
                quantityGrams = quantityGrams,
                quantityLabel = quantityLabel,
                servings = servings,
                nutrientHighlights = nutrientHighlights,
                notes = notes,
            ).onSuccess {
                _events.emit("Meal updated")
                onComplete()
            }.onFailure { error ->
                _events.emit(error.localizedMessage ?: "Couldn't update meal.")
            }
        }
    }

    fun deleteMeal(mealId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteMeal(currentUserId, mealId)
                .onSuccess {
                    _events.emit("Meal removed")
                    onComplete()
                }
                .onFailure { error ->
                    _events.emit(error.localizedMessage ?: "Couldn't delete meal.")
                }
        }
    }

    fun addBodyMetric(
        weightKg: Double,
        recordedDate: String = todayKey,
        note: String? = null,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.addBodyMetric(
                userId = currentUserId,
                weightKg = weightKg,
                recordedDate = recordedDate,
                note = note,
            ).onSuccess {
                _events.emit("Weight check-in saved")
                onComplete()
            }.onFailure { error ->
                _events.emit(error.localizedMessage ?: "Couldn't save weight entry.")
            }
        }
    }

    fun deleteBodyMetric(metricId: String) {
        viewModelScope.launch {
            repository.deleteBodyMetric(currentUserId, metricId)
                .onSuccess { _events.emit("Entry removed") }
                .onFailure { error ->
                    _events.emit(error.localizedMessage ?: "Couldn't delete entry.")
                }
        }
    }

    fun saveProfileGoals(
        displayName: String,
        dailyMinutesGoal: Int,
        dailyCaloriesGoal: Int,
        dailyCalorieIntakeGoal: Int,
        dailyWaterGoalMl: Int,
        weeklyWorkoutsGoal: Int,
        weightUnit: WeightUnit,
        ageYears: Int? = null,
        biologicalSex: BiologicalSex? = null,
        heightCm: Double? = null,
        bodyWeightKg: Double? = null,
        activityLevel: ActivityLevel? = null,
        goalType: CalorieGoalType? = null,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateProfileGoals(
                userId = currentUserId,
                displayName = displayName,
                dailyMinutesGoal = dailyMinutesGoal,
                dailyCaloriesGoal = dailyCaloriesGoal,
                dailyCalorieIntakeGoal = dailyCalorieIntakeGoal,
                dailyWaterGoalMl = dailyWaterGoalMl,
                weeklyWorkoutsGoal = weeklyWorkoutsGoal,
                weightUnit = weightUnit,
                ageYears = ageYears,
                biologicalSex = biologicalSex,
                heightCm = heightCm,
                bodyWeightKg = bodyWeightKg,
                activityLevel = activityLevel,
                goalType = goalType,
            ).onSuccess {
                _events.emit("Goals & maintenance saved")
                onComplete()
            }.onFailure { error ->
                _events.emit(error.localizedMessage ?: "Couldn't save goals.")
            }
        }
    }

    private companion object {
        const val TAG = "FitnessVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
