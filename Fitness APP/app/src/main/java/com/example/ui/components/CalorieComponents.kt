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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MaintenanceResult
import com.example.data.MealLog
import com.example.data.MealType
import com.example.ui.theme.PulseFitThemeExtras
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

fun mealTypeIcon(mealType: MealType): ImageVector = when (mealType) {
    MealType.BREAKFAST -> Icons.Rounded.FreeBreakfast
    MealType.LUNCH -> Icons.Rounded.LunchDining
    MealType.DINNER -> Icons.Rounded.DinnerDining
    MealType.SNACK -> Icons.Rounded.Cookie
}

@Composable
fun CalorieBalanceCard(
    caloriesEaten: Int,
    caloriesBurned: Int,
    dailyBudget: Int,
    maintenanceCalories: Int? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val netCalories = caloriesEaten - caloriesBurned
    val remaining = dailyBudget - netCalories
    val isOverBudget = remaining < 0
    val ringColor = if (isOverBudget) extras.coral else extras.volt
    val progressTarget = (netCalories.coerceAtLeast(0).toFloat() / max(1, dailyBudget)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "calorieBalanceArc",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .testTag("calorie_balance_card"),
        shape = RoundedCornerShape(24.dp),
        color = extras.heroDarkSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = null,
                        tint = ringColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "CALORIE BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.heroOnDarkMuted,
                    )
                }
                Text(
                    text = if (maintenanceCalories != null) {
                        "Goal $dailyBudget • Maint $maintenanceCalories"
                    } else {
                        "Goal $dailyBudget kcal"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.heroOnDarkMuted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 11.dp.toPx()
                        drawArc(
                            color = ringColor.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        if (animatedProgress > 0.005f) {
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = animatedProgress * 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${abs(remaining)}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (isOverBudget) extras.coral else extras.heroOnDark,
                        )
                        Text(
                            text = if (isOverBudget) "OVER" else "LEFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.heroOnDarkMuted,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BalanceMetricRow("Eaten", "+$caloriesEaten kcal", extras.volt, extras.heroOnDark, extras.heroOnDarkMuted)
                    BalanceMetricRow("Workout Burn", "−$caloriesBurned kcal", extras.coral, extras.heroOnDark, extras.heroOnDarkMuted)
                    if (maintenanceCalories != null) {
                        val diffVsMaint = caloriesEaten - maintenanceCalories
                        val maintLabel = if (diffVsMaint <= 0) "Deficit" else "Surplus"
                        val maintVal = if (diffVsMaint <= 0) "−${abs(diffVsMaint)} kcal" else "+$diffVsMaint kcal"
                        val maintColor = if (diffVsMaint <= 0) extras.emerald else extras.coral
                        BalanceMetricRow(
                            label = "vs. Maint",
                            value = "$maintLabel $maintVal",
                            dotColor = maintColor,
                            textColor = extras.heroOnDark,
                            mutedColor = extras.heroOnDarkMuted,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.12f))
                    )
                    BalanceMetricRow(
                        label = "Net",
                        value = "$netCalories kcal",
                        dotColor = extras.hydration,
                        textColor = extras.heroOnDark,
                        mutedColor = extras.heroOnDarkMuted,
                    )
                }
            }

            if (maintenanceCalories != null) {
                val maintProgress = (caloriesEaten.toFloat() / max(1, maintenanceCalories)).coerceIn(0f, 1.35f)
                val barProgress by animateFloatAsState(
                    targetValue = maintProgress.coerceIn(0f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "maintProgressBar",
                )
                val overMaint = caloriesEaten > maintenanceCalories
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Eaten vs. Maintenance ($maintenanceCalories kcal)",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.heroOnDarkMuted,
                        )
                        val pct = ((caloriesEaten * 100) / max(1, maintenanceCalories)).coerceAtMost(999)
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (overMaint) extras.coral else extras.volt,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barProgress)
                                .height(7.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (overMaint) extras.coral else extras.volt)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceMetricRow(
    label: String,
    value: String,
    dotColor: Color,
    textColor: Color,
    mutedColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = mutedColor,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
fun MacroBreakdownCard(
    proteinG: Int,
    carbsG: Int,
    fatG: Int,
    dailyCalorieBudget: Int,
    fiberG: Double = 0.0,
    sugarG: Double = 0.0,
    maintenance: MaintenanceResult? = null,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val proteinGoal = maintenance?.proteinGoalG ?: max(40, ((dailyCalorieBudget * 0.30) / 4.0).toInt())
    val carbsGoal = maintenance?.carbsGoalG ?: max(60, ((dailyCalorieBudget * 0.40) / 4.0).toInt())
    val fatGoal = maintenance?.fatGoalG ?: max(25, ((dailyCalorieBudget * 0.30) / 9.0).toInt())
    val fiberGoal = maintenance?.fiberGoalG ?: max(20, ((dailyCalorieBudget / 1000.0) * 14.0).toInt())

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("macro_breakdown_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.border),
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
                Text(
                    text = "Macros Today",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Sugar ${formatOneDecimal(sugarG)} g",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MacroProgressColumn("Protein", proteinG.toDouble(), proteinGoal.toDouble(), "g", extras.emerald, extras.emeraldContainer, Modifier.weight(1f))
                MacroProgressColumn("Carbs", carbsG.toDouble(), carbsGoal.toDouble(), "g", extras.hydration, extras.hydrationContainer, Modifier.weight(1f))
                MacroProgressColumn("Fat", fatG.toDouble(), fatGoal.toDouble(), "g", extras.coral, extras.coralContainer, Modifier.weight(1f))
            }
            MacroProgressColumn(
                label = "Dietary Fiber",
                amount = fiberG,
                goalAmount = fiberGoal.toDouble(),
                unit = "g",
                color = extras.emerald,
                trackColor = extras.emeraldContainer,
                showDecimal = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MacroProgressColumn(
    label: String,
    amount: Double,
    goalAmount: Double,
    unit: String,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    showDecimal: Boolean = false,
) {
    val fraction by animateFloatAsState(
        targetValue = (amount / max(1.0, goalAmount)).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "macro_$label",
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (showDecimal) {
                Text(
                    text = "${formatOneDecimal(amount)}$unit / ${goalAmount.toInt()}$unit",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(color)
            )
        }
        if (!showDecimal) {
            Text(
                text = "${amount.toInt()}$unit / ${goalAmount.toInt()}$unit",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MicronutrientsCard(
    vitaminCMg: Double,
    vitaminDMcg: Double,
    ironMg: Double,
    calciumMg: Int,
    potassiumMg: Int,
    sodiumMg: Int,
    nutrientsPresent: List<String>,
    maintenance: MaintenanceResult? = null,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val vitCGoal = maintenance?.vitaminCGoalMg ?: 90.0
    val vitDGoal = maintenance?.vitaminDGoalMcg ?: 20.0
    val ironGoal = maintenance?.ironGoalMg ?: 10.0
    val calciumGoal = maintenance?.calciumGoalMg ?: 1000
    val potassiumGoal = maintenance?.potassiumGoalMg ?: 3000
    val sodiumLimit = maintenance?.sodiumLimitMg ?: 2300

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("micronutrients_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.border),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = null,
                    tint = extras.emerald,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Micronutrients & Vitamins",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            MicroRow("Vitamin C", vitaminCMg, vitCGoal, "mg", extras.emerald, extras.emeraldContainer)
            MicroRow("Vitamin D", vitaminDMcg, vitDGoal, "mcg", extras.hydration, extras.hydrationContainer)
            MicroRow("Iron", ironMg, ironGoal, "mg", extras.coral, extras.coralContainer)
            MicroRow("Calcium", calciumMg.toDouble(), calciumGoal.toDouble(), "mg", extras.emerald, extras.emeraldContainer, isWhole = true)
            MicroRow("Potassium", potassiumMg.toDouble(), potassiumGoal.toDouble(), "mg", extras.hydration, extras.hydrationContainer, isWhole = true)
            val sodiumOver = sodiumMg > sodiumLimit
            MicroRow(
                label = "Sodium (limit)",
                value = sodiumMg.toDouble(),
                goal = sodiumLimit.toDouble(),
                unit = "mg",
                color = if (sodiumOver) MaterialTheme.colorScheme.error else extras.coral,
                trackColor = extras.coralContainer,
                isWhole = true,
            )

            if (nutrientsPresent.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Nutrients Present Today",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        nutrientsPresent.take(16).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = extras.emeraldContainer,
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.emerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MicroRow(
    label: String,
    value: Double,
    goal: Double,
    unit: String,
    color: Color,
    trackColor: Color,
    isWhole: Boolean = false,
) {
    val pct = ((value / max(0.1, goal)) * 100.0).toInt().coerceAtMost(999)
    val fraction by animateFloatAsState(
        targetValue = (value / max(0.1, goal)).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "micro_$label",
    )
    val valueText = if (isWhole) "${value.toInt()}" else formatOneDecimal(value)
    val goalText = if (isWhole) "${goal.toInt()}" else formatOneDecimal(goal)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$valueText / $goalText $unit  ($pct%)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(color)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealLogRow(
    meal: MealLog,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = PulseFitThemeExtras.colors
    val type = meal.resolvedMealType
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("meal_item_card")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extras.emeraldContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = mealTypeIcon(type),
                    contentDescription = type.label,
                    tint = extras.emerald,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = meal.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val macroText = buildString {
                    val qty = meal.quantityLabel
                    if (!qty.isNullOrBlank()) {
                        append(qty)
                    } else {
                        append(type.label)
                        meal.servings?.let {
                            val sText = if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                            append(" • $sText srv")
                        }
                    }
                    if (meal.proteinG != null || meal.carbsG != null || meal.fatG != null) {
                        append(" • P${meal.proteinG ?: 0} C${meal.carbsG ?: 0} F${meal.fatG ?: 0}")
                    }
                }
                Text(
                    text = macroText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meal.nutrientHighlights.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        meal.nutrientHighlights.take(3).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = extras.emeraldContainer.copy(alpha = 0.7f),
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.emerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "+${meal.calories}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = extras.emerald,
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "kcal",
                    style = MaterialTheme.typography.bodySmall,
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

private fun formatOneDecimal(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
