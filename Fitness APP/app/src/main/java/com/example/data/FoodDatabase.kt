package com.example.data

import kotlin.math.roundToInt

enum class BiologicalSex(val label: String) {
    MALE("Male"),
    FEMALE("Female");

    companion object {
        fun fromRaw(raw: String?): BiologicalSex =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MALE
    }
}

enum class ActivityLevel(val label: String, val multiplier: Double, val hint: String) {
    SEDENTARY("Sedentary", 1.2, "Desk job, little exercise"),
    LIGHT("Light", 1.375, "1–3 workouts / week"),
    MODERATE("Moderate", 1.55, "3–5 workouts / week"),
    ACTIVE("Active", 1.725, "6–7 intense workouts"),
    ATHLETE("Athlete", 1.9, "Twice-daily / physical job");

    companion object {
        fun fromRaw(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERATE
    }
}

enum class CalorieGoalType(val label: String, val deltaKcal: Int) {
    LOSE_FAST("Fast Cut", -500),
    LOSE("Cut", -300),
    MAINTAIN("Maintain", 0),
    GAIN("Lean Bulk", 300),
    GAIN_FAST("Bulk", 500);

    companion object {
        fun fromRaw(raw: String?): CalorieGoalType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MAINTAIN
    }
}

data class MaintenanceResult(
    val bmr: Int,
    val maintenanceCalories: Int,
    val targetCalories: Int,
    val proteinGoalG: Int,
    val carbsGoalG: Int,
    val fatGoalG: Int,
    val fiberGoalG: Int,
    val ironGoalMg: Double,
    val potassiumGoalMg: Int,
    val calciumGoalMg: Int = 1000,
    val vitaminCGoalMg: Double = 90.0,
    val vitaminDGoalMcg: Double = 20.0,
    val sodiumLimitMg: Int = 2300,
)

object NutritionCalculator {
    /**
     * Mifflin-St Jeor equation for Basal Metabolic Rate (BMR) & Total Daily Energy Expenditure (TDEE).
     */
    fun calculateMaintenance(
        weightKg: Double,
        heightCm: Double,
        ageYears: Int,
        sex: BiologicalSex,
        activityLevel: ActivityLevel,
        goalType: CalorieGoalType,
    ): MaintenanceResult {
        val safeW = weightKg.coerceIn(20.0, 400.0)
        val safeH = heightCm.coerceIn(80.0, 250.0)
        val safeAge = ageYears.coerceIn(10, 120)

        val sexOffset = if (sex == BiologicalSex.MALE) 5.0 else -161.0
        val bmrRaw = (10.0 * safeW) + (6.25 * safeH) - (5.0 * safeAge) + sexOffset
        val bmr = bmrRaw.roundToInt().coerceAtLeast(800)
        val tdee = (bmrRaw * activityLevel.multiplier).roundToInt().coerceIn(1000, 10000)
        val target = (tdee + goalType.deltaKcal).coerceIn(1200, 10000)

        // Balanced athletic macro split adapted to goal
        val proteinPerKg = when (goalType) {
            CalorieGoalType.LOSE_FAST, CalorieGoalType.LOSE -> 1.8
            CalorieGoalType.MAINTAIN -> 1.6
            CalorieGoalType.GAIN, CalorieGoalType.GAIN_FAST -> 1.8
        }
        val proteinGoal = (safeW * proteinPerKg).roundToInt().coerceIn(50, 350)
        val fatGoal = ((target * 0.25) / 9.0).roundToInt().coerceIn(30, 180)
        val remainingCals = (target - (proteinGoal * 4) - (fatGoal * 9)).coerceAtLeast(160)
        val carbsGoal = (remainingCals / 4.0).roundToInt().coerceIn(40, 800)
        val fiberGoal = ((target / 1000.0) * 14.0).roundToInt().coerceIn(20, 60)

        return MaintenanceResult(
            bmr = bmr,
            maintenanceCalories = tdee,
            targetCalories = target,
            proteinGoalG = proteinGoal,
            carbsGoalG = carbsGoal,
            fatGoalG = fatGoal,
            fiberGoalG = fiberGoal,
            ironGoalMg = if (sex == BiologicalSex.FEMALE) 18.0 else 8.0,
            potassiumGoalMg = if (sex == BiologicalSex.FEMALE) 2600 else 3400,
        )
    }

    fun calculateForGrams(item: FoodDatabaseItem, grams: Double): CalculatedNutrition {
        val factor = grams.coerceIn(1.0, 5000.0) / 100.0
        fun r1(v: Double) = ((v * factor) * 10.0).roundToInt() / 10.0
        return CalculatedNutrition(
            calories = (item.caloriesPer100g * factor).roundToInt().coerceIn(0, 5000),
            proteinG = (item.proteinPer100g * factor).roundToInt().coerceIn(0, 500),
            carbsG = (item.carbsPer100g * factor).roundToInt().coerceIn(0, 1000),
            fatG = (item.fatPer100g * factor).roundToInt().coerceIn(0, 500),
            fiberG = r1(item.fiberPer100g).coerceIn(0.0, 200.0),
            sugarG = r1(item.sugarPer100g).coerceIn(0.0, 500.0),
            sodiumMg = (item.sodiumMgPer100g * factor).roundToInt().coerceIn(0, 20000),
            potassiumMg = (item.potassiumMgPer100g * factor).roundToInt().coerceIn(0, 20000),
            calciumMg = (item.calciumMgPer100g * factor).roundToInt().coerceIn(0, 10000),
            ironMg = r1(item.ironMgPer100g).coerceIn(0.0, 200.0),
            vitaminCMg = r1(item.vitaminCMgPer100g).coerceIn(0.0, 5000.0),
            vitaminDMcg = r1(item.vitaminDMcgPer100g).coerceIn(0.0, 500.0),
            grams = ((grams * 10.0).roundToInt() / 10.0).coerceIn(1.0, 5000.0),
            highlights = item.keyNutrients,
        )
    }
}

data class CalculatedNutrition(
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val fiberG: Double,
    val sugarG: Double,
    val sodiumMg: Int,
    val potassiumMg: Int,
    val calciumMg: Int,
    val ironMg: Double,
    val vitaminCMg: Double,
    val vitaminDMcg: Double,
    val grams: Double,
    val highlights: List<String>,
)

/**
 * Per-100g nutrition reference entry covering macros, key micronutrients, and natural serving size.
 */
data class FoodDatabaseItem(
    val id: String,
    val name: String,
    val category: String,
    val defaultMealType: MealType,
    val unitName: String,
    val gramsPerUnit: Double,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val fiberPer100g: Double,
    val sugarPer100g: Double,
    val sodiumMgPer100g: Double,
    val potassiumMgPer100g: Double,
    val calciumMgPer100g: Double,
    val ironMgPer100g: Double,
    val vitaminCMgPer100g: Double,
    val vitaminDMcgPer100g: Double,
    val keyNutrients: List<String>,
    val aliases: List<String> = emptyList(),
)

object FoodDatabase {
    private val coreGlobal: List<FoodDatabaseItem> = listOf(
        // Proteins & Seafood
        FoodDatabaseItem("chicken_breast", "Chicken Breast (cooked)", "Protein", MealType.LUNCH, "breast", 120.0, 165.0, 31.0, 0.0, 3.6, 0.0, 0.0, 74.0, 256.0, 15.0, 1.0, 0.0, 0.1, listOf("Lean Protein", "Niacin (B3)", "Vitamin B6", "Selenium"), listOf("chicken", "poultry", "grilled chicken")),
        FoodDatabaseItem("egg_boiled", "Egg (boiled)", "Protein", MealType.BREAKFAST, "egg", 50.0, 155.0, 12.6, 1.1, 10.6, 0.0, 1.1, 124.0, 126.0, 50.0, 1.2, 0.0, 2.2, listOf("Complete Protein", "Vitamin D", "Vitamin B12", "Choline"), listOf("eggs", "anda", "boiled egg")),
        FoodDatabaseItem("egg_white", "Egg White", "Protein", MealType.BREAKFAST, "white", 33.0, 52.0, 10.9, 0.7, 0.2, 0.0, 0.7, 166.0, 163.0, 7.0, 0.1, 0.0, 0.0, listOf("Pure Protein", "Low Fat", "Riboflavin (B2)")),
        FoodDatabaseItem("egg_omelette", "Egg Omelette (plain)", "Protein", MealType.BREAKFAST, "omelette", 110.0, 184.0, 12.0, 1.0, 14.5, 0.0, 0.8, 280.0, 130.0, 56.0, 1.4, 0.0, 2.0, listOf("Complete Protein", "Vitamin D", "Choline")),
        FoodDatabaseItem("tofu", "Tofu (firm)", "Protein", MealType.DINNER, "block", 100.0, 144.0, 15.8, 2.8, 8.7, 2.3, 0.6, 14.0, 237.0, 350.0, 2.7, 0.1, 0.0, listOf("Plant Protein", "Calcium", "Iron", "Magnesium")),
        FoodDatabaseItem("salmon", "Salmon (cooked)", "Protein", MealType.DINNER, "fillet", 140.0, 208.0, 20.4, 0.0, 13.4, 0.0, 0.0, 59.0, 363.0, 15.0, 0.8, 0.0, 13.1, listOf("Omega-3", "Vitamin D", "Vitamin B12", "Potassium"), listOf("fish")),
        FoodDatabaseItem("tuna", "Tuna (canned in water)", "Protein", MealType.LUNCH, "can", 140.0, 116.0, 25.5, 0.0, 0.8, 0.0, 0.0, 247.0, 237.0, 11.0, 1.3, 0.0, 1.7, listOf("Lean Protein", "Vitamin D", "Selenium", "Omega-3"), listOf("fish")),
        FoodDatabaseItem("prawns", "Prawns / Shrimp (cooked)", "Protein", MealType.DINNER, "serving", 100.0, 99.0, 24.0, 0.2, 0.3, 0.0, 0.0, 111.0, 259.0, 70.0, 0.5, 0.0, 0.1, listOf("Lean Protein", "Selenium", "Vitamin B12"), listOf("shrimp", "jhinga", "seafood")),
        FoodDatabaseItem("turkey_breast", "Turkey Breast (roasted)", "Protein", MealType.LUNCH, "serving", 100.0, 135.0, 30.0, 0.0, 0.7, 0.0, 0.0, 55.0, 290.0, 11.0, 0.7, 0.0, 0.0, listOf("Lean Protein", "Niacin", "Selenium")),
        FoodDatabaseItem("beef_lean", "Lean Beef Steak (cooked)", "Protein", MealType.DINNER, "serving", 120.0, 217.0, 26.1, 0.0, 11.8, 0.0, 0.0, 62.0, 318.0, 18.0, 2.6, 0.0, 0.1, listOf("Iron", "Zinc", "Vitamin B12", "Protein")),
        FoodDatabaseItem("whey_protein", "Whey Protein Powder", "Protein", MealType.SNACK, "scoop", 30.0, 400.0, 80.0, 8.0, 4.0, 1.0, 4.0, 250.0, 480.0, 420.0, 0.7, 0.0, 0.0, listOf("Fast Protein", "BCAAs", "Calcium"), listOf("protein shake", "whey", "shake")),
        FoodDatabaseItem("dal", "Dal / Lentils (cooked)", "Protein", MealType.LUNCH, "bowl", 200.0, 116.0, 9.0, 20.1, 0.4, 7.9, 1.8, 2.0, 369.0, 19.0, 3.3, 1.5, 0.0, listOf("Iron", "Fiber", "Folate (B9)", "Plant Protein"), listOf("lentil", "moong", "toor", "masoor")),
        FoodDatabaseItem("chickpeas", "Chickpeas / Chana (cooked)", "Protein", MealType.LUNCH, "cup", 164.0, 164.0, 8.9, 27.4, 2.6, 7.6, 4.8, 7.0, 291.0, 49.0, 2.9, 1.3, 0.0, listOf("Fiber", "Iron", "Folate", "Magnesium"), listOf("chana", "chole", "garbanzo")),
        FoodDatabaseItem("edamame", "Edamame (boiled)", "Protein", MealType.SNACK, "cup", 155.0, 121.0, 11.9, 8.9, 5.2, 5.2, 2.2, 6.0, 436.0, 63.0, 2.3, 6.1, 0.0, listOf("Complete Protein", "Fiber", "Folate", "Iron")),
        FoodDatabaseItem("soya_chunks", "Soy Chunks (cooked)", "Protein", MealType.DINNER, "cup", 100.0, 125.0, 19.0, 12.0, 0.5, 4.5, 1.0, 10.0, 460.0, 120.0, 5.2, 0.0, 0.0, listOf("High Protein", "Iron", "Calcium", "Fiber"), listOf("soy", "soybean", "nutrela")),

        // Grains & Staples
        FoodDatabaseItem("white_rice", "White Rice (cooked)", "Grains", MealType.LUNCH, "bowl", 180.0, 130.0, 2.7, 28.2, 0.3, 0.4, 0.1, 1.0, 35.0, 10.0, 0.2, 0.0, 0.0, listOf("Quick Energy", "Carbs", "Low Sodium"), listOf("rice", "chawal", "steamed rice")),
        FoodDatabaseItem("brown_rice", "Brown Rice (cooked)", "Grains", MealType.LUNCH, "bowl", 195.0, 112.0, 2.6, 23.5, 0.9, 1.8, 0.4, 5.0, 43.0, 10.0, 0.4, 0.0, 0.0, listOf("Whole Grain", "Magnesium", "Manganese", "Fiber"), listOf("rice")),
        FoodDatabaseItem("oats", "Oatmeal / Oats (dry)", "Grains", MealType.BREAKFAST, "cup", 40.0, 389.0, 16.9, 66.3, 6.9, 10.6, 0.0, 2.0, 429.0, 54.0, 4.7, 0.0, 0.0, listOf("Beta-Glucan Fiber", "Iron", "Magnesium", "Potassium"), listOf("oatmeal", "porridge")),
        FoodDatabaseItem("bread_wheat", "Whole Wheat Bread", "Grains", MealType.BREAKFAST, "slice", 32.0, 247.0, 13.0, 41.0, 3.4, 7.0, 6.0, 450.0, 248.0, 107.0, 2.5, 0.0, 0.0, listOf("Fiber", "Iron", "Calcium", "B Vitamins"), listOf("toast", "bread", "brown bread")),
        FoodDatabaseItem("quinoa", "Quinoa (cooked)", "Grains", MealType.DINNER, "cup", 185.0, 120.0, 4.4, 21.3, 1.9, 2.8, 0.9, 7.0, 172.0, 17.0, 1.5, 0.0, 0.0, listOf("Complete Protein", "Iron", "Magnesium", "Fiber")),
        FoodDatabaseItem("pasta", "Pasta (cooked)", "Grains", MealType.DINNER, "cup", 140.0, 158.0, 5.8, 30.9, 0.9, 1.8, 0.6, 1.0, 44.0, 7.0, 1.3, 0.0, 0.0, listOf("Carbs", "Iron", "Folate"), listOf("noodles", "spaghetti")),
        FoodDatabaseItem("corn_sweet", "Sweet Corn (boiled)", "Grains", MealType.SNACK, "cup", 145.0, 96.0, 3.4, 21.0, 1.5, 2.4, 4.5, 1.0, 218.0, 3.0, 0.5, 5.5, 0.0, listOf("Fiber", "Lutein", "Potassium"), listOf("bhutta", "makka")),
        FoodDatabaseItem("potato", "Potato (boiled)", "Grains", MealType.LUNCH, "medium", 150.0, 87.0, 1.9, 20.1, 0.1, 1.8, 0.9, 4.0, 379.0, 5.0, 0.3, 13.0, 0.0, listOf("Potassium", "Vitamin C", "Vitamin B6"), listOf("aloo")),
        FoodDatabaseItem("sweet_potato", "Sweet Potato (baked)", "Grains", MealType.DINNER, "medium", 130.0, 90.0, 2.0, 20.7, 0.1, 3.3, 6.5, 36.0, 475.0, 38.0, 0.7, 19.6, 0.0, listOf("Vitamin A", "Potassium", "Vitamin C", "Fiber"), listOf("shakarkandi")),

        // Vegetables
        FoodDatabaseItem("spinach", "Spinach (cooked)", "Vegetables", MealType.DINNER, "cup", 180.0, 23.0, 3.0, 3.8, 0.3, 2.4, 0.4, 70.0, 466.0, 136.0, 3.6, 9.8, 0.0, listOf("Iron", "Calcium", "Vitamin K", "Potassium"), listOf("palak")),
        FoodDatabaseItem("broccoli", "Broccoli (steamed)", "Vegetables", MealType.DINNER, "cup", 156.0, 35.0, 2.4, 7.2, 0.4, 3.3, 1.4, 41.0, 293.0, 40.0, 0.7, 64.9, 0.0, listOf("Vitamin C", "Vitamin K", "Fiber", "Folate")),
        FoodDatabaseItem("cauliflower", "Cauliflower (cooked)", "Vegetables", MealType.DINNER, "cup", 124.0, 23.0, 1.8, 4.1, 0.5, 2.3, 2.1, 15.0, 142.0, 16.0, 0.3, 44.3, 0.0, listOf("Vitamin C", "Vitamin K", "Low Carb"), listOf("gobi")),
        FoodDatabaseItem("cabbage", "Cabbage (raw/cooked)", "Vegetables", MealType.LUNCH, "cup", 89.0, 25.0, 1.3, 5.8, 0.1, 2.5, 3.2, 18.0, 170.0, 40.0, 0.5, 36.6, 0.0, listOf("Vitamin C", "Vitamin K", "Fiber"), listOf("patta gobi")),
        FoodDatabaseItem("carrot", "Carrot (raw)", "Vegetables", MealType.SNACK, "medium", 61.0, 41.0, 0.9, 9.6, 0.2, 2.8, 4.7, 69.0, 320.0, 33.0, 0.3, 5.9, 0.0, listOf("Vitamin A", "Potassium", "Fiber"), listOf("gajar")),
        FoodDatabaseItem("tomato", "Tomato", "Vegetables", MealType.LUNCH, "medium", 123.0, 18.0, 0.9, 3.9, 0.2, 1.2, 2.6, 5.0, 237.0, 10.0, 0.3, 13.7, 0.0, listOf("Lycopene", "Vitamin C", "Potassium"), listOf("tamatar")),
        FoodDatabaseItem("cucumber", "Cucumber", "Vegetables", MealType.LUNCH, "cup", 104.0, 15.0, 0.7, 3.6, 0.1, 0.5, 1.7, 2.0, 147.0, 16.0, 0.3, 2.8, 0.0, listOf("Hydration", "Vitamin K", "Low Calorie"), listOf("kheera")),
        FoodDatabaseItem("beetroot", "Beetroot (cooked)", "Vegetables", MealType.LUNCH, "cup", 136.0, 44.0, 1.7, 10.0, 0.2, 2.0, 8.0, 77.0, 305.0, 16.0, 0.8, 3.6, 0.0, listOf("Nitrates", "Folate", "Potassium"), listOf("chukandar")),
        FoodDatabaseItem("bell_pepper", "Bell Pepper / Capsicum", "Vegetables", MealType.DINNER, "cup", 149.0, 31.0, 1.0, 6.0, 0.3, 2.1, 4.2, 4.0, 211.0, 7.0, 0.4, 127.7, 0.0, listOf("Vitamin C", "Vitamin A", "Vitamin B6"), listOf("capsicum", "shimla mirch")),
        FoodDatabaseItem("green_peas", "Green Peas (cooked)", "Vegetables", MealType.LUNCH, "cup", 160.0, 84.0, 5.4, 15.6, 0.2, 5.5, 5.9, 3.0, 271.0, 27.0, 1.5, 14.2, 0.0, listOf("Fiber", "Vitamin C", "Plant Protein"), listOf("matar")),
        FoodDatabaseItem("mushroom", "Mushrooms (cooked)", "Vegetables", MealType.DINNER, "cup", 156.0, 28.0, 2.2, 5.3, 0.5, 2.2, 2.3, 6.0, 396.0, 6.0, 1.7, 4.0, 0.7, listOf("Vitamin D", "Potassium", "Selenium", "B Vitamins")),
        FoodDatabaseItem("onion", "Onion (raw)", "Vegetables", MealType.LUNCH, "medium", 110.0, 40.0, 1.1, 9.3, 0.1, 1.7, 4.2, 4.0, 146.0, 23.0, 0.2, 7.4, 0.0, listOf("Quercetin", "Vitamin C", "Prebiotics"), listOf("pyaz")),
        FoodDatabaseItem("bottle_gourd", "Bottle Gourd (Lauki cooked)", "Vegetables", MealType.LUNCH, "bowl", 150.0, 15.0, 0.6, 3.7, 0.1, 1.2, 1.8, 2.0, 170.0, 26.0, 0.2, 8.5, 0.0, listOf("Hydration", "Low Calorie", "Light Digestion"), listOf("lauki", "ghiya", "doodhi")),

        // Dairy, Fats & Global Foods
        FoodDatabaseItem("greek_yogurt", "Greek Yogurt (plain)", "Dairy", MealType.SNACK, "cup", 170.0, 73.0, 10.0, 3.6, 1.9, 0.0, 3.2, 36.0, 141.0, 110.0, 0.1, 0.0, 0.0, listOf("Probiotics", "Protein", "Calcium", "Vitamin B12"), listOf("yogurt")),
        FoodDatabaseItem("curd", "Plain Curd / Dahi", "Dairy", MealType.LUNCH, "bowl", 150.0, 61.0, 3.5, 4.7, 3.3, 0.0, 4.7, 46.0, 155.0, 121.0, 0.1, 0.5, 0.1, listOf("Calcium", "Probiotics", "Vitamin B12"), listOf("yogurt", "dahi")),
        FoodDatabaseItem("milk_whole", "Whole Milk", "Dairy", MealType.BREAKFAST, "cup", 244.0, 61.0, 3.2, 4.8, 3.3, 0.0, 5.1, 43.0, 132.0, 113.0, 0.0, 0.0, 1.3, listOf("Calcium", "Vitamin D", "Vitamin B12", "Protein"), listOf("doodh", "milk")),
        FoodDatabaseItem("milk_skim", "Skim / Low-Fat Milk", "Dairy", MealType.BREAKFAST, "cup", 245.0, 34.0, 3.4, 5.0, 0.1, 0.0, 5.1, 42.0, 156.0, 122.0, 0.0, 0.0, 1.2, listOf("Calcium", "Vitamin D", "Protein")),
        FoodDatabaseItem("cheese_cheddar", "Cheddar Cheese", "Dairy", MealType.SNACK, "slice", 28.0, 403.0, 24.9, 1.3, 33.1, 0.0, 0.5, 621.0, 98.0, 721.0, 0.7, 0.0, 0.6, listOf("High Calcium", "Protein", "Vitamin B12", "Zinc")),
        FoodDatabaseItem("mozzarella", "Mozzarella Cheese", "Dairy", MealType.DINNER, "slice", 28.0, 280.0, 28.0, 3.1, 17.0, 0.0, 1.0, 627.0, 76.0, 505.0, 0.4, 0.0, 0.4, listOf("High Calcium", "High Protein")),
        FoodDatabaseItem("peanut_butter", "Peanut Butter", "Snacks", MealType.BREAKFAST, "tbsp", 16.0, 588.0, 25.1, 20.0, 50.4, 6.0, 9.2, 426.0, 649.0, 43.0, 1.9, 0.0, 0.0, listOf("Healthy Fats", "Protein", "Niacin", "Potassium")),
        FoodDatabaseItem("olive_oil", "Olive Oil", "Snacks", MealType.DINNER, "tbsp", 14.0, 884.0, 0.0, 0.0, 100.0, 0.0, 0.0, 2.0, 1.0, 1.0, 0.6, 0.0, 0.0, listOf("Monounsaturated Fat", "Vitamin E", "Vitamin K")),
        FoodDatabaseItem("ghee", "Ghee (clarified butter)", "Dairy", MealType.LUNCH, "tsp", 5.0, 900.0, 0.0, 0.0, 100.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, listOf("Vitamin A", "Vitamin E", "Healthy Fat")),
        FoodDatabaseItem("honey", "Raw Honey", "Snacks", MealType.BREAKFAST, "tbsp", 21.0, 304.0, 0.3, 82.4, 0.0, 0.2, 82.1, 4.0, 52.0, 6.0, 0.4, 0.5, 0.0, listOf("Quick Energy", "Antioxidants"), listOf("shahad")),
        FoodDatabaseItem("jaggery", "Jaggery (Gur)", "Snacks", MealType.SNACK, "piece", 20.0, 383.0, 0.4, 98.0, 0.1, 0.0, 90.0, 30.0, 105.0, 40.0, 11.0, 0.0, 0.0, listOf("High Iron", "Potassium", "Natural Sweetener"), listOf("gur", "gud")),
        FoodDatabaseItem("dark_chocolate", "Dark Chocolate (70%)", "Snacks", MealType.SNACK, "square", 10.0, 598.0, 7.8, 45.9, 42.6, 10.9, 24.0, 20.0, 715.0, 73.0, 11.9, 0.0, 0.0, listOf("High Iron", "Magnesium", "Antioxidants")),

        // Global Fast & Popular Meals
        FoodDatabaseItem("gl_pizza_cheese", "Cheese Pizza", "Global", MealType.DINNER, "slice", 107.0, 266.0, 11.0, 33.0, 10.0, 2.3, 3.6, 598.0, 172.0, 188.0, 2.5, 1.4, 0.0, listOf("Calcium", "Protein", "Iron")),
        FoodDatabaseItem("gl_burger_chicken", "Grilled Chicken Burger", "Global", MealType.LUNCH, "burger", 190.0, 218.0, 14.5, 22.0, 7.8, 1.8, 4.0, 520.0, 210.0, 68.0, 1.6, 3.2, 0.0, listOf("Protein", "Iron", "B Vitamins")),
        FoodDatabaseItem("gl_sandwich_veg", "Veg Grilled Sandwich", "Global", MealType.SNACK, "sandwich", 150.0, 212.0, 7.2, 27.5, 8.2, 3.0, 3.5, 440.0, 195.0, 96.0, 1.6, 6.0, 0.0, listOf("Fiber", "Calcium", "Vitamin C")),
        FoodDatabaseItem("gl_sushi_salmon", "Salmon Sushi Roll", "Global", MealType.DINNER, "roll", 200.0, 148.0, 6.2, 24.0, 3.0, 1.4, 3.5, 410.0, 150.0, 18.0, 0.6, 1.5, 3.8, listOf("Omega-3", "Vitamin D", "Iodine")),
        FoodDatabaseItem("gl_hummus", "Hummus", "Global", MealType.SNACK, "tbsp", 15.0, 166.0, 7.9, 14.3, 9.6, 6.0, 0.3, 379.0, 228.0, 38.0, 2.4, 0.0, 0.0, listOf("Fiber", "Healthy Fats", "Iron", "Folate")),
        FoodDatabaseItem("gl_fried_rice", "Veg Fried Rice", "Global", MealType.DINNER, "bowl", 220.0, 163.0, 3.8, 25.4, 5.2, 1.8, 1.6, 480.0, 120.0, 18.0, 0.9, 3.5, 0.0, listOf("Quick Energy", "Fiber", "Iron"), listOf("chinese", "noodles")),
        FoodDatabaseItem("gl_noodles", "Veg Hakka Noodles", "Global", MealType.DINNER, "bowl", 220.0, 178.0, 4.8, 26.5, 5.8, 2.4, 2.2, 520.0, 138.0, 22.0, 1.1, 8.0, 0.0, listOf("Carbs", "Vitamin C", "Iron"), listOf("chowmein", "chinese")),

        // Drinks
        FoodDatabaseItem("coconut_water", "Coconut Water", "Drinks", MealType.SNACK, "cup", 240.0, 19.0, 0.7, 3.7, 0.2, 1.1, 2.6, 105.0, 250.0, 24.0, 0.3, 2.4, 0.0, listOf("Potassium", "Electrolytes", "Hydration"), listOf("nariyal pani")),
        FoodDatabaseItem("coffee_black", "Black Coffee", "Drinks", MealType.BREAKFAST, "cup", 240.0, 2.0, 0.1, 0.0, 0.0, 0.0, 0.0, 2.0, 49.0, 2.0, 0.0, 0.0, 0.0, listOf("Antioxidants", "Caffeine", "Zero Sugar")),
        FoodDatabaseItem("green_tea", "Green Tea (unsweetened)", "Drinks", MealType.SNACK, "cup", 240.0, 1.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 8.0, 0.0, 0.0, 0.0, 0.0, listOf("EGCG Antioxidants", "Zero Calories")),
        FoodDatabaseItem("orange_juice", "Fresh Orange Juice", "Drinks", MealType.BREAKFAST, "glass", 240.0, 45.0, 0.7, 10.4, 0.2, 0.2, 8.4, 1.0, 200.0, 11.0, 0.2, 50.0, 0.0, listOf("Vitamin C", "Potassium", "Folate")),
        FoodDatabaseItem("almond_milk", "Almond Milk (unsweetened)", "Drinks", MealType.BREAKFAST, "cup", 240.0, 15.0, 0.6, 0.6, 1.2, 0.3, 0.0, 72.0, 35.0, 188.0, 0.3, 0.0, 1.0, listOf("Calcium", "Vitamin D", "Vitamin E", "Low Calorie")),
    )

    val all: List<FoodDatabaseItem> by lazy {
        (IndianFoodsCatalog.all + FruitsAndDryFruitsCatalog.all + coreGlobal)
            .distinctBy { it.name.lowercase() }
    }

    val categories: List<String> = listOf(
        "All", "Indian", "Fruit", "Dry Fruits", "Protein", "Grains", "Vegetables", "Dairy", "Global", "Snacks", "Drinks",
    )

    fun search(query: String, category: String = "All", limit: Int = 30): List<FoodDatabaseItem> {
        val pool = if (category == "All") all else all.filter { it.category.equals(category, ignoreCase = true) }
        val q = query.trim().lowercase()
        if (q.isEmpty()) return pool.take(limit)
        return pool.filter { item ->
            item.name.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.aliases.any { it.lowercase().contains(q) } ||
                item.keyNutrients.any { it.lowercase().contains(q) }
        }.sortedBy { item ->
            when {
                item.name.lowercase().startsWith(q) -> 0
                item.aliases.any { it.lowercase().startsWith(q) } -> 1
                else -> 2
            }
        }.take(limit)
    }
}
