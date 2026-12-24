package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CalculatedNutrition
import com.example.data.DateUtils
import com.example.data.FoodDatabase
import com.example.data.FoodDatabaseItem
import com.example.data.MealLog
import com.example.data.MealType
import com.example.data.NutritionCalculator
import com.example.data.OnlineFoodApi
import com.example.ui.theme.PulseFitThemeExtras
import kotlinx.coroutines.launch
import java.util.Locale

data class MealDraft(
    val name: String,
    val mealType: MealType,
    val calories: Int,
    val loggedDate: String,
    val proteinG: Int?,
    val carbsG: Int?,
    val fatG: Int?,
    val fiberG: Double?,
    val sugarG: Double?,
    val sodiumMg: Int?,
    val potassiumMg: Int?,
    val calciumMg: Int?,
    val ironMg: Double?,
    val vitaminCMg: Double?,
    val vitaminDMcg: Double?,
    val quantityGrams: Double?,
    val quantityLabel: String?,
    val servings: Double?,
    val nutrientHighlights: List<String>,
    val notes: String?,
)

private enum class PortionMode(val label: String) {
    GRAMS("Grams (g)"),
    UNIT("Unit"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogMealSheet(
    existingMeal: MealLog? = null,
    initialFoodItem: FoodDatabaseItem? = null,
    defaultMealType: MealType = MealType.LUNCH,
    onDismiss: () -> Unit,
    onSave: (MealDraft) -> Unit,
) {
    val extras = PulseFitThemeExtras.colors
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var searchCategory by remember { mutableStateOf("All") }
    var onlineResults by remember { mutableStateOf<List<FoodDatabaseItem>>(emptyList()) }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var onlineError by remember { mutableStateOf<String?>(null) }
    var selectedFood by remember { mutableStateOf(initialFoodItem) }
    var portionMode by remember {
        mutableStateOf(if (initialFoodItem != null) PortionMode.UNIT else PortionMode.GRAMS)
    }
    var quantityInput by remember {
        mutableStateOf(
            when {
                initialFoodItem != null -> "1"
                existingMeal?.quantityGrams != null -> formatQty(existingMeal.quantityGrams)
                else -> "100"
            }
        )
    }

    var name by remember { mutableStateOf(existingMeal?.name ?: initialFoodItem?.name ?: "") }
    var mealType by remember {
        mutableStateOf(existingMeal?.resolvedMealType ?: initialFoodItem?.defaultMealType ?: defaultMealType)
    }

    // Initialize calculated preview if starting with a food item
    val initialCalc = remember(initialFoodItem) {
        initialFoodItem?.let { NutritionCalculator.calculateForGrams(it, it.gramsPerUnit) }
    }

    var caloriesText by remember {
        mutableStateOf((existingMeal?.calories?.toInt() ?: initialCalc?.calories)?.toString() ?: "")
    }
    var proteinText by remember {
        mutableStateOf((existingMeal?.proteinG?.toInt() ?: initialCalc?.proteinG)?.toString() ?: "")
    }
    var carbsText by remember {
        mutableStateOf((existingMeal?.carbsG?.toInt() ?: initialCalc?.carbsG)?.toString() ?: "")
    }
    var fatText by remember {
        mutableStateOf((existingMeal?.fatG?.toInt() ?: initialCalc?.fatG)?.toString() ?: "")
    }

    var fiberG by remember { mutableStateOf(existingMeal?.fiberG ?: initialCalc?.fiberG) }
    var sugarG by remember { mutableStateOf(existingMeal?.sugarG ?: initialCalc?.sugarG) }
    var sodiumMg by remember { mutableStateOf(existingMeal?.sodiumMg?.toInt() ?: initialCalc?.sodiumMg) }
    var potassiumMg by remember { mutableStateOf(existingMeal?.potassiumMg?.toInt() ?: initialCalc?.potassiumMg) }
    var calciumMg by remember { mutableStateOf(existingMeal?.calciumMg?.toInt() ?: initialCalc?.calciumMg) }
    var ironMg by remember { mutableStateOf(existingMeal?.ironMg ?: initialCalc?.ironMg) }
    var vitaminCMg by remember { mutableStateOf(existingMeal?.vitaminCMg ?: initialCalc?.vitaminCMg) }
    var vitaminDMcg by remember { mutableStateOf(existingMeal?.vitaminDMcg ?: initialCalc?.vitaminDMcg) }
    var quantityGrams by remember { mutableStateOf(existingMeal?.quantityGrams ?: initialCalc?.grams) }
    var quantityLabel by remember {
        mutableStateOf(
            existingMeal?.quantityLabel
                ?: initialFoodItem?.let { "1 ${it.unitName} (${formatQty(it.gramsPerUnit)} g)" }
        )
    }
    var highlights by remember {
        mutableStateOf(existingMeal?.nutrientHighlights ?: initialCalc?.highlights.orEmpty())
    }

    var notes by remember { mutableStateOf(existingMeal?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val dateKey = existingMeal?.loggedDate ?: DateUtils.todayKey()

    fun applyFoodCalculation(item: FoodDatabaseItem, mode: PortionMode, rawQty: String) {
        val qtyNum = rawQty.toDoubleOrNull()?.coerceIn(0.1, 5000.0) ?: return
        val grams = if (mode == PortionMode.GRAMS) qtyNum else qtyNum * item.gramsPerUnit
        val safeGrams = grams.coerceIn(1.0, 5000.0)
        val calc: CalculatedNutrition = NutritionCalculator.calculateForGrams(item, safeGrams)

        name = item.name
        caloriesText = calc.calories.toString()
        proteinText = calc.proteinG.toString()
        carbsText = calc.carbsG.toString()
        fatText = calc.fatG.toString()
        fiberG = calc.fiberG
        sugarG = calc.sugarG
        sodiumMg = calc.sodiumMg
        potassiumMg = calc.potassiumMg
        calciumMg = calc.calciumMg
        ironMg = calc.ironMg
        vitaminCMg = calc.vitaminCMg
        vitaminDMcg = calc.vitaminDMcg
        quantityGrams = calc.grams
        quantityLabel = if (mode == PortionMode.GRAMS) {
            "${formatQty(calc.grams)} g"
        } else {
            "${formatQty(qtyNum)} ${item.unitName} (${formatQty(calc.grams)} g)"
        }
        highlights = calc.highlights
        errorText = null
    }

    val searchResults = remember(searchQuery, searchCategory, onlineResults) {
        val local = FoodDatabase.search(searchQuery, searchCategory, limit = 15)
        if (onlineResults.isNotEmpty() && searchCategory == "All") {
            (onlineResults + local).distinctBy { it.name.lowercase() }
        } else {
            local
        }
    }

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
                text = if (existingMeal == null) "Log Food & Nutrients" else "Edit Meal",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Search Food Database (Built-in + Live Internet)
            if (existingMeal == null) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it.take(60)
                        onlineError = null
                        if (it.isBlank()) onlineResults = emptyList()
                    },
                    label = { Text("Search Indian, fruits, dry fruits & web foods") },
                    placeholder = { Text("e.g., Paneer, Masala Dosa, Anjeer, Guava…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = ""; onlineResults = emptyList(); onlineError = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("food_search_input"),
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FoodDatabase.categories, key = { it }) { cat ->
                        FilterChip(
                            selected = searchCategory == cat,
                            onClick = { searchCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }

                if (searchQuery.trim().length >= 2) {
                    OutlinedButton(
                        onClick = {
                            val q = searchQuery.trim()
                            if (!isSearchingOnline) {
                                isSearchingOnline = true
                                onlineError = null
                                searchCategory = "All"
                                scope.launch {
                                    OnlineFoodApi.searchFoods(q)
                                        .onSuccess { items ->
                                            onlineResults = items
                                            if (items.isEmpty()) {
                                                onlineError = "No extra web foods found for \"$q\"."
                                            }
                                        }
                                        .onFailure {
                                            onlineError = "Unable to search internet right now. Showing offline database."
                                        }
                                    isSearchingOnline = false
                                }
                            }
                        },
                        enabled = !isSearchingOnline,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sheet_search_online_button"),
                    ) {
                        if (isSearchingOnline) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Searching online database…")
                        } else {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Search Internet for \"${searchQuery.trim()}\"")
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

                if (selectedFood == null || searchQuery.isNotBlank() || onlineResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, extras.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val shown = searchResults.take(if (searchQuery.isBlank()) 6 else 10)
                            if (shown.isEmpty()) {
                                Text(
                                    text = "No local match. Tap \"Search Internet\" above or enter details manually below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp),
                                )
                            } else {
                                shown.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedFood = item
                                                mealType = item.defaultMealType
                                                portionMode = PortionMode.UNIT
                                                quantityInput = "1"
                                                searchQuery = ""
                                                onlineResults = emptyList()
                                                applyFoodCalculation(item, PortionMode.UNIT, "1")
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp)
                                            .testTag("food_result_${item.id}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (item.category == "Online") "🌐 ${item.name}" else item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = "${item.caloriesPer100g.toInt()} kcal/100g • ${item.keyNutrients.take(2).joinToString(", ")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "1 ${item.unitName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (item.category == "Online") extras.hydration else extras.emerald,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Food Quantity Calculator
            selectedFood?.let { food ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = extras.emeraldContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, extras.emerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = food.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "1 ${food.unitName} ≈ ${formatQty(food.gramsPerUnit)} g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { selectedFood = null }) {
                                Text("Change")
                            }
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            PortionMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = portionMode == mode,
                                    onClick = {
                                        portionMode = mode
                                        val nextQty = if (mode == PortionMode.GRAMS) {
                                            formatQty(food.gramsPerUnit)
                                        } else {
                                            "1"
                                        }
                                        quantityInput = nextQty
                                        applyFoodCalculation(food, mode, nextQty)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index, PortionMode.entries.size),
                                ) {
                                    Text(if (mode == PortionMode.GRAMS) "Grams (g)" else food.unitName.replaceFirstChar { it.uppercase() })
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = quantityInput,
                                onValueChange = { raw ->
                                    val clean = raw.filter { it.isDigit() || it == '.' }.take(6)
                                    if (clean.count { it == '.' } <= 1) {
                                        quantityInput = clean
                                        applyFoodCalculation(food, portionMode, clean)
                                    }
                                },
                                label = {
                                    Text(if (portionMode == PortionMode.GRAMS) "Quantity (grams)" else "Quantity (${food.unitName})")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("food_quantity_input"),
                            )
                            Text(
                                text = quantityLabel ?: "",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = extras.emerald,
                            )
                        }

                        // Quick quantity presets
                        val presets = if (portionMode == PortionMode.GRAMS) listOf("50", "100", "150", "200", "250") else listOf("0.5", "1", "2", "3", "4")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            presets.forEach { presetQty ->
                                FilterChip(
                                    selected = quantityInput == presetQty,
                                    onClick = {
                                        quantityInput = presetQty
                                        applyFoodCalculation(food, portionMode, presetQty)
                                    },
                                    label = {
                                        Text(if (portionMode == PortionMode.GRAMS) "${presetQty}g" else presetQty)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Live Calculated Micronutrients & Presence Preview
            if (highlights.isNotEmpty() || fiberG != null || vitaminCMg != null || ironMg != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extras.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = null,
                                tint = extras.emerald,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Calculated Nutrients",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (highlights.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                highlights.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = extras.emeraldContainer,
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.emerald,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MicroMiniChip("Fiber", "${formatQty(fiberG ?: 0.0)}g", Modifier.weight(1f))
                            MicroMiniChip("Sugar", "${formatQty(sugarG ?: 0.0)}g", Modifier.weight(1f))
                            MicroMiniChip("Sodium", "${sodiumMg ?: 0}mg", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MicroMiniChip("Vit C", "${formatQty(vitaminCMg ?: 0.0)}mg", Modifier.weight(1f))
                            MicroMiniChip("Vit D", "${formatQty(vitaminDMcg ?: 0.0)}mcg", Modifier.weight(1f))
                            MicroMiniChip("Iron", "${formatQty(ironMg ?: 0.0)}mg", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MicroMiniChip("Calcium", "${calciumMg ?: 0}mg", Modifier.weight(1f))
                            MicroMiniChip("Potassium", "${potassiumMg ?: 0}mg", Modifier.weight(1f))
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100); errorText = null },
                label = { Text("Food or meal name") },
                placeholder = { Text("e.g., Grilled Chicken Bowl") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_name_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Meal Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MealType.entries.forEach { type ->
                        FilterChip(
                            selected = mealType == type,
                            onClick = { mealType = type },
                            label = { Text(type.label) },
                        )
                    }
                }
            }

            // Calories + Macros (editable override)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Calories & Macros",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = {
                        val p = proteinText.toIntOrNull() ?: 0
                        val c = carbsText.toIntOrNull() ?: 0
                        val f = fatText.toIntOrNull() ?: 0
                        caloriesText = DateUtils.calculateCaloriesFromMacros(p, c, f).toString()
                        errorText = null
                    },
                    modifier = Modifier.testTag("calc_from_macros_button"),
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Calc kcal")
                }
            }

            OutlinedTextField(
                value = caloriesText,
                onValueChange = { caloriesText = it.filter { c -> c.isDigit() }.take(4); errorText = null },
                label = { Text("Calories (kcal)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_calories_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Carbs (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = fatText,
                    onValueChange = { fatText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Fat (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Notes (optional)") },
                singleLine = true,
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
                    val cleanName = name.trim()
                    val cals = caloriesText.toIntOrNull()
                    val p = proteinText.toIntOrNull()
                    val c = carbsText.toIntOrNull()
                    val f = fatText.toIntOrNull()

                    when {
                        cleanName.isEmpty() -> errorText = "Please enter or select a food."
                        cals == null || cals !in 0..5000 -> errorText = "Calories must be 0–5,000."
                        p != null && p !in 0..500 -> errorText = "Protein must be 0–500 g."
                        c != null && c !in 0..1000 -> errorText = "Carbs must be 0–1,000 g."
                        f != null && f !in 0..500 -> errorText = "Fat must be 0–500 g."
                        else -> onSave(
                            MealDraft(
                                name = cleanName,
                                mealType = mealType,
                                calories = cals,
                                loggedDate = dateKey,
                                proteinG = p,
                                carbsG = c,
                                fatG = f,
                                fiberG = fiberG,
                                sugarG = sugarG,
                                sodiumMg = sodiumMg,
                                potassiumMg = potassiumMg,
                                calciumMg = calciumMg,
                                ironMg = ironMg,
                                vitaminCMg = vitaminCMg,
                                vitaminDMcg = vitaminDMcg,
                                quantityGrams = quantityGrams,
                                quantityLabel = quantityLabel,
                                servings = existingMeal?.servings ?: if (selectedFood != null && portionMode == PortionMode.UNIT) {
                                    quantityInput.toDoubleOrNull()?.coerceIn(0.1, 50.0)
                                } else {
                                    1.0
                                },
                                nutrientHighlights = highlights,
                                notes = notes.trim().ifEmpty { null },
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_meal_button"),
            ) {
                Text(
                    text = if (existingMeal == null) "Save Food Log" else "Update Meal",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun MicroMiniChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealDetailSheet(
    meal: MealLog,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val extras = PulseFitThemeExtras.colors
    var confirmDelete by remember { mutableStateOf(false) }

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
                text = buildString {
                    append(meal.resolvedMealType.label.uppercase(Locale.US))
                    append(" • ")
                    append(DateUtils.formatShortDate(meal.loggedDate))
                    meal.quantityLabel?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = meal.name,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Primary Macros
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MacroTile("Calories", "${meal.calories} kcal", Modifier.weight(1f))
                meal.proteinG?.let { MacroTile("Protein", "${it} g", Modifier.weight(1f)) }
                meal.carbsG?.let { MacroTile("Carbs", "${it} g", Modifier.weight(1f)) }
                meal.fatG?.let { MacroTile("Fat", "${it} g", Modifier.weight(1f)) }
            }

            // Fiber & Sugar
            if (meal.fiberG != null || meal.sugarG != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    meal.fiberG?.let { MacroTile("Fiber", "${formatQty(it)} g", Modifier.weight(1f)) }
                    meal.sugarG?.let { MacroTile("Sugar", "${formatQty(it)} g", Modifier.weight(1f)) }
                }
            }

            // Micronutrients Grid
            val hasMicros = meal.vitaminCMg != null || meal.vitaminDMcg != null ||
                meal.ironMg != null || meal.calciumMg != null ||
                meal.potassiumMg != null || meal.sodiumMg != null
            if (hasMicros) {
                Text(
                    text = "Micronutrients",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacroTile("Vitamin C", "${formatQty(meal.vitaminCMg ?: 0.0)} mg", Modifier.weight(1f))
                    MacroTile("Vitamin D", "${formatQty(meal.vitaminDMcg ?: 0.0)} mcg", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacroTile("Iron", "${formatQty(meal.ironMg ?: 0.0)} mg", Modifier.weight(1f))
                    MacroTile("Calcium", "${meal.calciumMg ?: 0} mg", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacroTile("Potassium", "${meal.potassiumMg ?: 0} mg", Modifier.weight(1f))
                    MacroTile("Sodium", "${meal.sodiumMg ?: 0} mg", Modifier.weight(1f))
                }
            }

            if (meal.nutrientHighlights.isNotEmpty()) {
                Text(
                    text = "Nutrients Present",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    meal.nutrientHighlights.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = extras.emeraldContainer,
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = extras.emerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            if (!meal.notes.isNullOrBlank()) {
                Text(
                    text = meal.notes,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                        .testTag("delete_meal_button"),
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
                        .testTag("edit_meal_button"),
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
            title = { Text("Delete meal?") },
            text = { Text("Remove \"${meal.name}\" from your calorie log?") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MacroTile(label: String, value: String, modifier: Modifier = Modifier) {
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
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun formatQty(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
