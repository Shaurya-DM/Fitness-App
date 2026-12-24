package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityLevel
import com.example.data.BiologicalSex
import com.example.data.CalorieGoalType
import com.example.data.NutritionCalculator
import com.example.data.UserProfile
import com.example.data.WeightUnit
import com.example.ui.UiState
import com.example.ui.theme.PulseFitThemeExtras
import com.example.ui.theme.ThemeMode
import java.util.Locale

data class ProfileGoalsDraft(
    val displayName: String,
    val dailyMinutesGoal: Int,
    val dailyCaloriesGoal: Int,
    val dailyCalorieIntakeGoal: Int,
    val dailyWaterGoalMl: Int,
    val weeklyWorkoutsGoal: Int,
    val weightUnit: WeightUnit,
    val ageYears: Int?,
    val biologicalSex: BiologicalSex?,
    val heightCm: Double?,
    val bodyWeightKg: Double?,
    val activityLevel: ActivityLevel?,
    val goalType: CalorieGoalType?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    email: String?,
    profileState: UiState<UserProfile>,
    latestMetricWeightKg: Double?,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSaveGoals: (ProfileGoalsDraft) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()

    var displayName by remember { mutableStateOf(profile.displayName) }
    var minutesText by remember { mutableStateOf(profile.dailyMinutesGoal.toString()) }
    var caloriesText by remember { mutableStateOf(profile.dailyCaloriesGoal.toString()) }
    var intakeText by remember { mutableStateOf(profile.dailyCalorieIntakeGoal.toString()) }
    var waterText by remember { mutableStateOf(profile.dailyWaterGoalMl.toString()) }
    var weeklyText by remember { mutableStateOf(profile.weeklyWorkoutsGoal.toString()) }
    var weightUnit by remember { mutableStateOf(profile.resolvedWeightUnit) }

    // Body stats for Maintenance Calorie Calculator (Mifflin-St Jeor)
    var ageText by remember { mutableStateOf(profile.ageYears?.toString() ?: "") }
    var sex by remember { mutableStateOf(profile.resolvedSex) }
    var heightText by remember { mutableStateOf(profile.heightCm?.let { formatNum(it) } ?: "") }
    var bodyWeightText by remember {
        val seedKg = profile.bodyWeightKg ?: latestMetricWeightKg
        mutableStateOf(seedKg?.let { formatNum(profile.resolvedWeightUnit.fromKg(it)) } ?: "")
    }
    var activityLevel by remember { mutableStateOf(profile.resolvedActivityLevel) }
    var goalType by remember { mutableStateOf(profile.resolvedGoalType) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(
        profile.displayName,
        profile.dailyMinutesGoal,
        profile.dailyCaloriesGoal,
        profile.dailyCalorieIntakeGoal,
        profile.dailyWaterGoalMl,
        profile.weeklyWorkoutsGoal,
        profile.weightUnit,
        profile.ageYears,
        profile.biologicalSex,
        profile.heightCm,
        profile.bodyWeightKg,
        profile.activityLevel,
        profile.goalType,
        latestMetricWeightKg,
    ) {
        displayName = profile.displayName
        minutesText = profile.dailyMinutesGoal.toString()
        caloriesText = profile.dailyCaloriesGoal.toString()
        intakeText = profile.dailyCalorieIntakeGoal.toString()
        waterText = profile.dailyWaterGoalMl.toString()
        weeklyText = profile.weeklyWorkoutsGoal.toString()
        weightUnit = profile.resolvedWeightUnit
        if (profile.ageYears != null) ageText = profile.ageYears.toString()
        if (profile.biologicalSex != null) sex = profile.resolvedSex
        if (profile.heightCm != null) heightText = formatNum(profile.heightCm)
        val seedKg = profile.bodyWeightKg ?: latestMetricWeightKg
        if (seedKg != null && bodyWeightText.isBlank()) {
            bodyWeightText = formatNum(profile.resolvedWeightUnit.fromKg(seedKg))
        } else if (profile.bodyWeightKg != null) {
            bodyWeightText = formatNum(profile.resolvedWeightUnit.fromKg(profile.bodyWeightKg))
        }
        if (profile.activityLevel != null) activityLevel = profile.resolvedActivityLevel
        if (profile.goalType != null) goalType = profile.resolvedGoalType
    }

    // Live Maintenance Calculation Preview
    val parsedAge = ageText.toIntOrNull()
    val parsedHeightCm = heightText.toDoubleOrNull()
    val parsedWeightKg = bodyWeightText.toDoubleOrNull()?.let { weightUnit.toKg(it) }
    val liveMaintenance = remember(parsedAge, parsedHeightCm, parsedWeightKg, sex, activityLevel, goalType) {
        if (parsedAge != null && parsedAge in 10..120 &&
            parsedHeightCm != null && parsedHeightCm in 80.0..250.0 &&
            parsedWeightKg != null && parsedWeightKg in 20.0..400.0
        ) {
            NutritionCalculator.calculateMaintenance(
                weightKg = parsedWeightKg,
                heightCm = parsedHeightCm,
                ageYears = parsedAge,
                sex = sex,
                activityLevel = activityLevel,
                goalType = goalType,
            )
        } else {
            null
        }
    }

    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"

    fun submitSave(overrideIntake: Int? = null) {
        val cleanName = displayName.trim()
        val mins = minutesText.toIntOrNull()
        val cals = caloriesText.toIntOrNull()
        val intake = overrideIntake ?: intakeText.toIntOrNull()
        val water = waterText.toIntOrNull()
        val weekly = weeklyText.toIntOrNull()

        val validAge = if (ageText.isBlank()) null else ageText.toIntOrNull()
        val validHeight = if (heightText.isBlank()) null else heightText.toDoubleOrNull()
        val validWeightKg = if (bodyWeightText.isBlank()) null else bodyWeightText.toDoubleOrNull()?.let { weightUnit.toKg(it) }

        when {
            cleanName.isEmpty() -> errorText = "Enter a display name."
            mins == null || mins !in 5..600 -> errorText = "Minutes goal must be 5–600."
            cals == null || cals !in 50..10000 -> errorText = "Burn goal must be 50–10,000 kcal."
            intake == null || intake !in 500..10000 -> errorText = "Food budget must be 500–10,000 kcal."
            water == null || water !in 250..10000 -> errorText = "Water goal must be 250–10,000 ml."
            weekly == null || weekly !in 1..28 -> errorText = "Weekly workouts must be 1–28."
            validAge != null && validAge !in 10..120 -> errorText = "Age must be 10–120 years."
            validHeight != null && validHeight !in 80.0..250.0 -> errorText = "Height must be 80–250 cm."
            validWeightKg != null && validWeightKg !in 20.0..400.0 -> errorText = "Weight must be 20–400 kg."
            else -> {
                errorText = null
                onSaveGoals(
                    ProfileGoalsDraft(
                        displayName = cleanName,
                        dailyMinutesGoal = mins,
                        dailyCaloriesGoal = cals,
                        dailyCalorieIntakeGoal = intake,
                        dailyWaterGoalMl = water,
                        weeklyWorkoutsGoal = weekly,
                        weightUnit = weightUnit,
                        ageYears = validAge,
                        biologicalSex = if (validAge != null || validHeight != null || validWeightKg != null) sex else null,
                        heightCm = validHeight,
                        bodyWeightKg = validWeightKg,
                        activityLevel = if (validAge != null || validHeight != null || validWeightKg != null) activityLevel else null,
                        goalType = if (validAge != null || validHeight != null || validWeightKg != null) goalType else null,
                    )
                )
            }
        }
    }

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
            item {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Account Header Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = extras.heroDarkSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = extras.volt,
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = extras.onVolt,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = extras.heroOnDark,
                            )
                            Text(
                                text = email ?: "Google Account",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.heroOnDarkMuted,
                            )
                        }
                    }
                }
            }

            // Maintenance Calorie Calculator Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extras.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maintenance_calculator_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = extras.emerald,
                            )
                            Column {
                                Text(
                                    text = "Maintenance Calorie Calculator",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Mifflin-St Jeor BMR, TDEE & personalized vitamin goals",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            BiologicalSex.entries.forEachIndexed { index, option ->
                                SegmentedButton(
                                    selected = sex == option,
                                    onClick = { sex = option },
                                    shape = SegmentedButtonDefaults.itemShape(index, BiologicalSex.entries.size),
                                ) {
                                    Text(option.label)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = ageText,
                                onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3); errorText = null },
                                label = { Text("Age") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_age_input"),
                            )
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { raw ->
                                    val clean = raw.filter { it.isDigit() || it == '.' }.take(5)
                                    if (clean.count { it == '.' } <= 1) {
                                        heightText = clean
                                        errorText = null
                                    }
                                },
                                label = { Text("Height (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_height_input"),
                            )
                            OutlinedTextField(
                                value = bodyWeightText,
                                onValueChange = { raw ->
                                    val clean = raw.filter { it.isDigit() || it == '.' }.take(6)
                                    if (clean.count { it == '.' } <= 1) {
                                        bodyWeightText = clean
                                        errorText = null
                                    }
                                },
                                label = { Text("Wt (${weightUnit.label})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_weight_input"),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Activity Level",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                ActivityLevel.entries.forEach { level ->
                                    FilterChip(
                                        selected = activityLevel == level,
                                        onClick = { activityLevel = level },
                                        label = { Text(level.label) },
                                    )
                                }
                            }
                            Text(
                                text = activityLevel.hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Goal",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                CalorieGoalType.entries.forEach { goal ->
                                    FilterChip(
                                        selected = goalType == goal,
                                        onClick = { goalType = goal },
                                        label = { Text(goal.label) },
                                    )
                                }
                            }
                        }

                        if (liveMaintenance != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = extras.heroDarkSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        MaintenanceMetric("BMR", "${liveMaintenance.bmr}", "kcal/day", extras.heroOnDark, extras.heroOnDarkMuted)
                                        MaintenanceMetric("Maintenance", "${liveMaintenance.maintenanceCalories}", "TDEE", extras.volt, extras.heroOnDarkMuted)
                                        MaintenanceMetric("Daily Target", "${liveMaintenance.targetCalories}", goalType.label, extras.emerald, extras.heroOnDarkMuted)
                                    }
                                    Text(
                                        text = "Targets: P ${liveMaintenance.proteinGoalG}g • C ${liveMaintenance.carbsGoalG}g • F ${liveMaintenance.fatGoalG}g • Fiber ${liveMaintenance.fiberGoalG}g",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extras.heroOnDarkMuted,
                                    )
                                    Button(
                                        onClick = {
                                            intakeText = liveMaintenance.targetCalories.toString()
                                            submitSave(overrideIntake = liveMaintenance.targetCalories)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("apply_maintenance_button"),
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Apply Target (${liveMaintenance.targetCalories} kcal) & Save")
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Enter age, height, and body weight to calculate your exact maintenance calories.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Daily Goals Form
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extras.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Daily Targets",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(80); errorText = null },
                            label = { Text("Display name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input"),
                        )
                        OutlinedTextField(
                            value = intakeText,
                            onValueChange = { intakeText = it.filter { c -> c.isDigit() }.take(5); errorText = null },
                            label = { Text("Daily food calorie budget (kcal)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_intake_goal_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = minutesText,
                                onValueChange = { minutesText = it.filter { c -> c.isDigit() }.take(3); errorText = null },
                                label = { Text("Active (min)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = caloriesText,
                                onValueChange = { caloriesText = it.filter { c -> c.isDigit() }.take(5); errorText = null },
                                label = { Text("Burn goal") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = waterText,
                                onValueChange = { waterText = it.filter { c -> c.isDigit() }.take(5); errorText = null },
                                label = { Text("Water (ml)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = weeklyText,
                                onValueChange = { weeklyText = it.filter { c -> c.isDigit() }.take(2); errorText = null },
                                label = { Text("Weekly goal") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Weight Unit",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                WeightUnit.entries.forEachIndexed { index, unit ->
                                    SegmentedButton(
                                        selected = weightUnit == unit,
                                        onClick = {
                                            if (weightUnit != unit) {
                                                val currentKg = bodyWeightText.toDoubleOrNull()?.let { weightUnit.toKg(it) }
                                                weightUnit = unit
                                                if (currentKg != null) {
                                                    bodyWeightText = formatNum(unit.fromKg(currentKg))
                                                }
                                            }
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index, WeightUnit.entries.size),
                                    ) {
                                        Text(unit.name)
                                    }
                                }
                            }
                        }

                        if (errorText != null) {
                            Text(
                                text = errorText ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Button(
                            onClick = { submitSave() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_goals_button"),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Goals")
                        }
                    }
                }
            }

            // Appearance Card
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
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                                ) {
                                    Text(mode.label)
                                }
                            }
                        }
                    }
                }
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.cd_sign_out),
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", color = MaterialTheme.colorScheme.error)
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun MaintenanceMetric(
    label: String,
    value: String,
    sub: String,
    valueColor: androidx.compose.ui.graphics.Color,
    mutedColor: androidx.compose.ui.graphics.Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = mutedColor)
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
        Text(text = sub, style = MaterialTheme.typography.labelSmall, color = mutedColor)
    }
}

private fun formatNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
