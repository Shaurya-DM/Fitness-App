package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FitnessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your fitness data.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun handleStreamError(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    // --- USER PROFILE ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(userId: String, defaultDisplayName: String): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = defaultDisplayName.trim().ifBlank { "Athlete" }.take(80)
                val payload = mapOf(
                    "displayName" to safeName,
                    "dailyMinutesGoal" to 45L,
                    "dailyCaloriesGoal" to 500L,
                    "dailyCalorieIntakeGoal" to 2000L,
                    "dailyWaterGoalMl" to 2500L,
                    "weeklyWorkoutsGoal" to 5L,
                    "weightUnit" to WeightUnit.KG.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileGoals(
        userId: String,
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
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = displayName.trim()
            require(cleanName.length in 1..80) { "Display name must be 1–80 characters." }
            require(dailyMinutesGoal in 5..600) { "Daily minutes goal must be 5–600." }
            require(dailyCaloriesGoal in 50..10000) { "Daily burn goal must be 50–10,000 kcal." }
            require(dailyCalorieIntakeGoal in 500..10000) { "Daily food budget must be 500–10,000 kcal." }
            require(dailyWaterGoalMl in 250..10000) { "Daily hydration goal must be 250–10,000 ml." }
            require(weeklyWorkoutsGoal in 1..28) { "Weekly workouts goal must be 1–28." }
            if (ageYears != null) require(ageYears in 10..120) { "Age must be 10–120 years." }
            if (heightCm != null) require(heightCm in 80.0..250.0) { "Height must be 80–250 cm." }
            if (bodyWeightKg != null) require(bodyWeightKg in 20.0..400.0) { "Weight must be 20–400 kg." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val fields = linkedMapOf<String, Any?>(
                "displayName" to cleanName,
                "dailyMinutesGoal" to dailyMinutesGoal.toLong(),
                "dailyCaloriesGoal" to dailyCaloriesGoal.toLong(),
                "dailyCalorieIntakeGoal" to dailyCalorieIntakeGoal.toLong(),
                "dailyWaterGoalMl" to dailyWaterGoalMl.toLong(),
                "weeklyWorkoutsGoal" to weeklyWorkoutsGoal.toLong(),
                "weightUnit" to weightUnit.name,
                "ageYears" to ageYears?.toLong(),
                "biologicalSex" to biologicalSex?.name,
                "heightCm" to heightCm?.let { DateUtils.roundOneDecimal(it) },
                "bodyWeightKg" to bodyWeightKg?.let { DateUtils.roundOneDecimal(it) },
                "activityLevel" to activityLevel?.name,
                "goalType" to goalType?.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as MutableMap<String, Any>

            if (snapshot.exists()) {
                docRef.update(fields).await()
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- WORKOUT LOGS ---

    fun observeWorkouts(userId: String): Flow<List<WorkoutLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/workouts"
        emitAll(
            db.collection("users").document(uid).collection("workouts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkoutLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<WorkoutLog> { it.completedDate }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addWorkout(
        userId: String,
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        completedDate: String = DateUtils.todayKey(),
        setsCount: Int? = null,
        repsCount: Int? = null,
        distanceKm: Double? = null,
        notes: String? = null,
    ): Result<String> {
        var docPath = "users/$userId/workouts"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanTitle.length in 1..100) { "Workout title must be 1–100 characters." }
            require(durationMinutes in 1..1440) { "Duration must be 1–1,440 minutes." }
            require(caloriesBurned in 0..10000) { "Calories must be 0–10,000." }
            require(DateUtils.isValidDateKey(completedDate)) { "Invalid workout date." }
            if (setsCount != null) require(setsCount in 0..200) { "Sets must be 0–200." }
            if (repsCount != null) require(repsCount in 0..5000) { "Reps must be 0–5,000." }
            if (distanceKm != null) require(distanceKm in 0.0..500.0) { "Distance must be 0–500 km." }
            if (cleanNotes != null) require(cleanNotes.length <= 500) { "Notes must be under 500 characters." }

            val docRef = db.collection("users").document(uid).collection("workouts").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "title" to cleanTitle,
                "category" to category.name,
                "durationMinutes" to durationMinutes.toLong(),
                "caloriesBurned" to caloriesBurned.toLong(),
                "completedDate" to completedDate,
                "setsCount" to setsCount?.toLong(),
                "repsCount" to repsCount?.toLong(),
                "distanceKm" to distanceKm?.let { DateUtils.roundOneDecimal(it) },
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWorkout(
        userId: String,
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
    ): Result<Unit> {
        var docPath = "users/$userId/workouts/$workoutId"
        return try {
            val uid = requireUserId(userId)
            require(workoutId.isNotBlank()) { "Workout ID is required." }
            val cleanTitle = title.trim()
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanTitle.length in 1..100) { "Workout title must be 1–100 characters." }
            require(durationMinutes in 1..1440) { "Duration must be 1–1,440 minutes." }
            require(caloriesBurned in 0..10000) { "Calories must be 0–10,000." }
            require(DateUtils.isValidDateKey(completedDate)) { "Invalid workout date." }
            if (setsCount != null) require(setsCount in 0..200) { "Sets must be 0–200." }
            if (repsCount != null) require(repsCount in 0..5000) { "Reps must be 0–5,000." }
            if (distanceKm != null) require(distanceKm in 0.0..500.0) { "Distance must be 0–500 km." }
            if (cleanNotes != null) require(cleanNotes.length <= 500) { "Notes must be under 500 characters." }

            val docRef = db.collection("users").document(uid).collection("workouts").document(workoutId)
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "title" to cleanTitle,
                "category" to category.name,
                "durationMinutes" to durationMinutes.toLong(),
                "caloriesBurned" to caloriesBurned.toLong(),
                "completedDate" to completedDate,
                "setsCount" to (setsCount?.toLong() ?: FieldValue.delete()),
                "repsCount" to (repsCount?.toLong() ?: FieldValue.delete()),
                "distanceKm" to (distanceKm?.let { DateUtils.roundOneDecimal(it) } ?: FieldValue.delete()),
                "notes" to (cleanNotes ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkout(userId: String, workoutId: String): Result<Unit> {
        var docPath = "users/$userId/workouts/$workoutId"
        return try {
            val uid = requireUserId(userId)
            require(workoutId.isNotBlank()) { "Workout ID is required." }
            val docRef = db.collection("users").document(uid).collection("workouts").document(workoutId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- DAILY HYDRATION ---

    fun observeTodayHydration(userId: String, dateKey: String = DateUtils.todayKey()): Flow<HydrationLog?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/hydration/$dateKey"
        emitAll(
            db.collection("users").document(uid)
                .collection("hydration").document(dateKey)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            HydrationLog::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun setHydrationAmount(
        userId: String,
        dateKey: String,
        newAmountMl: Int,
        goalMl: Int,
    ): Result<Unit> {
        var docPath = "users/$userId/hydration/$dateKey"
        return try {
            val uid = requireUserId(userId)
            require(DateUtils.isValidDateKey(dateKey)) { "Invalid hydration date." }
            val clampedAmount = newAmountMl.coerceIn(0, 15000)
            val clampedGoal = goalMl.coerceIn(250, 10000)

            val docRef = db.collection("users").document(uid).collection("hydration").document(dateKey)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "amountMl" to clampedAmount.toLong(),
                        "goalMl" to clampedGoal.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "date" to dateKey,
                        "amountMl" to clampedAmount.toLong(),
                        "goalMl" to clampedGoal.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- BODY METRICS ---

    fun observeBodyMetrics(userId: String): Flow<List<BodyMetric>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/bodyMetrics"
        emitAll(
            db.collection("users").document(uid).collection("bodyMetrics")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BodyMetric::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<BodyMetric> { it.recordedDate }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addBodyMetric(
        userId: String,
        weightKg: Double,
        recordedDate: String = DateUtils.todayKey(),
        note: String? = null,
    ): Result<Unit> {
        var docPath = "users/$userId/bodyMetrics"
        return try {
            val uid = requireUserId(userId)
            val rounded = DateUtils.roundOneDecimal(weightKg)
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
            require(rounded in 20.0..400.0) { "Weight must be between 20 and 400 kg." }
            require(DateUtils.isValidDateKey(recordedDate)) { "Invalid date." }
            if (cleanNote != null) require(cleanNote.length <= 200) { "Note must be under 200 characters." }

            val docRef = db.collection("users").document(uid).collection("bodyMetrics").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "weightKg" to rounded,
                "recordedDate" to recordedDate,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBodyMetric(userId: String, metricId: String): Result<Unit> {
        var docPath = "users/$userId/bodyMetrics/$metricId"
        return try {
            val uid = requireUserId(userId)
            require(metricId.isNotBlank()) { "Metric ID is required." }
            val docRef = db.collection("users").document(uid).collection("bodyMetrics").document(metricId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- MEALS / CALORIE INTAKE ---

    fun observeMeals(userId: String): Flow<List<MealLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/meals"
        emitAll(
            db.collection("users").document(uid).collection("meals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MealLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<MealLog> { it.loggedDate }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addMeal(
        userId: String,
        name: String,
        mealType: MealType,
        calories: Int,
        loggedDate: String = DateUtils.todayKey(),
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
    ): Result<String> {
        var docPath = "users/$userId/meals"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
            val cleanQtyLabel = quantityLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
            val cleanHighlights = nutrientHighlights.map { it.trim() }.filter { it.isNotEmpty() }.take(10)

            require(cleanName.length in 1..100) { "Food name must be 1–100 characters." }
            require(calories in 0..5000) { "Calories must be 0–5,000 kcal." }
            require(DateUtils.isValidDateKey(loggedDate)) { "Invalid meal date." }
            if (proteinG != null) require(proteinG in 0..500) { "Protein must be 0–500 g." }
            if (carbsG != null) require(carbsG in 0..1000) { "Carbs must be 0–1,000 g." }
            if (fatG != null) require(fatG in 0..500) { "Fat must be 0–500 g." }
            if (fiberG != null) require(fiberG in 0.0..200.0) { "Fiber must be 0–200 g." }
            if (sugarG != null) require(sugarG in 0.0..500.0) { "Sugar must be 0–500 g." }
            if (sodiumMg != null) require(sodiumMg in 0..20000) { "Sodium must be 0–20,000 mg." }
            if (potassiumMg != null) require(potassiumMg in 0..20000) { "Potassium must be 0–20,000 mg." }
            if (calciumMg != null) require(calciumMg in 0..10000) { "Calcium must be 0–10,000 mg." }
            if (ironMg != null) require(ironMg in 0.0..200.0) { "Iron must be 0–200 mg." }
            if (vitaminCMg != null) require(vitaminCMg in 0.0..5000.0) { "Vitamin C must be 0–5,000 mg." }
            if (vitaminDMcg != null) require(vitaminDMcg in 0.0..500.0) { "Vitamin D must be 0–500 mcg." }
            if (quantityGrams != null) require(quantityGrams in 1.0..5000.0) { "Quantity must be 1–5,000 g." }
            if (servings != null) require(servings in 0.1..50.0) { "Servings must be 0.1–50." }
            if (cleanNotes != null) require(cleanNotes.length <= 300) { "Notes must be under 300 characters." }

            val docRef = db.collection("users").document(uid).collection("meals").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "name" to cleanName,
                "mealType" to mealType.name,
                "calories" to calories.toLong(),
                "loggedDate" to loggedDate,
                "proteinG" to proteinG?.toLong(),
                "carbsG" to carbsG?.toLong(),
                "fatG" to fatG?.toLong(),
                "fiberG" to fiberG?.let { DateUtils.roundOneDecimal(it) },
                "sugarG" to sugarG?.let { DateUtils.roundOneDecimal(it) },
                "sodiumMg" to sodiumMg?.toLong(),
                "potassiumMg" to potassiumMg?.toLong(),
                "calciumMg" to calciumMg?.toLong(),
                "ironMg" to ironMg?.let { DateUtils.roundOneDecimal(it) },
                "vitaminCMg" to vitaminCMg?.let { DateUtils.roundOneDecimal(it) },
                "vitaminDMcg" to vitaminDMcg?.let { DateUtils.roundOneDecimal(it) },
                "quantityGrams" to quantityGrams?.let { DateUtils.roundOneDecimal(it) },
                "quantityLabel" to cleanQtyLabel,
                "servings" to servings?.let { DateUtils.roundOneDecimal(it) },
                "nutrientHighlights" to cleanHighlights.takeIf { it.isNotEmpty() },
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMeal(
        userId: String,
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
    ): Result<Unit> {
        var docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Meal ID is required." }
            val cleanName = name.trim()
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
            val cleanQtyLabel = quantityLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
            val cleanHighlights = nutrientHighlights.map { it.trim() }.filter { it.isNotEmpty() }.take(10)

            require(cleanName.length in 1..100) { "Food name must be 1–100 characters." }
            require(calories in 0..5000) { "Calories must be 0–5,000 kcal." }
            require(DateUtils.isValidDateKey(loggedDate)) { "Invalid meal date." }
            if (proteinG != null) require(proteinG in 0..500) { "Protein must be 0–500 g." }
            if (carbsG != null) require(carbsG in 0..1000) { "Carbs must be 0–1,000 g." }
            if (fatG != null) require(fatG in 0..500) { "Fat must be 0–500 g." }
            if (fiberG != null) require(fiberG in 0.0..200.0) { "Fiber must be 0–200 g." }
            if (sugarG != null) require(sugarG in 0.0..500.0) { "Sugar must be 0–500 g." }
            if (sodiumMg != null) require(sodiumMg in 0..20000) { "Sodium must be 0–20,000 mg." }
            if (potassiumMg != null) require(potassiumMg in 0..20000) { "Potassium must be 0–20,000 mg." }
            if (calciumMg != null) require(calciumMg in 0..10000) { "Calcium must be 0–10,000 mg." }
            if (ironMg != null) require(ironMg in 0.0..200.0) { "Iron must be 0–200 mg." }
            if (vitaminCMg != null) require(vitaminCMg in 0.0..5000.0) { "Vitamin C must be 0–5,000 mg." }
            if (vitaminDMcg != null) require(vitaminDMcg in 0.0..500.0) { "Vitamin D must be 0–500 mcg." }
            if (quantityGrams != null) require(quantityGrams in 1.0..5000.0) { "Quantity must be 1–5,000 g." }
            if (servings != null) require(servings in 0.1..50.0) { "Servings must be 0.1–50." }
            if (cleanNotes != null) require(cleanNotes.length <= 300) { "Notes must be under 300 characters." }

            val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "name" to cleanName,
                "mealType" to mealType.name,
                "calories" to calories.toLong(),
                "loggedDate" to loggedDate,
                "proteinG" to (proteinG?.toLong() ?: FieldValue.delete()),
                "carbsG" to (carbsG?.toLong() ?: FieldValue.delete()),
                "fatG" to (fatG?.toLong() ?: FieldValue.delete()),
                "fiberG" to (fiberG?.let { DateUtils.roundOneDecimal(it) } ?: FieldValue.delete()),
                "sugarG" to (sugarG?.let { DateUtils.roundOneDecimal(it) } ?: FieldValue.delete()),
                "sodiumMg" to (sodiumMg?.toLong() ?: FieldValue.delete()),
                "potassiumMg" to (potassiumMg?.toLong() ?: FieldValue.delete()),
                "calciumMg" to (calciumMg?.toLong() ?: FieldValue.delete()),
                "ironMg" to (ironMg?.let { DateUtils.roundOneDecimal(it) } ?: FieldValue.delete()),
                "vitaminCMg" to (vitaminCMg?.let { DateUtils.roundOneDecimal(it) } ?: FieldValue.delete()),
                "vitaminDMcg" to (vitaminDMcg?.let { DateUtils.roundOneDecimal(it) } ?: FieldValue.delete()),
                "quantityGrams" to (quantityGrams?.let { DateUtils.roundOneDecimal(it) } ?: FieldValue.delete()),
                "quantityLabel" to (cleanQtyLabel ?: FieldValue.delete()),
                "servings" to (servings?.let { DateUtils.roundOneDecimal(it) } ?: FieldValue.delete()),
                "nutrientHighlights" to (cleanHighlights.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "notes" to (cleanNotes ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMeal(userId: String, mealId: String): Result<Unit> {
        var docPath = "users/$userId/meals/$mealId"
        return try {
            val uid = requireUserId(userId)
            require(mealId.isNotBlank()) { "Meal ID is required." }
            val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
