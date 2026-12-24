package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.FoodDatabase
import com.example.data.FoodDatabaseItem
import com.example.data.MaintenanceResult
import com.example.data.MealLog
import com.example.data.MealType
import com.example.data.OnlineFoodApi
import com.example.data.UserProfile
import com.example.ui.DashboardSummary
import com.example.ui.UiState
import com.example.ui.components.CalorieBalanceCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MacroBreakdownCard
import com.example.ui.components.MealLogRow
import com.example.ui.components.MicronutrientsCard
import com.example.ui.theme.PulseFitThemeExtras
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun CaloriesScreen(
    profileState: UiState<UserProfile>,
    mealsState: UiState<List<MealLog>>,
    summary: DashboardSummary,
    maintenance: MaintenanceResult?,
    onAddMealClick: (MealType) -> Unit,
    onQuickAddFood: (FoodDatabaseItem) -> Unit,
    onMealClick: (MealLog) -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val extras = PulseFitThemeExtras.colors
    val todayKey = DateUtils.todayKey()
    val scope = rememberCoroutineScope()
    var dbQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var onlineResults by remember { mutableStateOf<List<FoodDatabaseItem>>(emptyList()) }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var onlineError by remember { mutableStateOf<String?>(null) }

    val dbItems = remember(dbQuery, selectedCategory, onlineResults) {
        val local = FoodDatabase.search(dbQuery, selectedCategory, limit = 30)
        if (onlineResults.isNotEmpty() && selectedCategory == "All") {
            (onlineResults + local).distinctBy { it.name.lowercase() }
        } else if (onlineResults.isNotEmpty() && selectedCategory == "Online") {
            onlineResults
        } else {
            local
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateUtils.todayDisplay().uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Calories & Nutrients",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Auto-calculated calories, macros, and micronutrients",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                CalorieBalanceCard(
                    caloriesEaten = summary.todayCaloriesEaten,
                    caloriesBurned = summary.todayCaloriesBurned,
                    dailyBudget = profile.dailyCalorieIntakeGoal.toInt(),
                    maintenanceCalories = maintenance?.maintenanceCalories,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            if (maintenance == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = extras.emeraldContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = extras.emerald,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Set your maintenance calories",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Enter age, height, weight & activity in Profile to calculate TDEE & personalized vitamin goals.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenProfile,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("setup_maintenance_button"),
                            ) {
                                Text("Set")
                            }
                        }
                    }
                }
            }

            item {
                MacroBreakdownCard(
                    proteinG = summary.todayProteinG,
                    carbsG = summary.todayCarbsG,
                    fatG = summary.todayFatG,
                    fiberG = summary.todayFiberG,
                    sugarG = summary.todaySugarG,
                    dailyCalorieBudget = profile.dailyCalorieIntakeGoal.toInt(),
                    maintenance = maintenance,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            item {
                MicronutrientsCard(
                    vitaminCMg = summary.todayVitaminCMg,
                    vitaminDMcg = summary.todayVitaminDMcg,
                    ironMg = summary.todayIronMg,
                    calciumMg = summary.todayCalciumMg,
                    potassiumMg = summary.todayPotassiumMg,
                    sodiumMg = summary.todaySodiumMg,
                    nutrientsPresent = summary.nutrientsPresentToday,
                    maintenance = maintenance,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // Searchable Food Database Strip (Built-in + Live Internet)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Food Database",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${FoodDatabase.all.size}+ Indian, Fruits, Dry Fruits & Global + Web",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = dbQuery,
                            onValueChange = {
                                dbQuery = it.take(60)
                                onlineError = null
                                if (it.isBlank()) onlineResults = emptyList()
                            },
                            placeholder = { Text("Search any food…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calories_db_search_input"),
                        )
                        FilledTonalButton(
                            onClick = {
                                val q = dbQuery.trim()
                                if (q.length >= 2 && !isSearchingOnline) {
                                    isSearchingOnline = true
                                    onlineError = null
                                    selectedCategory = "All"
                                    scope.launch {
                                        OnlineFoodApi.searchFoods(q)
                                            .onSuccess { items ->
                                                onlineResults = items
                                                if (items.isEmpty()) {
                                                    onlineError = "No extra web results for \"$q\"."
                                                }
                                            }
                                            .onFailure {
                                                onlineError = "Couldn't reach online food database."
                                            }
                                        isSearchingOnline = false
                                    }
                                }
                            },
                            enabled = dbQuery.trim().length >= 2 && !isSearchingOnline,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("calories_online_search_button"),
                        ) {
                            if (isSearchingOnline) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = "Search internet food database",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Web")
                            }
                        }
                    }
                    if (onlineError != null) {
                        Text(
                            text = onlineError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(FoodDatabase.categories, key = { it }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("food_cat_${cat.lowercase().replace(" ", "_")}"),
                        )
                    }
                }
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(dbItems, key = { it.id }) { food ->
                        Surface(
                            onClick = { onQuickAddFood(food) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (food.category == "Online") extras.hydration.copy(alpha = 0.6f) else extras.border),
                            modifier = Modifier.testTag("quick_food_${food.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = if (food.category == "Online") "🌐 ${food.name}" else food.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${food.caloriesPer100g.toInt()} kcal / 100g • 1 ${food.unitName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (food.category == "Online") extras.hydration else extras.emerald,
                                )
                                Text(
                                    text = food.keyNutrients.take(2).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Today's Meals Grouped by Meal Type
            when (mealsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Restaurant,
                            title = "Couldn't load meals",
                            subtitle = mealsState.message,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
                is UiState.Success -> {
                    val todayMeals = mealsState.data.filter { it.loggedDate == todayKey }
                    val grouped = todayMeals.groupBy { it.resolvedMealType }

                    MealType.entries.forEach { mealType ->
                        val sectionMeals = grouped[mealType].orEmpty()
                        val sectionTotal = sectionMeals.sumOf { it.calories.toInt() }

                        item(key = "header_${mealType.name}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = mealType.label,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "$sectionTotal kcal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onAddMealClick(mealType) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("add_${mealType.name.lowercase()}_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }
                        }

                        if (sectionMeals.isNotEmpty()) {
                            items(sectionMeals, key = { it.id }) { meal ->
                                MealLogRow(
                                    meal = meal,
                                    onClick = { onMealClick(meal) },
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                        }
                    }

                    if (todayMeals.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.Restaurant,
                                title = "No foods logged today",
                                subtitle = "Search the Food Database above or tap + to auto-calculate calories & micronutrients.",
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
