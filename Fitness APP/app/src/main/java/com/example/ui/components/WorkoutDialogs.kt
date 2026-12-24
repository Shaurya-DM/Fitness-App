package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.WeightUnit
import com.example.data.WorkoutCategory
import com.example.data.WorkoutLog
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogWorkoutSheet(
    existingWorkout: WorkoutLog? = null,
    initialTitle: String = "",
    initialCategory: WorkoutCategory = WorkoutCategory.STRENGTH,
    initialDuration: Int = 30,
    initialCalories: Int = DateUtils.estimateCalories(WorkoutCategory.STRENGTH, 30),
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        completedDate: String,
        setsCount: Int?,
        repsCount: Int?,
        distanceKm: Double?,
        notes: String?,
    ) -> Unit,
) {
    var title by remember { mutableStateOf(existingWorkout?.title ?: initialTitle) }
    var category by remember { mutableStateOf(existingWorkout?.resolvedCategory ?: initialCategory) }
    var durationText by remember {
        mutableStateOf((existingWorkout?.durationMinutes?.toInt() ?: initialDuration).toString())
    }
    var caloriesText by remember {
        mutableStateOf((existingWorkout?.caloriesBurned?.toInt() ?: initialCalories).toString())
    }
    var caloriesEditedManually by remember { mutableStateOf(existingWorkout != null) }
    var setsText by remember { mutableStateOf(existingWorkout?.setsCount?.toString() ?: "") }
    var repsText by remember { mutableStateOf(existingWorkout?.repsCount?.toString() ?: "") }
    var distanceText by remember { mutableStateOf(existingWorkout?.distanceKm?.toString() ?: "") }
    var notes by remember { mutableStateOf(existingWorkout?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val dateKey = existingWorkout?.completedDate ?: DateUtils.todayKey()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (existingWorkout == null) "Log Workout" else "Edit Workout",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100); errorText = null },
                label = { Text("Workout title") },
                placeholder = { Text("e.g., Morning Push Session") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workout_title_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WorkoutCategory.entries.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = {
                                category = item
                                if (!caloriesEditedManually) {
                                    val mins = durationText.toIntOrNull() ?: 0
                                    if (mins > 0) {
                                        caloriesText = DateUtils.estimateCalories(item, mins).toString()
                                    }
                                }
                            },
                            label = { Text(item.label) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(4)
                        durationText = filtered
                        if (!caloriesEditedManually) {
                            val mins = filtered.toIntOrNull() ?: 0
                            caloriesText = if (mins > 0) DateUtils.estimateCalories(category, mins).toString() else ""
                        }
                        errorText = null
                    },
                    label = { Text("Duration (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("workout_duration_input"),
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { raw ->
                        caloriesText = raw.filter { it.isDigit() }.take(5)
                        caloriesEditedManually = true
                        errorText = null
                    },
                    label = { Text("Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("workout_calories_input"),
                )
            }

            if (category == WorkoutCategory.CARDIO) {
                OutlinedTextField(
                    value = distanceText,
                    onValueChange = { raw ->
                        distanceText = raw.filter { it.isDigit() || it == '.' }.take(6)
                    },
                    label = { Text("Distance (km, optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Sets (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Reps (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(500) },
                label = { Text("Notes (optional)") },
                placeholder = { Text("How did the session feel?") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            if (errorText != null) {
                Text(
                    text = errorText ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val mins = durationText.toIntOrNull()
                    val cals = caloriesText.toIntOrNull()
                    val sets = setsText.toIntOrNull()
                    val reps = repsText.toIntOrNull()
                    val dist = distanceText.toDoubleOrNull()

                    when {
                        cleanTitle.isEmpty() -> errorText = "Please enter a workout title."
                        mins == null || mins !in 1..1440 -> errorText = "Duration must be between 1 and 1,440 minutes."
                        cals == null || cals !in 0..10000 -> errorText = "Calories must be between 0 and 10,000."
                        sets != null && sets !in 0..200 -> errorText = "Sets must be between 0 and 200."
                        reps != null && reps !in 0..5000 -> errorText = "Reps must be between 0 and 5,000."
                        dist != null && dist !in 0.0..500.0 -> errorText = "Distance must be between 0 and 500 km."
                        else -> onSave(
                            cleanTitle,
                            category,
                            mins,
                            cals,
                            dateKey,
                            sets,
                            reps,
                            dist,
                            notes.trim().ifEmpty { null },
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_workout_button"),
            ) {
                Text(
                    text = if (existingWorkout == null) "Save Workout" else "Update Workout",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailSheet(
    workout: WorkoutLog,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val category = workout.resolvedCategory
    val accent = categoryAccentColor(category)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = categoryContainerColor(category),
                ) {
                    Text(
                        text = category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Text(
                    text = DateUtils.formatShortDate(workout.completedDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = workout.title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailMetricChip("Duration", "${workout.durationMinutes} min", Modifier.weight(1f))
                DetailMetricChip("Calories", "${workout.caloriesBurned} kcal", Modifier.weight(1f))
            }

            if (workout.setsCount != null || workout.repsCount != null || workout.distanceKm != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    workout.setsCount?.let {
                        DetailMetricChip("Sets", it.toString(), Modifier.weight(1f))
                    }
                    workout.repsCount?.let {
                        DetailMetricChip("Reps", it.toString(), Modifier.weight(1f))
                    }
                    workout.distanceKm?.let {
                        DetailMetricChip(
                            "Distance",
                            String.format(Locale.US, "%.1f km", it),
                            Modifier.weight(1f),
                        )
                    }
                }
            }

            if (!workout.notes.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = workout.notes,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("delete_workout_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = onEdit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_workout_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit")
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete workout?") },
            text = { Text("This removes \"${workout.title}\" from your log permanently.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun DetailMetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun LogWeightDialog(
    unit: WeightUnit,
    suggestedKg: Double?,
    onDismiss: () -> Unit,
    onSave: (weightKg: Double, note: String?) -> Unit,
) {
    var weightText by remember {
        mutableStateOf(
            suggestedKg?.let { String.format(Locale.US, "%.1f", unit.fromKg(it)) } ?: ""
        )
    }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Weight") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { raw ->
                        weightText = raw.filter { it.isDigit() || it == '.' }.take(6)
                        errorText = null
                    },
                    label = { Text("Weight (${unit.label})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_input"),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g., Morning check-in") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val displayVal = weightText.toDoubleOrNull()
                    if (displayVal == null) {
                        errorText = "Enter a valid weight."
                        return@Button
                    }
                    val kg = DateUtils.roundOneDecimal(unit.toKg(displayVal))
                    if (kg !in 20.0..400.0) {
                        val minD = String.format(Locale.US, "%.0f", unit.fromKg(20.0))
                        val maxD = String.format(Locale.US, "%.0f", unit.fromKg(400.0))
                        errorText = "Enter a value between $minD and $maxD ${unit.label}."
                        return@Button
                    }
                    onSave(kg, note.trim().ifEmpty { null })
                },
                modifier = Modifier.testTag("save_weight_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
