package com.spikecheck.app.analysis

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Nutrition facts for a packaged product. Values are per 100g unless stated. */
data class Product(
    val barcode: String,
    val name: String,
    val brand: String?,
    val ingredients: String?,
    val servingSize: String?,
    val servingGrams: Double?,
    val kcal100: Double?,
    val kcalServing: Double?,
    val carbs100: Double?,
    val sugars100: Double?,
    val fibre100: Double?,
    val protein100: Double?,
    val fat100: Double?,
    val satFat100: Double?,
    val salt100: Double?,
) {
    val displayName: String get() = listOfNotNull(brand?.takeIf { it.isNotBlank() }, name).joinToString(" ")

    fun asPromptText(): String = buildString {
        appendLine("Product: $displayName (barcode $barcode)")
        servingSize?.let { appendLine("Serving size: $it") }
        appendLine("Per 100g: energy ${kcal100 ?: "?"} kcal, carbohydrate ${carbs100 ?: "?"}g, " +
            "of which sugars ${sugars100 ?: "?"}g, fibre ${fibre100 ?: "?"}g, protein ${protein100 ?: "?"}g, " +
            "fat ${fat100 ?: "?"}g, of which saturates ${satFat100 ?: "?"}g, salt ${salt100 ?: "?"}g")
        kcalServing?.let { appendLine("Energy per serving: $it kcal") }
        appendLine("Ingredients: ${ingredients ?: "not listed"}")
    }
}

/**
 * Looks up barcodes in Open Food Facts, a free, open product database with
 * good UK coverage. African-store products are often missing; the app then
 * asks for a photo of the label instead.
 */
class OpenFoodFacts(
    private val http: OkHttpClient = OkHttpClient.Builder().callTimeout(8, TimeUnit.SECONDS).build(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun lookup(barcode: String): Product? = withContext(Dispatchers.IO) {
        val fields = "product_name,product_name_en,brands,ingredients_text_en,ingredients_text," +
            "serving_size,serving_quantity,nutriments"
        val request = Request.Builder()
            .url("https://world.openfoodfacts.org/api/v2/product/$barcode.json?fields=$fields")
            .header("User-Agent", "SpikeCheck/0.1 (Android)")
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val root = json.parseToJsonElement(response.body?.string() ?: return@withContext null).jsonObject
            if (root["status"]?.jsonPrimitive?.intOrNull != 1) return@withContext null
            val p = root["product"]?.jsonObject ?: return@withContext null
            val n = p["nutriments"]?.jsonObject ?: JsonObject(emptyMap())
            fun str(key: String) = p[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            fun num(key: String) = n[key]?.jsonPrimitive?.doubleOrNull
            Product(
                barcode = barcode,
                name = str("product_name_en") ?: str("product_name") ?: "Unknown product",
                brand = str("brands")?.split(',')?.firstOrNull()?.trim(),
                ingredients = str("ingredients_text_en") ?: str("ingredients_text"),
                servingSize = str("serving_size"),
                servingGrams = p["serving_quantity"]?.jsonPrimitive?.doubleOrNull,
                kcal100 = num("energy-kcal_100g"),
                kcalServing = num("energy-kcal_serving"),
                carbs100 = num("carbohydrates_100g"),
                sugars100 = num("sugars_100g"),
                fibre100 = num("fiber_100g"),
                protein100 = num("proteins_100g"),
                fat100 = num("fat_100g"),
                satFat100 = num("saturated-fat_100g"),
                salt100 = num("salt_100g"),
            )
        }
    }
}
