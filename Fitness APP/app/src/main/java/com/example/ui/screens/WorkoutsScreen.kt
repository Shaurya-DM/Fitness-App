package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CuratedTemplates
import com.example.data.WorkoutCategory
import com.example.data.WorkoutLog
import com.example.data.WorkoutTemplate
import com.example.ui.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.WorkoutLogRow
import com.example.ui.theme.PulseFitThemeExtras

@Composable
fun WorkoutsScreen(
    workoutsState: UiState<List<WorkoutLog>>,
    onStartTemplate: (WorkoutTemplate) -> Unit,
    onOpenQuickTimer: () -> Unit,
    onWorkoutClick: (WorkoutLog) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf<WorkoutCategory?>(null) }
    val extras = PulseFitThemeExtras.colors

    val filteredTemplates = remember(selectedFilter) {
        if (selectedFilter == null) CuratedTemplates.all
        else CuratedTemplates.all.filter { it.category == selectedFilter }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Workouts",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Guided timers and your training log",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenQuickTimer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("workouts_timer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = stringResource(R.string.cd_start_timer),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Timer")
                    }
                }
            }

            // Category Filter Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null },
                            label = { Text("All") },
                        )
                    }
                    items(WorkoutCategory.entries) { category ->
                        FilterChip(
                            selected = selectedFilter == category,
                            onClick = {
                                selectedFilter = if (selectedFilter == category) null else category
                            },
                            label = { Text(category.label) },
                        )
                    }
                }
            }

            // Curated Session Programs
            if (filteredTemplates.isNotEmpty()) {
                item {
                    Text(
                        text = "Quick-Start Sessions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filteredTemplates, key = { it.id }) { template ->
                            TemplateCard(
                                template = template,
                                onClick = { onStartTemplate(template) },
                                voltColor = extras.volt,
                                onVoltColor = extras.onVolt,
                            )
                        }
                    }
                }
            }

            // Logged Workout History Header
            item {
                Text(
                    text = "Workout History",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            when (workoutsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.FitnessCenter,
                            title = "Unable to sync history",
                            subtitle = workoutsState.message,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = if (selectedFilter == null) {
                        workoutsState.data
                    } else {
                        workoutsState.data.filter { it.resolvedCategory == selectedFilter }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.FitnessCenter,
                                title = if (selectedFilter == null) "Your log is empty" else "No ${selectedFilter?.label} workouts",
                                subtitle = "Tap the + button to log a session or start a quick-start program.",
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { workout ->
                            WorkoutLogRow(
                                workout = workout,
                                onClick = { onWorkoutClick(workout) },
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun TemplateCard(
    template: WorkoutTemplate,
    onClick: () -> Unit,
    voltColor: Color,
    onVoltColor: Color,
) {
    val imageRes = when (template.category) {
        WorkoutCategory.CARDIO, WorkoutCategory.HIIT -> R.drawable.img_cardio_card
        WorkoutCategory.STRENGTH, WorkoutCategory.MOBILITY, WorkoutCategory.OTHER -> R.drawable.img_strength_card
    }
    val imageDesc = if (imageRes == R.drawable.img_cardio_card) {
        stringResource(R.string.cd_cardio_card)
    } else {
        stringResource(R.string.cd_strength_card)
    }

    Surface(
        modifier = Modifier
            .width(248.dp)
            .height(166.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("template_card_${template.id}"),
        shape = RoundedCornerShape(22.dp),
        color = PulseFitThemeExtras.colors.heroDarkSurface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = imageDesc,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.2f),
                            0.55f to Color.Black.copy(alpha = 0.65f),
                            1.0f to Color.Black.copy(alpha = 0.90f),
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.Black.copy(alpha = 0.5f),
                    ) {
                        Text(
                            text = template.category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = voltColor,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Start ${template.title}",
                                tint = onVoltColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                    )
                    Text(
                        text = "${template.durationMinutes} min • ~${template.estimatedCalories} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}
