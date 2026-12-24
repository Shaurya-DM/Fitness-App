package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BodyMetric
import com.example.data.DateUtils
import com.example.data.UserProfile
import com.example.ui.DashboardSummary
import com.example.ui.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatKpiCard
import com.example.ui.components.WeeklyActivityBarChart
import com.example.ui.components.WeeklyChartMode
import com.example.ui.components.WeightTrendChart
import com.example.ui.components.categoryAccentColor
import com.example.ui.components.categoryContainerColor
import com.example.ui.theme.PulseFitThemeExtras
import kotlin.math.max

@Composable
fun ProgressScreen(
    profileState: UiState<UserProfile>,
    bodyMetricsState: UiState<List<BodyMetric>>,
    summary: DashboardSummary,
    onAddWeightClick: () -> Unit,
    onDeleteWeight: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val unit = profile.resolvedWeightUnit
    var chartMode by remember { mutableStateOf(WeeklyChartMode.MINUTES) }

    val metrics = (bodyMetricsState as? UiState.Success)?.data ?: emptyList()
    val latestWeightText = metrics.firstOrNull()?.let { unit.formatFromKg(it.weightKg) } ?: "—"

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
                Column {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Consistency, calories eaten vs. burned, and body trends",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Weekly Chart Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Last 7 Days",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            WeeklyChartMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = chartMode == mode,
                                    onClick = { chartMode = mode },
                                    shape = SegmentedButtonDefaults.itemShape(index, WeeklyChartMode.entries.size),
                                ) {
                                    Text(mode.label)
                                }
                            }
                        }

                        WeeklyActivityBarChart(
                            points = summary.weeklyPoints,
                            mode = chartMode,
                            goalValue = when (chartMode) {
                                WeeklyChartMode.MINUTES -> profile.dailyMinutesGoal.toInt()
                                WeeklyChartMode.BURNED -> profile.dailyCaloriesGoal.toInt()
                                WeeklyChartMode.EATEN -> profile.dailyCalorieIntakeGoal.toInt()
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Avg Eaten: ${summary.weeklyAvgEaten} kcal/d",
                                style = MaterialTheme.typography.labelMedium,
                                color = extras.hydration,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Avg Burned: ${summary.weeklyAvgBurned} kcal/d",
                                style = MaterialTheme.typography.labelMedium,
                                color = extras.coral,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // All-Time Stats Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatKpiCard(
                            label = "Total Time",
                            value = DateUtils.formatDurationMinutes(summary.totalMinutes),
                            icon = Icons.Rounded.Schedule,
                            tint = extras.emerald,
                            containerColor = extras.emeraldContainer,
                            modifier = Modifier.weight(1f),
                        )
                        StatKpiCard(
                            label = "Total Burn",
                            value = "${summary.totalCaloriesBurned} kcal",
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = extras.coral,
                            containerColor = extras.coralContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatKpiCard(
                            label = "Sessions Logged",
                            value = summary.totalWorkoutsCount.toString(),
                            icon = Icons.Rounded.WorkspacePremium,
                            tint = extras.amber,
                            containerColor = extras.amber.copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f),
                        )
                        StatKpiCard(
                            label = "Top Category",
                            value = summary.favoriteCategory?.label ?: "—",
                            icon = Icons.Rounded.TrendingUp,
                            tint = extras.hydration,
                            containerColor = extras.hydrationContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Category Breakdown
            if (summary.categoryTotals.isNotEmpty()) {
                item {
                    val totalMins = max(1, summary.categoryTotals.values.sum())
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
                                text = "Training Mix",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            summary.categoryTotals.entries
                                .sortedByDescending { it.value }
                                .forEach { (category, mins) ->
                                    val fraction = (mins.toFloat() / totalMins).coerceIn(0f, 1f)
                                    val accent = categoryAccentColor(category)
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = category.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "${mins}m (${(fraction * 100).toInt()}%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(categoryContainerColor(category))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(fraction)
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(accent)
                                            )
                                        }
                                    }
                                }
                        }
                    }
                }
            }

            // Weight Tracker Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Body Weight",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Latest: $latestWeightText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(
                                onClick = onAddWeightClick,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("log_weight_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log")
                            }
                        }

                        WeightTrendChart(metrics = metrics, unit = unit)
                    }
                }
            }

            if (metrics.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.MonitorWeight,
                        title = "No weight check-ins yet",
                        subtitle = "Log your first check-in above to start tracking your trend over time.",
                    )
                }
            } else {
                items(metrics.take(10), key = { it.id }) { metric ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extras.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = unit.formatFromKg(metric.weightKg),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val subtitle = buildString {
                                    append(DateUtils.formatShortDate(metric.recordedDate))
                                    if (!metric.note.isNullOrBlank()) append(" • ${metric.note}")
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteWeight(metric.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}
