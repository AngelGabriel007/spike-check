package com.spikecheck.app.data

/**
 * A starter list of common Nigerian dishes with typical home portions.
 *
 * Calorie ranges are approximate: oil and portion size vary a lot between
 * cooks, so ranges are wide on purpose. Blood-sugar bands follow published
 * glycaemic-index data where it exists (e.g. cassava- and yam-based swallows
 * are high, beans and leafy soups are low). These are estimates to check
 * during the 4-week test, not clinical values.
 */
object NigerianDishes {

    private fun dish(
        name: String,
        portion: String,
        low: Int,
        high: Int,
        impact: Impact,
        impactWhy: String,
        quality: Quality,
        qualityWhy: String,
        watch: List<Pair<String, String>> = emptyList(),
    ) = Verdict(
        name = name,
        portion = portion,
        caloriesLow = low,
        caloriesHigh = high,
        confidence = Confidence.MEDIUM,
        bloodSugarImpact = impact,
        bloodSugarReason = impactWhy,
        watchIngredients = watch.map { WatchIngredient(it.first, it.second) },
        quality = quality,
        qualityReason = qualityWhy,
        source = Source.DISH,
    )

    private val palmOil = "Palm oil" to "Adds a lot of calories and saturated fat; ask for less oil."
    private val frying = "Deep frying" to "Absorbs oil, which raises calories sharply."
    private val sugar = "Added sugar" to "Raises blood sugar quickly."
    private val refinedFlour = "White flour" to "Refined starch digests fast and spikes blood sugar."

    val all: List<Verdict> = listOf(
        // Swallows
        dish("Eba (garri)", "1 fist-sized wrap, about 250g", 380, 480, Impact.HIGH,
            "Cassava starch with almost no fibre, so it digests very fast.", Quality.LIMIT,
            "High in fast carbs and low in protein. Eat a smaller wrap with more soup.",
            listOf("Garri (cassava)" to "Very high glycaemic load per portion.")),
        dish("Pounded yam", "1 fist-sized wrap, about 250g", 380, 460, Impact.HIGH,
            "Pounding breaks down the yam starch, making it very quick to absorb.", Quality.LIMIT,
            "Large starch portion; pair with a leafy soup and protein."),
        dish("Amala (yam flour)", "1 wrap, about 250g", 330, 420, Impact.MEDIUM,
            "Dried yam flour has a little more resistant starch than pounded yam.", Quality.OK,
            "Better than pounded yam, but still mostly starch."),
        dish("Fufu (cassava)", "1 wrap, about 250g", 380, 470, Impact.HIGH,
            "Fermented cassava is almost pure starch.", Quality.LIMIT,
            "Low in fibre and protein."),
        dish("Semovita", "1 wrap, about 250g", 360, 440, Impact.HIGH,
            "Made from refined wheat semolina.", Quality.LIMIT, "Refined starch, low fibre.",
            listOf(refinedFlour)),
        dish("Wheat swallow", "1 wrap, about 250g", 320, 400, Impact.MEDIUM,
            "Whole-wheat flour has more fibre than semovita or garri.", Quality.OK,
            "One of the better swallow choices."),
        dish("Oat swallow", "1 wrap, about 250g", 280, 360, Impact.LOW,
            "Oats are high in soluble fibre, which slows sugar release.", Quality.GOOD,
            "A good swap for garri or pounded yam."),

        // Soups and stews (per bowl, without swallow)
        dish("Egusi soup", "1 bowl, about 300g", 450, 650, Impact.LOW,
            "Melon seeds, leaves and protein: very little starch.", Quality.OK,
            "Nutritious, but usually heavy on palm oil.", listOf(palmOil)),
        dish("Efo riro", "1 bowl, about 300g", 300, 450, Impact.LOW,
            "Mostly leafy greens and protein.", Quality.GOOD,
            "Plenty of vegetables; watch the oil.", listOf(palmOil)),
        dish("Okra soup", "1 bowl, about 300g", 200, 330, Impact.LOW,
            "Okra is high in soluble fibre, which slows digestion.", Quality.GOOD,
            "Light and fibre-rich."),
        dish("Ogbono soup", "1 bowl, about 300g", 400, 580, Impact.LOW,
            "Seed-based, low in starch.", Quality.OK, "Filling, but oily.", listOf(palmOil)),
        dish("Banga soup", "1 bowl, about 300g", 500, 700, Impact.LOW,
            "Palm-fruit base with very little starch.", Quality.LIMIT,
            "Very high in fat from palm fruit.", listOf(palmOil)),
        dish("Pepper soup (goat or fish)", "1 bowl, about 350g", 250, 380, Impact.LOW,
            "Broth and protein, almost no carbs.", Quality.GOOD, "Lean, high-protein choice."),
        dish("Afang soup", "1 bowl, about 300g", 350, 500, Impact.LOW,
            "Leafy greens and protein.", Quality.GOOD, "Vegetable-rich.", listOf(palmOil)),
        dish("Tomato stew", "1 ladle, about 150g", 180, 300, Impact.LOW,
            "Tomatoes and peppers are low in starch.", Quality.OK,
            "Calories depend mostly on how much oil is used.",
            listOf("Vegetable oil" to "Stews often use a lot; skim the oil off the top.")),

        // Rice and grains
        dish("Jollof rice", "1 plate, about 300g", 450, 600, Impact.HIGH,
            "White rice digests quickly; oil slows it slightly.", Quality.OK,
            "Halve the rice and add salad or protein.",
            listOf("White rice" to "High glycaemic index.")),
        dish("Fried rice", "1 plate, about 300g", 500, 680, Impact.HIGH,
            "White rice base.", Quality.OK, "Has some vegetables, but oily."),
        dish("Ofada rice and ayamase", "1 plate with stew, about 350g", 600, 850, Impact.MEDIUM,
            "Unpolished local rice has more fibre than white rice.", Quality.LIMIT,
            "The stew is very oily.", listOf(palmOil)),
        dish("Coconut rice", "1 plate, about 300g", 520, 680, Impact.HIGH,
            "White rice with coconut fat.", Quality.OK, "Rich and calorie-dense."),

        // Beans, yam, plantain
        dish("Beans porridge (ewa)", "1 bowl, about 300g", 380, 520, Impact.LOW,
            "Beans are high in fibre and protein: a slow, steady rise.", Quality.GOOD,
            "One of the best everyday choices.", listOf(palmOil)),
        dish("Moi moi", "1 wrap, about 150g", 200, 300, Impact.LOW,
            "Steamed bean pudding: fibre and protein.", Quality.GOOD, "Excellent choice."),
        dish("Akara", "5 balls, about 120g", 300, 420, Impact.LOW,
            "Bean-based, but deep-fried.", Quality.OK, "Good protein, but fried.",
            listOf(frying)),
        dish("Boiled yam", "3 slices, about 250g", 290, 360, Impact.MEDIUM,
            "Whole boiled yam releases sugar more slowly than pounded yam.", Quality.OK,
            "Pair with egg sauce or vegetables."),
        dish("Yam porridge (asaro)", "1 bowl, about 350g", 450, 600, Impact.HIGH,
            "Mashed yam cooked soft digests quickly.", Quality.OK, "Starchy and oily.",
            listOf(palmOil)),
        dish("Fried plantain (dodo)", "1 plantain, about 150g", 330, 450, Impact.MEDIUM,
            "Ripe plantain is sweet; frying adds fat which slows it slightly.", Quality.LIMIT,
            "Grill or boil it instead.", listOf(frying)),
        dish("Boiled unripe plantain", "1 plantain, about 150g", 180, 230, Impact.LOW,
            "Unripe plantain is rich in resistant starch.", Quality.GOOD,
            "A good swap for ripe or fried plantain."),

        // Snacks and street food
        dish("Puff-puff", "5 pieces, about 100g", 350, 450, Impact.HIGH,
            "Sweet fried dough made with white flour and sugar.", Quality.LIMIT,
            "A treat food.", listOf(refinedFlour, sugar, frying)),
        dish("Chin chin", "1 handful, about 50g", 230, 280, Impact.HIGH,
            "Fried sweetened flour.", Quality.LIMIT, "Easy to overeat.",
            listOf(refinedFlour, sugar, frying)),
        dish("Meat pie", "1 pie, about 120g", 380, 480, Impact.MEDIUM,
            "Pastry is refined flour and fat.", Quality.LIMIT, "High in fat.",
            listOf(refinedFlour)),
        dish("Suya (beef)", "1 stick, about 100g", 220, 320, Impact.LOW,
            "Grilled meat with a peanut spice mix.", Quality.GOOD, "High protein."),
        dish("Gala sausage roll", "1 roll", 280, 320, Impact.MEDIUM,
            "Refined-flour pastry.", Quality.LIMIT, "Processed meat and pastry.",
            listOf(refinedFlour)),
        dish("Agege bread", "2 slices, about 100g", 280, 330, Impact.HIGH,
            "Soft white bread with added sugar.", Quality.LIMIT, "Refined and sweetened.",
            listOf(refinedFlour, sugar)),
        dish("Pap (ogi/akamu) with milk and sugar", "1 bowl, about 300ml", 220, 320, Impact.HIGH,
            "Fermented maize starch plus sugar.", Quality.OK,
            "Skip the sugar or add groundnuts to slow it down.", listOf(sugar)),
    )

    fun search(query: String): List<Verdict> =
        if (query.isBlank()) all else all.filter { it.name.contains(query.trim(), ignoreCase = true) }
}
