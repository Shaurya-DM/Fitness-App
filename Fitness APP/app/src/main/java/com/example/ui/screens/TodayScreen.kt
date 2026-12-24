package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CuratedTemplates
import com.example.data.DateUtils
import com.example.data.HydrationLog
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.WorkoutTemplate
import com.example.ui.DashboardSummary
import com.example.ui.UiState
import com.example.ui.components.ActivityRingsHeroCard
import com.example.ui.components.CalorieBalanceCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.HydrationProgressBar
import com.example.ui.components.StatKpiCard
import com.example.ui.components.WorkoutLogRow
import com.example.ui.theme.PulseFitThemeExtras
import java.util.Locale

@Composable
fun TodayScreen(
    profileState: UiState<UserProfile>,
    workoutsState: UiState<List<WorkoutLog>>,
    hydrationState: UiState<HydrationLog>,
    summary: DashboardSummary,
    maintenanceCalories: Int? = null,
    onStartTemplate: (WorkoutTemplate) -> Unit,
    onOpenQuickTimer: () -> Unit,
    onLogWorkoutClick: () -> Unit,
    onOpenCalories: () -> Unit,
    onAdjustHydration: (Int, Long, Long) -> Unit,
    onWorkoutClick: (WorkoutLog) -> Unit,
    onSeeAllWorkouts: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val hydration = (hydrationState as? UiState.Success)?.data ?: HydrationLog(
        date = summary.todayKey,
        amountMl = 0L,
        goalMl = profile.dailyWaterGoalMl,
    )
    val spotlightTemplate = CuratedTemplates.all.first()
    val displayName = profile.displayName.substringBefore(" ").ifBlank { "Athlete" }
    val avatarInitial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "A"

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = DateUtils.todayDisplay().uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Hey, $displayName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("today_avatar_button"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = avatarInitial,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }

            // Activity Rings Hero
            item {
                ActivityRingsHeroCard(
                    todayMinutes = summary.todayMinutes,
                    minutesGoal = profile.dailyMinutesGoal.toInt(),
                    todayCalories = summary.todayCaloriesBurned,
                    caloriesGoal = profile.dailyCaloriesGoal.toInt(),
                    hydrationMl = hydration.amountMl.toInt(),
                    hydrationGoalMl = profile.dailyWaterGoalMl.toInt(),
                )
            }

            // Live Calorie Balance Card (Eaten - Burned = Net)
            item {
                CalorieBalanceCard(
                    caloriesEaten = summary.todayCaloriesEaten,
                    caloriesBurned = summary.todayCaloriesBurned,
                    dailyBudget = profile.dailyCalorieIntakeGoal.toInt(),
                    maintenanceCalories = maintenanceCalories,
                    onClick = onOpenCalories,
                )
            }

            // Quick Metrics Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatKpiCard(
                        label = "Active Streak",
                        value = if (summary.streakDays == 1) "1 day" else "${summary.streakDays} days",
                        icon = Icons.Rounded.LocalFireDepartment,
                        tint = extras.coral,
                        containerColor = extras.coralContainer,
                        modifier = Modifier.weight(1f),
                    )
                    StatKpiCard(
                        label = "This Week",
                        value = "${summary.weeklyWorkoutsCount} / ${profile.weeklyWorkoutsGoal}",
                        icon = Icons.Rounded.FitnessCenter,
                        tint = extras.emerald,
                        containerColor = extras.emeraldContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Featured Session Hero Banner
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = extras.heroDarkSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onStartTemplate(spotlightTemplate) }
                        .testTag("spotlight_workout_card"),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_workout_hero),
                            contentDescription = stringResource(R.string.cd_workout_hero),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.88f),
                                        0.62f to Color.Black.copy(alpha = 0.62f),
                                        1.0f to Color.Black.copy(alpha = 0.18f),
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = extras.volt,
                            ) {
                                Text(
                                    text = "TODAY'S FOCUS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.onVolt,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = spotlightTemplate.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = "${spotlightTemplate.durationMinutes} min • ~${spotlightTemplate.estimatedCalories} kcal • ${spotlightTemplate.difficulty}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onStartTemplate(spotlightTemplate) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = extras.volt,
                                            contentColor = extras.onVolt,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("start_spotlight_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Start", style = MaterialTheme.typography.labelLarge)
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenQuickTimer,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color.White.copy(alpha = 0.16f),
                                            contentColor = Color.White,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("open_timer_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = stringResource(R.string.cd_start_timer),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Timer", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Hydration Tracker Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extras.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(extras.hydrationContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = extras.hydration,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Hydration",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${hydration.amountMl} / ${profile.dailyWaterGoalMl} ml",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = "${((hydration.amountMl * 100) / profile.dailyWaterGoalMl.coerceAtLeast(1)).coerceAtMost(999)}%",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = extras.hydration,
                            )
                        }

                        HydrationProgressBar(
                            amountMl = hydration.amountMl.toInt(),
                            goalMl = profile.dailyWaterGoalMl.toInt(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    onAdjustHydration(-250, hydration.amountMl, profile.dailyWaterGoalMl)
                                },
                                enabled = hydration.amountMl > 0,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .testTag("water_minus_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.cd_remove_water),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    onAdjustHydration(250, hydration.amountMl, profile.dailyWaterGoalMl)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = extras.hydrationContainer,
                                    contentColor = extras.hydration,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("water_add_250_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("250 ml", style = MaterialTheme.typography.labelLarge)
                            }
                            FilledTonalButton(
                                onClick = {
                                    onAdjustHydration(500, hydration.amountMl, profile.dailyWaterGoalMl)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = extras.hydration,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("water_add_500_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("500 ml", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Recent Workouts Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recent Sessions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = onSeeAllWorkouts,
                        modifier = Modifier.testTag("see_all_workouts_button"),
                    ) {
                        Text("See all")
                    }
                }
            }

            when (workoutsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.FitnessCenter,
                            title = "Couldn't load workouts",
                            subtitle = workoutsState.message,
                        )
                    }
                }
                is UiState.Success -> {
                    val recent = workoutsState.data.take(4)
                    if (recent.isEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                EmptyStatePanel(
                                    icon = Icons.Rounded.FitnessCenter,
                                    title = "No workouts logged yet",
                                    subtitle = "Tap + to log your first session or start Today's Focus above.",
                                )
                                Button(
                                    onClick = onLogWorkoutClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("empty_log_workout_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Log First Workout")
                                }
                            }
                        }
                    } else {
                        items(recent, key = { it.id }) { workout ->
                            WorkoutLogRow(
                                workout = workout,
                                onClick = { onWorkoutClick(workout) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}
