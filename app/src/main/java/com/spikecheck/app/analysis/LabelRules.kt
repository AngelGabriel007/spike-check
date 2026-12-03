package com.spikecheck.app.analysis

import com.spikecheck.app.data.Confidence
import com.spikecheck.app.data.Impact
import com.spikecheck.app.data.Quality
import com.spikecheck.app.data.Source
import com.spikecheck.app.data.Verdict
import com.spikecheck.app.data.WatchIngredient
import kotlin.math.roundToInt

/**
 * Offline verdict for a barcode product, used when there is no API key or no
 * connection. It follows simple, explainable rules based on UK front-of-pack
 * thresholds (per 100g) and on which nutrients speed up or slow down
 * blood-sugar rises. The AI verdict is preferred when available.
 */
object LabelRules {

    /** Ingredient names that usually mean fast sugar or refined starch, plus a short reason. */
    private val watchList = listOf(
        "glucose-fructose syrup" to "A liquid sugar that is absorbed very quickly.",
        "glucose syrup" to "Pure glucose: one of the fastest sugars to raise blood sugar.",
        "high fructose corn syrup" to "Concentrated added sugar.",
        "dextrose" to "Another name for glucose.",
        "maltodextrin" to "A processed starch that raises blood sugar even faster than table sugar.",
        "invert sugar" to "Added sugar syrup.",
        "corn syrup" to "Added sugar syrup.",
        "honey" to "Still an added sugar.",
        "sugar" to "Added sugar.",
        "wheat flour" to "Refined white flour digests quickly.",
        "white rice" to "High glycaemic index.",
        "potato starch" to "Refined starch digests quickly.",
        "modified starch" to "Refined starch digests quickly.",
        "hydrogenated" to "May contain trans fats.",
        "palm oil" to "High in saturated fat.",
    )

    fun watchIngredients(ingredients: String?): List<WatchIngredient> {
        if (ingredients.isNullOrBlank()) return emptyList()
        val text = ingredients.lowercase()
        val found = mutableListOf<WatchIngredient>()
        for ((term, reason) in watchList) {
            // Skip "sugar" when a more specific sugar has already been matched.
            if (term == "sugar" && found.any { "sugar" in it.name.lowercase() || "syrup" in it.name.lowercase() }) continue
            // "wholemeal wheat flour" is fine; only flag plain wheat flour.
            if (term == "wheat flour" && ("wholemeal wheat flour" in text || "whole wheat flour" in text) &&
                text.split("wheat flour").size <= 2) continue
            if (term in text) found += WatchIngredient(term.replaceFirstChar { it.uppercase() }, reason)
            if (found.size == 3) break
        }
        return found
    }

    fun verdict(p: Product): Verdict {
        val sugars = p.sugars100 ?: 0.0
        val carbs = p.carbs100 ?: 0.0
        val fibre = p.fibre100 ?: 0.0
        val protein = p.protein100 ?: 0.0
        val satFat = p.satFat100 ?: 0.0
        val salt = p.salt100 ?: 0.0
        // Net "fast" carbs: carbs not balanced by fibre and protein.
        val buffered = fibre * 2 + protein * 0.5

        val impact = when {
            carbs <= 10 -> Impact.LOW
            sugars >= 22.5 || (carbs >= 55 && fibre < 3) -> Impact.HIGH
            carbs - buffered <= 25 -> Impact.LOW
            else -> Impact.MEDIUM
        }
        val impactReason = when (impact) {
            Impact.LOW -> if (carbs <= 10) "Very few carbohydrates (${carbs.fmt()}g per 100g)."
                else "Carbs are balanced by fibre (${fibre.fmt()}g) and protein (${protein.fmt()}g)."
            Impact.HIGH -> if (sugars >= 22.5) "High in sugar: ${sugars.fmt()}g per 100g."
                else "Mostly fast carbohydrate (${carbs.fmt()}g per 100g) with little fibre."
            Impact.MEDIUM -> "Moderate carbs (${carbs.fmt()}g per 100g, ${sugars.fmt()}g sugar)."
        }

        val quality = when {
            impact == Impact.HIGH || satFat > 5 || salt > 1.5 -> Quality.LIMIT
            impact == Impact.LOW && fibre >= 3 && satFat <= 1.5 -> Quality.GOOD
            else -> Quality.OK
        }
        val qualityReason = when {
            quality == Quality.GOOD -> "Good fibre and low in saturated fat."
            satFat > 5 -> "High in saturated fat (${satFat.fmt()}g per 100g)."
            salt > 1.5 -> "High in salt (${salt.fmt()}g per 100g)."
            impact == Impact.HIGH -> "Likely to spike blood sugar; best as an occasional food."
            else -> "Fine in sensible portions."
        }

        val perServing = p.kcalServing ?: p.servingGrams?.let { g -> p.kcal100?.times(g / 100) }
        val kcal = (perServing ?: p.kcal100 ?: 0.0).roundToInt()
        val portion = when {
            perServing != null -> p.servingSize ?: "1 serving"
            else -> "100g (no serving size on record)"
        }

        return Verdict(
            name = p.displayName,
            portion = portion,
            caloriesLow = kcal,
            caloriesHigh = kcal,
            confidence = if (p.kcal100 != null) Confidence.HIGH else Confidence.LOW,
            bloodSugarImpact = impact,
            bloodSugarReason = impactReason,
            watchIngredients = watchIngredients(p.ingredients),
            quality = quality,
            qualityReason = qualityReason,
            source = Source.BARCODE,
            barcode = p.barcode,
        )
    }

    private fun Double.fmt(): String = if (this % 1.0 == 0.0) toInt().toString() else "%.1f".format(this)
}
