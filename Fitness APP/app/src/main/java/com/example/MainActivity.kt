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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.FitnessRepository
import com.example.data.FoodDatabaseItem
import com.example.data.MealLog
import com.example.data.MealType
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.WorkoutTemplate
import com.example.ui.FitnessViewModel
import com.example.ui.UiState
import com.example.ui.components.LogMealSheet
import com.example.ui.components.LogWeightDialog
import com.example.ui.components.LogWorkoutSheet
import com.example.ui.components.MealDetailSheet
import com.example.ui.components.WorkoutDetailSheet
import com.example.ui.screens.CaloriesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WorkoutTimerScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.theme.PulseFitTheme
import com.example.ui.theme.PulseFitThemeExtras
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    TODAY(R.string.nav_today, Icons.Rounded.Home, Icons.Outlined.Home, "nav_today"),
    CALORIES(R.string.nav_calories, Icons.Rounded.Restaurant, Icons.Outlined.Restaurant, "nav_calories"),
    WORKOUTS(R.string.nav_workouts, Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_workouts"),
    PROGRESS(R.string.nav_progress, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_progress"),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themeMode by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM) }
            PulseFitTheme(themeMode = themeMode) {
                PulseFitRoot(
                    themeMode = themeMode,
                    onThemeModeChange = { themeMode = it },
                )
            }
        }
    }
}

@Composable
private fun PulseFitRoot(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Athlete",
                userEmail = user.email,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FitnessViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FitnessViewModel(
                    repository = FitnessRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val mealsState by viewModel.mealsState.collectAsStateWithLifecycle()
    val hydrationState by viewModel.hydrationState.collectAsStateWithLifecycle()
    val bodyMetricsState by viewModel.bodyMetricsState.collectAsStateWithLifecycle()

    val workouts = (workoutsState as? UiState.Success)?.data ?: emptyList()
    val meals = (mealsState as? UiState.Success)?.data ?: emptyList()
    val profileData = (profileState as? UiState.Success)?.data ?: UserProfile()
    val latestMetricWeightKg = (bodyMetricsState as? UiState.Success)?.data?.firstOrNull()?.weightKg
    val summary = remember(workouts, meals) { viewModel.computeSummary(workouts, meals) }
    val maintenance = remember(profileData, latestMetricWeightKg) {
        viewModel.computeMaintenance(profileData, latestMetricWeightKg)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
    var showTimer by remember { mutableStateOf(false) }
    var timerTemplate by remember { mutableStateOf<WorkoutTemplate?>(null) }
    var showLogWorkoutSheet by remember { mutableStateOf(false) }
    var editingWorkout by remember { mutableStateOf<WorkoutLog?>(null) }
    var selectedWorkout by remember { mutableStateOf<WorkoutLog?>(null) }
    var showLogMealSheet by remember { mutableStateOf(false) }
    var editingMeal by remember { mutableStateOf<MealLog?>(null) }
    var selectedFoodItem by remember { mutableStateOf<FoodDatabaseItem?>(null) }
    var defaultMealType by remember { mutableStateOf(MealType.LUNCH) }
    var selectedMeal by remember { mutableStateOf<MealLog?>(null) }
    var showLogWeightDialog by remember { mutableStateOf(false) }

    if (currentTab != AppTab.TODAY && !showTimer) {
        BackHandler { currentTab = AppTab.TODAY }
    }

    if (showTimer) {
        WorkoutTimerScreen(
            template = timerTemplate,
            onBack = {
                showTimer = false
                timerTemplate = null
            },
            onFinishAndLog = { title, category, durationMinutes, caloriesBurned ->
                viewModel.addWorkout(
                    title = title,
                    category = category,
                    durationMinutes = durationMinutes,
                    caloriesBurned = caloriesBurned,
                    onComplete = {
                        showTimer = false
                        timerTemplate = null
                    },
                )
            },
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                when (currentTab) {
                    AppTab.TODAY, AppTab.WORKOUTS -> FloatingActionButton(
                        onClick = {
                            editingWorkout = null
                            showLogWorkoutSheet = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = PulseFitThemeExtras.colors.volt,
                        contentColor = PulseFitThemeExtras.colors.onVolt,
                        modifier = Modifier.testTag("add_workout_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_workout),
                        )
                    }
                    AppTab.CALORIES -> FloatingActionButton(
                        onClick = {
                            editingMeal = null
                            selectedFoodItem = null
                            defaultMealType = MealType.LUNCH
                            showLogMealSheet = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = PulseFitThemeExtras.colors.volt,
                        contentColor = PulseFitThemeExtras.colors.onVolt,
                        modifier = Modifier.testTag("add_meal_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_meal),
                        )
                    }
                    else -> Unit
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        AppTab.TODAY -> TodayScreen(
                            profileState = profileState,
                            workoutsState = workoutsState,
                            hydrationState = hydrationState,
                            summary = summary,
                            maintenanceCalories = maintenance?.maintenanceCalories,
                            onStartTemplate = { template ->
                                timerTemplate = template
                                showTimer = true
                            },
                            onOpenQuickTimer = {
                                timerTemplate = null
                                showTimer = true
                            },
                            onLogWorkoutClick = {
                                editingWorkout = null
                                showLogWorkoutSheet = true
                            },
                            onOpenCalories = { currentTab = AppTab.CALORIES },
                            onAdjustHydration = { delta, current, goal ->
                                viewModel.adjustHydration(delta, current, goal)
                            },
                            onWorkoutClick = { workout -> selectedWorkout = workout },
                            onSeeAllWorkouts = { currentTab = AppTab.WORKOUTS },
                            onOpenProfile = { currentTab = AppTab.PROFILE },
                        )

                        AppTab.CALORIES -> CaloriesScreen(
                            profileState = profileState,
                            mealsState = mealsState,
                            summary = summary,
                            maintenance = maintenance,
                            onAddMealClick = { mealType ->
                                editingMeal = null
                                selectedFoodItem = null
                                defaultMealType = mealType
                                showLogMealSheet = true
                            },
                            onQuickAddFood = { food ->
                                editingMeal = null
                                selectedFoodItem = food
                                defaultMealType = food.defaultMealType
                                showLogMealSheet = true
                            },
                            onMealClick = { meal -> selectedMeal = meal },
                            onOpenProfile = { currentTab = AppTab.PROFILE },
                        )

                        AppTab.WORKOUTS -> WorkoutsScreen(
                            workoutsState = workoutsState,
                            onStartTemplate = { template ->
                                timerTemplate = template
                                showTimer = true
                            },
                            onOpenQuickTimer = {
                                timerTemplate = null
                                showTimer = true
                            },
                            onWorkoutClick = { workout -> selectedWorkout = workout },
                        )

                        AppTab.PROGRESS -> ProgressScreen(
                            profileState = profileState,
                            bodyMetricsState = bodyMetricsState,
                            summary = summary,
                            onAddWeightClick = { showLogWeightDialog = true },
                            onDeleteWeight = { metricId -> viewModel.deleteBodyMetric(metricId) },
                        )

                        AppTab.PROFILE -> ProfileScreen(
                            email = userEmail,
                            profileState = profileState,
                            latestMetricWeightKg = latestMetricWeightKg,
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            onSaveGoals = { draft ->
                                viewModel.saveProfileGoals(
                                    displayName = draft.displayName,
                                    dailyMinutesGoal = draft.dailyMinutesGoal,
                                    dailyCaloriesGoal = draft.dailyCaloriesGoal,
                                    dailyCalorieIntakeGoal = draft.dailyCalorieIntakeGoal,
                                    dailyWaterGoalMl = draft.dailyWaterGoalMl,
                                    weeklyWorkoutsGoal = draft.weeklyWorkoutsGoal,
                                    weightUnit = draft.weightUnit,
                                    ageYears = draft.ageYears,
                                    biologicalSex = draft.biologicalSex,
                                    heightCm = draft.heightCm,
                                    bodyWeightKg = draft.bodyWeightKg,
                                    activityLevel = draft.activityLevel,
                                    goalType = draft.goalType,
                                )
                            },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showLogWorkoutSheet) {
        LogWorkoutSheet(
            existingWorkout = editingWorkout,
            onDismiss = {
                showLogWorkoutSheet = false
                editingWorkout = null
            },
            onSave = { title, category, mins, cals, dateKey, sets, reps, dist, notes ->
                val target = editingWorkout
                if (target == null) {
                    viewModel.addWorkout(
                        title = title,
                        category = category,
                        durationMinutes = mins,
                        caloriesBurned = cals,
                        completedDate = dateKey,
                        setsCount = sets,
                        repsCount = reps,
                        distanceKm = dist,
                        notes = notes,
                        onComplete = { showLogWorkoutSheet = false },
                    )
                } else {
                    viewModel.updateWorkout(
                        workoutId = target.id,
                        title = title,
                        category = category,
                        durationMinutes = mins,
                        caloriesBurned = cals,
                        completedDate = dateKey,
                        setsCount = sets,
                        repsCount = reps,
                        distanceKm = dist,
                        notes = notes,
                        onComplete = {
                            showLogWorkoutSheet = false
                            editingWorkout = null
                        },
                    )
                }
            },
        )
    }

    selectedWorkout?.let { workout ->
        WorkoutDetailSheet(
            workout = workout,
            onDismiss = { selectedWorkout = null },
            onEdit = {
                selectedWorkout = null
                editingWorkout = workout
                showLogWorkoutSheet = true
            },
            onDelete = {
                viewModel.deleteWorkout(workout.id) {
                    selectedWorkout = null
                }
            },
        )
    }

    if (showLogMealSheet) {
        LogMealSheet(
            existingMeal = editingMeal,
            initialFoodItem = selectedFoodItem,
            defaultMealType = defaultMealType,
            onDismiss = {
                showLogMealSheet = false
                editingMeal = null
                selectedFoodItem = null
            },
            onSave = { draft ->
                val target = editingMeal
                if (target == null) {
                    viewModel.addMeal(
                        name = draft.name,
                        mealType = draft.mealType,
                        calories = draft.calories,
                        loggedDate = draft.loggedDate,
                        proteinG = draft.proteinG,
                        carbsG = draft.carbsG,
                        fatG = draft.fatG,
                        fiberG = draft.fiberG,
                        sugarG = draft.sugarG,
                        sodiumMg = draft.sodiumMg,
                        potassiumMg = draft.potassiumMg,
                        calciumMg = draft.calciumMg,
                        ironMg = draft.ironMg,
                        vitaminCMg = draft.vitaminCMg,
                        vitaminDMcg = draft.vitaminDMcg,
                        quantityGrams = draft.quantityGrams,
                        quantityLabel = draft.quantityLabel,
                        servings = draft.servings,
                        nutrientHighlights = draft.nutrientHighlights,
                        notes = draft.notes,
                        onComplete = {
                            showLogMealSheet = false
                            selectedFoodItem = null
                        },
                    )
                } else {
                    viewModel.updateMeal(
                        mealId = target.id,
                        name = draft.name,
                        mealType = draft.mealType,
                        calories = draft.calories,
                        loggedDate = draft.loggedDate,
                        proteinG = draft.proteinG,
                        carbsG = draft.carbsG,
                        fatG = draft.fatG,
                        fiberG = draft.fiberG,
                        sugarG = draft.sugarG,
                        sodiumMg = draft.sodiumMg,
                        potassiumMg = draft.potassiumMg,
                        calciumMg = draft.calciumMg,
                        ironMg = draft.ironMg,
                        vitaminCMg = draft.vitaminCMg,
                        vitaminDMcg = draft.vitaminDMcg,
                        quantityGrams = draft.quantityGrams,
                        quantityLabel = draft.quantityLabel,
                        servings = draft.servings,
                        nutrientHighlights = draft.nutrientHighlights,
                        notes = draft.notes,
                        onComplete = {
                            showLogMealSheet = false
                            editingMeal = null
                        },
                    )
                }
            },
        )
    }

    selectedMeal?.let { meal ->
        MealDetailSheet(
            meal = meal,
            onDismiss = { selectedMeal = null },
            onEdit = {
                selectedMeal = null
                editingMeal = meal
                selectedFoodItem = null
                showLogMealSheet = true
            },
            onDelete = {
                viewModel.deleteMeal(meal.id) {
                    selectedMeal = null
                }
            },
        )
    }

    if (showLogWeightDialog) {
        val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
        val latestWeight = (bodyMetricsState as? UiState.Success)?.data?.firstOrNull()?.weightKg
        LogWeightDialog(
            unit = profile.resolvedWeightUnit,
            suggestedKg = latestWeight,
            onDismiss = { showLogWeightDialog = false },
            onSave = { weightKg, note ->
                viewModel.addBodyMetric(
                    weightKg = weightKg,
                    note = note,
                    onComplete = { showLogWeightDialog = false },
                )
            },
        )
    }
}
