package com.spikecheck.app.analysis

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.models.messages.Base64ImageSource
import com.anthropic.models.messages.ContentBlockParam
import com.anthropic.models.messages.ImageBlockParam
import com.anthropic.models.messages.JsonOutputFormat
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.anthropic.models.messages.StopReason
import com.anthropic.models.messages.TextBlockParam
import com.spikecheck.app.data.Confidence
import com.spikecheck.app.data.Impact
import com.spikecheck.app.data.Quality
import com.spikecheck.app.data.Source
import com.spikecheck.app.data.Verdict
import com.spikecheck.app.data.WatchIngredient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class AnalysisException(message: String) : Exception(message)

/** A weekend treat option, built from the person's own treat list. */
@Serializable
data class TreatIdea(
    val treat: String,
    val portion: String,
    val calories: Int,
    val bloodSugarImpact: Impact,
    val tip: String,
)

@Serializable
data class TreatIdeas(val ideas: List<TreatIdea>)

/**
 * Turns a label photo, meal photo or barcode product into a [Verdict] using Claude.
 *
 * Uses structured outputs so the reply always matches the verdict schema,
 * low effort so a scan comes back in a few seconds, and server-side refusal
 * fallbacks so a rare safety-classifier false positive still gets an answer.
 */
class ClaudeAnalyzer(apiKey: String) {

    private val client: AnthropicClient = AnthropicOkHttpClient.builder().apiKey(apiKey).build()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun analyzeLabel(jpeg: ByteArray): Verdict =
        analyze(Source.LABEL, image = jpeg, text = LABEL_TASK)

    suspend fun analyzeMeal(jpeg: ByteArray, note: String?): Verdict =
        analyze(
            Source.PHOTO,
            image = jpeg,
            text = MEAL_TASK + (note?.takeIf { it.isNotBlank() }?.let { "\nThe person added this note: $it" } ?: ""),
        )

    suspend fun analyzeProduct(product: Product): Verdict =
        analyze(Source.BARCODE, image = null, text = PRODUCT_TASK + "\n\n" + product.asPromptText())
            .copy(barcode = product.barcode)

    suspend fun treatIdeas(treats: List<String>, headroomKcal: Int): List<TreatIdea> {
        val prompt = """
            Suggest 3 weekend treat options for someone managing their weight.
            Their favourite treats: ${treats.joinToString(", ")}.
            They have about $headroomKcal kcal of headroom for the weekend.
            Use only their treats (combining two is fine). Give a realistic UK portion,
            the calories for that portion, the likely blood-sugar impact, and one short,
            practical tip to soften the spike (for example pairing with protein or nuts).
            Keep each option comfortably inside the headroom.
        """.trimIndent()
        val text = call(listOf(textBlock(prompt)), TREAT_SCHEMA)
        return json.decodeFromString<TreatIdeas>(text).ideas
    }

    private suspend fun analyze(source: Source, image: ByteArray?, text: String): Verdict {
        val blocks = buildList {
            if (image != null) add(imageBlock(image))
            add(textBlock(text))
        }
        val raw = json.decodeFromString<RawVerdict>(call(blocks, VERDICT_SCHEMA))
        return raw.toVerdict(source)
    }

    private suspend fun call(blocks: List<ContentBlockParam>, schema: Map<String, Any>): String =
        withContext(Dispatchers.IO) {
            val params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(8000L)
                .system(SYSTEM_PROMPT)
                .addUserMessageOfContentBlockParams(blocks)
                .outputConfig(
                    OutputConfig.builder()
                        .effort(OutputConfig.Effort.LOW)
                        .format(
                            JsonOutputFormat.builder()
                                .schema(JsonOutputFormat.Schema.builder().apply {
                                    schema.forEach { (k, v) -> putAdditionalProperty(k, JsonValue.from(v)) }
                                }.build())
                                .build()
                        )
                        .build()
                )
                // Server-side refusal fallback: route to another model if this one declines.
                .putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
                .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))
                .build()

            val response = client.messages().create(params)
            val stop = response.stopReason().orElse(null)
            if (stop == StopReason.REFUSAL) throw AnalysisException("The AI couldn't analyse this. Try another photo.")
            if (stop == StopReason.MAX_TOKENS) throw AnalysisException("The analysis was cut short. Please try again.")
            response.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString("")
                .ifBlank { throw AnalysisException("No result came back. Please try again.") }
        }

    private fun textBlock(text: String) = ContentBlockParam.ofText(TextBlockParam.builder().text(text).build())

    private fun imageBlock(jpeg: ByteArray) = ContentBlockParam.ofImage(
        ImageBlockParam.builder()
            .source(
                Base64ImageSource.builder()
                    .mediaType(Base64ImageSource.MediaType.IMAGE_JPEG)
                    .data(java.util.Base64.getEncoder().encodeToString(jpeg))
                    .build()
            )
            .build()
    )

    @Serializable
    private data class RawWatch(val name: String, val reason: String)

    @Serializable
    private data class RawVerdict(
        val recognised: Boolean,
        val name: String,
        val portion: String,
        val caloriesLow: Int,
        val caloriesHigh: Int,
        val confidence: Confidence,
        val bloodSugarImpact: Impact,
        val bloodSugarReason: String,
        val watchIngredients: List<RawWatch>,
        val quality: Quality,
        val qualityReason: String,
    ) {
        fun toVerdict(source: Source): Verdict {
            if (!recognised) throw AnalysisException("Couldn't recognise food in that photo. Try a closer, well-lit shot.")
            val low = minOf(caloriesLow, caloriesHigh).coerceAtLeast(0)
            val high = maxOf(caloriesLow, caloriesHigh).coerceAtLeast(0)
            return Verdict(
                name = name,
                portion = portion,
                caloriesLow = low,
                caloriesHigh = high,
                confidence = confidence,
                bloodSugarImpact = bloodSugarImpact,
                bloodSugarReason = bloodSugarReason,
                watchIngredients = watchIngredients.take(3).map { WatchIngredient(it.name, it.reason) },
                quality = quality,
                qualityReason = qualityReason,
                source = source,
            )
        }
    }

    companion object {
        const val MODEL = "claude-opus-5-5"

        private val SYSTEM_PROMPT = """
            You are the nutrition engine of Spike Check, an app for a UK-based Nigerian household
            who want to lose or maintain weight and eat well. They shop at UK supermarkets and
            African stores and eat both British and Nigerian food.

            For each food, judge:
            - Calories for the portion shown or stated, as a low-high range. Use a narrow range
              (or equal values) when a label gives the numbers; for meal photos, allow for hidden
              oil, butter and sauces and be honest about uncertainty.
            - Likely blood-sugar impact (LOW, MEDIUM or HIGH), based on glycaemic index and
              glycaemic load: fast sugars and refined starches raise it; fibre, protein and fat
              slow it. Nobody can measure insulin from a photo, so describe this as the likely
              blood-sugar effect, never as a medical certainty.
            - Up to 3 ingredients worth watching (hidden sugars such as glucose syrup or
              maltodextrin, refined flour, lots of oil, trans fats), each with a short reason.
              Return an empty list if nothing stands out.
            - Overall quality: GOOD (eat freely), OK (fine in sensible portions) or LIMIT
              (occasional food), with a one-sentence reason.

            You know Nigerian dishes well (swallows such as eba, pounded yam, amala and fufu;
            soups such as egusi, efo riro, okra and ogbono; jollof and fried rice; beans, moi moi,
            akara, plantain, puff-puff, chin chin, suya) and typical portions and oil use.

            Write in plain British English for a non-expert. Keep each reason to one short
            sentence. Name the food the way a person would say it. If the image does not show
            food or a food label, set recognised to false and fill other fields with placeholders.
        """.trimIndent()

        private const val LABEL_TASK =
            "This is a photo of a food label (ingredients and/or nutrition panel). Read it and give the verdict " +
                "for one typical serving. If the serving size isn't visible, use a typical UK serving and say so in portion."

        private const val MEAL_TASK =
            "This is a photo of a meal or food about to be eaten. Identify it, estimate the portion shown, and give the verdict."

        private const val PRODUCT_TASK =
            "Give the verdict for one serving of this packaged product, using the database record below. " +
                "If there is no serving size, use a typical UK serving and say so in portion."

        private val VERDICT_SCHEMA: Map<String, Any> = mapOf(
            "type" to "object",
            "additionalProperties" to false,
            "required" to listOf(
                "recognised", "name", "portion", "caloriesLow", "caloriesHigh", "confidence",
                "bloodSugarImpact", "bloodSugarReason", "watchIngredients", "quality", "qualityReason",
            ),
            "properties" to mapOf(
                "recognised" to mapOf("type" to "boolean"),
                "name" to mapOf("type" to "string"),
                "portion" to mapOf("type" to "string", "description" to "e.g. '1 plate, about 300g'"),
                "caloriesLow" to mapOf("type" to "integer"),
                "caloriesHigh" to mapOf("type" to "integer"),
                "confidence" to mapOf("type" to "string", "enum" to listOf("HIGH", "MEDIUM", "LOW")),
                "bloodSugarImpact" to mapOf("type" to "string", "enum" to listOf("LOW", "MEDIUM", "HIGH")),
                "bloodSugarReason" to mapOf("type" to "string"),
                "watchIngredients" to mapOf(
                    "type" to "array",
                    "items" to mapOf(
                        "type" to "object",
                        "additionalProperties" to false,
                        "required" to listOf("name", "reason"),
                        "properties" to mapOf(
                            "name" to mapOf("type" to "string"),
                            "reason" to mapOf("type" to "string"),
                        ),
                    ),
                ),
                "quality" to mapOf("type" to "string", "enum" to listOf("GOOD", "OK", "LIMIT")),
                "qualityReason" to mapOf("type" to "string"),
            ),
        )

        private val TREAT_SCHEMA: Map<String, Any> = mapOf(
            "type" to "object",
            "additionalProperties" to false,
            "required" to listOf("ideas"),
            "properties" to mapOf(
                "ideas" to mapOf(
                    "type" to "array",
                    "items" to mapOf(
                        "type" to "object",
                        "additionalProperties" to false,
                        "required" to listOf("treat", "portion", "calories", "bloodSugarImpact", "tip"),
                        "properties" to mapOf(
                            "treat" to mapOf("type" to "string"),
                            "portion" to mapOf("type" to "string"),
                            "calories" to mapOf("type" to "integer"),
                            "bloodSugarImpact" to mapOf("type" to "string", "enum" to listOf("LOW", "MEDIUM", "HIGH")),
                            "tip" to mapOf("type" to "string"),
                        ),
                    ),
                ),
            ),
        )
    }
}
