package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BodyMetric
import com.example.data.DailyChartPoint
import com.example.data.DateUtils
import com.example.data.WeightUnit
import com.example.data.WorkoutCategory
import com.example.data.WorkoutLog
import com.example.ui.theme.PulseFitThemeExtras
import kotlin.math.max

fun categoryIcon(category: WorkoutCategory): ImageVector = when (category) {
    WorkoutCategory.STRENGTH -> Icons.Rounded.FitnessCenter
    WorkoutCategory.CARDIO -> Icons.Rounded.DirectionsRun
    WorkoutCategory.HIIT -> Icons.Rounded.Bolt
    WorkoutCategory.MOBILITY -> Icons.Rounded.SelfImprovement
    WorkoutCategory.OTHER -> Icons.Rounded.LocalFireDepartment
}

@Composable
fun categoryAccentColor(category: WorkoutCategory): Color {
    val extras = PulseFitThemeExtras.colors
    return when (category) {
        WorkoutCategory.STRENGTH -> extras.emerald
        WorkoutCategory.CARDIO -> extras.coral
        WorkoutCategory.HIIT -> extras.amber
        WorkoutCategory.MOBILITY -> extras.hydration
        WorkoutCategory.OTHER -> MaterialTheme.colorScheme.primary
    }
}

@Composable
fun categoryContainerColor(category: WorkoutCategory): Color {
    val extras = PulseFitThemeExtras.colors
    return when (category) {
        WorkoutCategory.STRENGTH -> extras.emeraldContainer
        WorkoutCategory.CARDIO -> extras.coralContainer
        WorkoutCategory.HIIT -> extras.amber.copy(alpha = 0.16f)
        WorkoutCategory.MOBILITY -> extras.hydrationContainer
        WorkoutCategory.OTHER -> MaterialTheme.colorScheme.surfaceVariant
    }
}

@Composable
fun ActivityRingsHeroCard(
    todayMinutes: Int,
    minutesGoal: Int,
    todayCalories: Int,
    caloriesGoal: Int,
    hydrationMl: Int,
    hydrationGoalMl: Int,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val minProgress by animateFloatAsState(
        targetValue = (todayMinutes.toFloat() / max(1, minutesGoal)).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "minRing",
    )
    val calProgress by animateFloatAsState(
        targetValue = (todayCalories.toFloat() / max(1, caloriesGoal)).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "calRing",
    )
    val waterProgress by animateFloatAsState(
        targetValue = (hydrationMl.toFloat() / max(1, hydrationGoalMl)).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "waterRing",
    )
    val overallPct = (((minProgress + calProgress + waterProgress) / 3f) * 100).toInt()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = extras.heroDarkSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 11.dp.toPx()
                    val gap = 4.dp.toPx()
                    val colors = listOf(
                        extras.volt to minProgress,
                        extras.coral to calProgress,
                        Color(0xFF4CA6F8) to waterProgress,
                    )
                    colors.forEachIndexed { index, (ringColor, progress) ->
                        val inset = index * (strokeWidth + gap) + strokeWidth / 2f
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = ringColor.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        if (progress > 0.005f) {
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = progress * 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$overallPct%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = extras.heroOnDark,
                    )
                    Text(
                        text = "DAILY GOAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.heroOnDarkMuted,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RingLegendRow(
                    dotColor = extras.volt,
                    label = "Active",
                    valueText = "${todayMinutes}m",
                    goalText = "/ ${minutesGoal}m",
                    textColor = extras.heroOnDark,
                    mutedColor = extras.heroOnDarkMuted,
                )
                RingLegendRow(
                    dotColor = extras.coral,
                    label = "Calories",
                    valueText = "$todayCalories",
                    goalText = "/ $caloriesGoal kcal",
                    textColor = extras.heroOnDark,
                    mutedColor = extras.heroOnDarkMuted,
                )
                RingLegendRow(
                    dotColor = Color(0xFF4CA6F8),
                    label = "Hydration",
                    valueText = String.format(java.util.Locale.US, "%.1fL", hydrationMl / 1000f),
                    goalText = String.format(java.util.Locale.US, "/ %.1fL", hydrationGoalMl / 1000f),
                    textColor = extras.heroOnDark,
                    mutedColor = extras.heroOnDarkMuted,
                )
            }
        }
    }
}

@Composable
private fun RingLegendRow(
    dotColor: Color,
    label: String,
    valueText: String,
    goalText: String,
    textColor: Color,
    mutedColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = mutedColor,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = textColor,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = goalText,
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor,
                )
            }
        }
    }
}

@Composable
fun HydrationProgressBar(
    amountMl: Int,
    goalMl: Int,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val targetFraction = (amountMl.toFloat() / max(1, goalMl)).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hydrationBar",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(extras.hydrationContainer)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedFraction)
                .height(14.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(extras.hydration.copy(alpha = 0.8f), extras.hydration)
                    )
                )
        )
    }
}

enum class WeeklyChartMode(val label: String) {
    MINUTES("Minutes"),
    BURNED("Burned"),
    EATEN("Eaten"),
}

@Composable
fun WeeklyActivityBarChart(
    points: List<DailyChartPoint>,
    mode: WeeklyChartMode,
    goalValue: Int,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val barColor = when (mode) {
        WeeklyChartMode.MINUTES -> extras.emerald
        WeeklyChartMode.BURNED -> extras.coral
        WeeklyChartMode.EATEN -> extras.hydration
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedIndex by remember { mutableStateOf(points.indexOfLast { it.isToday }.coerceAtLeast(0)) }

    fun valueOf(point: DailyChartPoint): Int = when (mode) {
        WeeklyChartMode.MINUTES -> point.minutes
        WeeklyChartMode.BURNED -> point.caloriesBurned
        WeeklyChartMode.EATEN -> point.caloriesEaten
    }

    val maxValue = remember(points, mode, goalValue) {
        val maxData = points.maxOfOrNull { valueOf(it) } ?: 0
        max(max(maxData, goalValue), 10)
    }
    val selectedPoint = points.getOrNull(selectedIndex)

    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedPoint != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = if (selectedPoint.isToday) "Today" else DateUtils.formatShortDate(selectedPoint.dateKey),
                        style = MaterialTheme.typography.bodySmall,
                        color = labelColor,
                    )
                    val valText = when (mode) {
                        WeeklyChartMode.MINUTES -> "${selectedPoint.minutes} min"
                        WeeklyChartMode.BURNED -> "${selectedPoint.caloriesBurned} kcal burned"
                        WeeklyChartMode.EATEN -> "${selectedPoint.caloriesEaten} kcal eaten"
                    }
                    Text(
                        text = valText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                val goalText = if (mode == WeeklyChartMode.MINUTES) "Goal: ${goalValue}m" else "Goal: $goalValue"
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = barColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = goalText,
                        style = MaterialTheme.typography.labelMedium,
                        color = barColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val goalY = size.height * (1f - (goalValue.toFloat() / maxValue).coerceIn(0f, 1f))
                drawLine(
                    color = labelColor.copy(alpha = 0.35f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                )
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                points.forEachIndexed { index, point ->
                    val rawVal = valueOf(point)
                    val heightFraction by animateFloatAsState(
                        targetValue = (rawVal.toFloat() / maxValue).coerceIn(0f, 1f),
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "bar_$index",
                    )
                    val isSelected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(148.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedIndex = index },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .width(24.dp)
                                .height(140.dp)
                        ) {
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                            )
                            val filledHeight = (size.height * heightFraction).coerceAtLeast(
                                if (rawVal > 0) 10.dp.toPx() else 0f
                            )
                            if (filledHeight > 0f) {
                                drawRoundRect(
                                    color = if (isSelected) barColor else barColor.copy(alpha = 0.45f),
                                    topLeft = Offset(0f, size.height - filledHeight),
                                    size = Size(size.width, filledHeight),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEachIndexed { index, point ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier.size(26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = point.dayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeightTrendChart(
    metrics: List<BodyMetric>,
    unit: WeightUnit,
    modifier: Modifier = Modifier,
) {
    val ordered = remember(metrics) {
        metrics.sortedWith(
            compareBy<BodyMetric> { it.recordedDate }
                .thenBy { it.createdAt?.seconds ?: 0L }
        ).takeLast(14)
    }
    val lineColor = PulseFitThemeExtras.colors.emerald
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val dotCenterColor = MaterialTheme.colorScheme.surface

    if (ordered.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Log at least 2 check-ins to visualize your trend.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val values = remember(ordered, unit) { ordered.map { unit.fromKg(it.weightKg) } }
    val minVal = remember(values) { values.minOrNull() ?: 0.0 }
    val maxVal = remember(values) { values.maxOrNull() ?: 1.0 }
    val spread = (maxVal - minVal).takeIf { it > 0.2 } ?: 2.0

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        val h = size.height
        val w = size.width
        for (i in 0..2) {
            val y = h * (i / 2f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val coords = values.mapIndexed { index, v ->
            val x = if (values.size == 1) w / 2f else w * (index.toFloat() / (values.size - 1))
            val normalized = ((v - minVal) / spread).toFloat().coerceIn(0f, 1f)
            val y = h - (normalized * h * 0.8f + h * 0.1f)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val curr = coords[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.26f), lineColor.copy(alpha = 0.0f))
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        coords.forEachIndexed { idx, pt ->
            val radius = if (idx == coords.lastIndex) 6.dp.toPx() else 3.5.dp.toPx()
            drawCircle(color = lineColor, radius = radius, center = pt)
            drawCircle(color = dotCenterColor, radius = radius * 0.45f, center = pt)
        }
    }
}

@Composable
fun WorkoutLogRow(
    workout: WorkoutLog,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = workout.resolvedCategory
    val accent = categoryAccentColor(category)
    val bg = categoryContainerColor(category)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("workout_item_card")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, PulseFitThemeExtras.colors.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = category.label,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = workout.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent,
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${workout.durationMinutes} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${workout.caloriesBurned} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (workout.completedDate == DateUtils.todayKey()) {
                        "Today"
                    } else {
                        DateUtils.formatShortDate(workout.completedDate)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun StatKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, PulseFitThemeExtras.colors.border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, PulseFitThemeExtras.colors.border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun WaterIconTint(): Color = PulseFitThemeExtras.colors.hydration

@Composable
fun HydrationChipIcon() {
    Icon(
        imageVector = Icons.Rounded.WaterDrop,
        contentDescription = null,
        tint = PulseFitThemeExtras.colors.hydration,
        modifier = Modifier.size(16.dp),
    )
}
