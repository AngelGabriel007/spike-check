package com.spikecheck.app.data

import kotlinx.serialization.Serializable

/** How the food was identified. Barcode and label are more accurate than a photo. */
@Serializable
enum class Source { BARCODE, LABEL, PHOTO, DISH }

@Serializable
enum class Impact { LOW, MEDIUM, HIGH }

@Serializable
enum class Quality { GOOD, OK, LIMIT }

@Serializable
enum class Confidence { HIGH, MEDIUM, LOW }

@Serializable
data class WatchIngredient(
    val name: String,
    val reason: String,
)

/**
 * The verdict card's content. Calories are a range: for barcodes and labels
 * the range is narrow (or equal), for meal photos it is deliberately wide.
 */
@Serializable
data class Verdict(
    val name: String,
    val portion: String,
    val caloriesLow: Int,
    val caloriesHigh: Int,
    val confidence: Confidence,
    val bloodSugarImpact: Impact,
    val bloodSugarReason: String,
    val watchIngredients: List<WatchIngredient>,
    val quality: Quality,
    val qualityReason: String,
    val source: Source,
    val barcode: String? = null,
) {
    /** The single number logged against the daily budget: the middle of the range. */
    val caloriesEstimate: Int get() = (caloriesLow + caloriesHigh) / 2

    /** "Find cheaper" only makes sense for packaged products. */
    val isPackaged: Boolean get() = source == Source.BARCODE || source == Source.LABEL
}
