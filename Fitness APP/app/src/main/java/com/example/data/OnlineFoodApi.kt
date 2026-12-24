package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Live keyless food nutrition search powered by the public Open Food Facts API.
 * Fetches real per-100g calories, macros, fiber, sugar, sodium, potassium, calcium, iron,
 * vitamin C, and vitamin D for any food available on the internet.
 */
object OnlineFoodApi {

    suspend fun searchFoods(query: String, limit: Int = 12): Result<List<FoodDatabaseItem>> =
        withContext(Dispatchers.IO) {
            val cleanQuery = query.trim()
            if (cleanQuery.length < 2) {
                return@withContext Result.success(emptyList())
            }
            var connection: HttpURLConnection? = null
            try {
                val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
                val url = URL(
                    "https://world.openfoodfacts.org/cgi/search.pl" +
                        "?search_terms=$encoded" +
                        "&search_simple=1&action=process&json=1&page_size=$limit" +
                        "&fields=code,product_name,brands,serving_quantity,nutriments"
                )

                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 12_000
                    setRequestProperty("User-Agent", "PulseFitAndroid/1.0 (https://pulsefit.app)")
                    setRequestProperty("Accept", "application/json")
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("Food database returned HTTP $code")
                    )
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val products = root.optJSONArray("products")
                    ?: return@withContext Result.success(emptyList())

                val results = mutableListOf<FoodDatabaseItem>()
                val seenNames = mutableSetOf<String>()

                for (i in 0 until products.length()) {
                    val obj = products.optJSONObject(i) ?: continue
                    val rawName = obj.optString("product_name").trim()
                    if (rawName.isBlank()) continue
                    val brand = obj.optString("brands").trim()
                    val displayName = if (brand.isNotBlank() && !rawName.contains(brand, ignoreCase = true)) {
                        "$rawName (${brand.substringBefore(',').trim()})"
                    } else {
                        rawName
                    }.take(90)

                    val dedupKey = displayName.lowercase(Locale.US)
                    if (!seenNames.add(dedupKey)) continue

                    val n = obj.optJSONObject("nutriments") ?: continue
                    val kcal = readDouble(n, "energy-kcal_100g")
                        ?: readDouble(n, "energy_100g")?.div(4.184)
                        ?: continue
                    if (kcal < 0.0 || kcal > 950.0) continue

                    val protein = readDouble(n, "proteins_100g")?.coerceIn(0.0, 100.0) ?: 0.0
                    val carbs = readDouble(n, "carbohydrates_100g")?.coerceIn(0.0, 100.0) ?: 0.0
                    val fat = readDouble(n, "fat_100g")?.coerceIn(0.0, 100.0) ?: 0.0
                    val fiber = readDouble(n, "fiber_100g")?.coerceIn(0.0, 100.0) ?: 0.0
                    val sugar = readDouble(n, "sugars_100g")?.coerceIn(0.0, 100.0) ?: 0.0

                    // Open Food Facts stores mineral/vitamin values in grams per 100g
                    val sodiumMg = (readDouble(n, "sodium_100g")?.times(1000.0) ?: 0.0).coerceIn(0.0, 10000.0)
                    val potassiumMg = (readDouble(n, "potassium_100g")?.times(1000.0) ?: 0.0).coerceIn(0.0, 10000.0)
                    val calciumMg = (readDouble(n, "calcium_100g")?.times(1000.0) ?: 0.0).coerceIn(0.0, 5000.0)
                    val ironMg = (readDouble(n, "iron_100g")?.times(1000.0) ?: 0.0).coerceIn(0.0, 100.0)
                    val vitaminCMg = (readDouble(n, "vitamin-c_100g")?.times(1000.0) ?: 0.0).coerceIn(0.0, 2000.0)
                    val vitaminDMcg = (readDouble(n, "vitamin-d_100g")?.times(1_000_000.0) ?: 0.0).coerceIn(0.0, 200.0)

                    val servingGrams = obj.optDouble("serving_quantity", 100.0)
                        .takeIf { !it.isNaN() && it in 5.0..500.0 } ?: 100.0

                    val highlights = buildNutrientHighlights(
                        protein = protein,
                        fiber = fiber,
                        fat = fat,
                        sugar = sugar,
                        potassiumMg = potassiumMg,
                        calciumMg = calciumMg,
                        ironMg = ironMg,
                        vitaminCMg = vitaminCMg,
                        vitaminDMcg = vitaminDMcg,
                        sodiumMg = sodiumMg,
                    )

                    val productCode = obj.optString("code").ifBlank { i.toString() }
                    results.add(
                        FoodDatabaseItem(
                            id = "web_$productCode",
                            name = displayName,
                            category = "Online",
                            defaultMealType = MealType.LUNCH,
                            unitName = "serving",
                            gramsPerUnit = servingGrams,
                            caloriesPer100g = kcal,
                            proteinPer100g = protein,
                            carbsPer100g = carbs,
                            fatPer100g = fat,
                            fiberPer100g = fiber,
                            sugarPer100g = sugar,
                            sodiumMgPer100g = sodiumMg,
                            potassiumMgPer100g = potassiumMg,
                            calciumMgPer100g = calciumMg,
                            ironMgPer100g = ironMg,
                            vitaminCMgPer100g = vitaminCMg,
                            vitaminDMcgPer100g = vitaminDMcg,
                            keyNutrients = highlights,
                        )
                    )
                }

                Result.success(results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                connection?.disconnect()
            }
        }

    private fun readDouble(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val value = obj.optDouble(key, Double.NaN)
        return if (value.isNaN() || value.isInfinite()) null else value
    }

    private fun buildNutrientHighlights(
        protein: Double,
        fiber: Double,
        fat: Double,
        sugar: Double,
        potassiumMg: Double,
        calciumMg: Double,
        ironMg: Double,
        vitaminCMg: Double,
        vitaminDMcg: Double,
        sodiumMg: Double,
    ): List<String> {
        val tags = mutableListOf<String>()
        if (protein >= 15.0) tags.add("High Protein") else if (protein >= 8.0) tags.add("Protein")
        if (fiber >= 5.0) tags.add("High Fiber") else if (fiber >= 2.5) tags.add("Fiber")
        if (vitaminCMg >= 15.0) tags.add("Vitamin C")
        if (vitaminDMcg >= 1.0) tags.add("Vitamin D")
        if (ironMg >= 2.0) tags.add("Iron")
        if (calciumMg >= 100.0) tags.add("Calcium")
        if (potassiumMg >= 250.0) tags.add("Potassium")
        if (fat <= 3.0) tags.add("Low Fat")
        if (sugar <= 2.0) tags.add("Low Sugar")
        if (sodiumMg <= 120.0) tags.add("Low Sodium")
        if (tags.isEmpty()) tags.add("Web Data")
        return tags.take(5)
    }
}
