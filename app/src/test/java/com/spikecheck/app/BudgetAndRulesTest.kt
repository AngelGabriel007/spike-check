package com.spikecheck.app

import com.spikecheck.app.analysis.LabelRules
import com.spikecheck.app.analysis.Product
import com.spikecheck.app.data.AlertLevel
import com.spikecheck.app.data.DayBudget
import com.spikecheck.app.data.Impact
import com.spikecheck.app.data.Profile
import com.spikecheck.app.data.Quality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BudgetAndRulesTest {
    private val profile = Profile("Test", dailyTarget = 2400, alertPercent = 70, bankPerWeekday = 200, treats = emptyList())
    private val monday = LocalDate.of(2026, 11, 30)

    @Test fun weekdayTargetIsReducedByBank() {
        val b = DayBudget.compute(monday, profile, emptyMap())
        assertEquals(2200, b.todayTarget)
        assertEquals(0, b.bankedSoFar)
    }

    @Test fun eatingTheWeekdayTargetBanks200PerDay() {
        val eaten = (0L..4L).associate { monday.plusDays(it) to 2200 }
        val saturday = monday.plusDays(5)
        val b = DayBudget.compute(saturday, profile, eaten)
        assertEquals(1000, b.bankedSoFar)
        assertEquals(2400 + 500, b.todayTarget) // half the bank on Saturday
    }

    @Test fun sundayGetsWhatSaturdayLeft() {
        val eaten = (0L..4L).associate { monday.plusDays(it) to 2200 } + (monday.plusDays(5) to 2900)
        val b = DayBudget.compute(monday.plusDays(6), profile, eaten)
        assertEquals(500, b.bankedSoFar)
        assertEquals(2900, b.todayTarget)
    }

    @Test fun unloggedDaysBankNothing() {
        val b = DayBudget.compute(monday.plusDays(1), profile, emptyMap())
        assertEquals(0, b.bankedSoFar)
    }

    @Test fun undereatingIsCappedAtPlannedBankButOvereatingCounts() {
        val eaten = mapOf(monday to 1200, monday.plusDays(1) to 2700)
        val b = DayBudget.compute(monday.plusDays(2), profile, eaten)
        assertEquals(200 - 300, b.bankedSoFar)
    }

    @Test fun alertAt70Percent() {
        val b = DayBudget.compute(monday, profile, mapOf(monday to 1540)) // 70% of 2200
        assertEquals(AlertLevel.APPROACHING, b.alertLevel)
        val over = DayBudget.compute(monday, profile, mapOf(monday to 2300))
        assertEquals(AlertLevel.OVER, over.alertLevel)
    }

    private fun product(sugars: Double, carbs: Double, fibre: Double, ingredients: String) = Product(
        barcode = "1", name = "Test", brand = null, ingredients = ingredients, servingSize = "30g", servingGrams = 30.0,
        kcal100 = 400.0, kcalServing = null, carbs100 = carbs, sugars100 = sugars, fibre100 = fibre,
        protein100 = 6.0, fat100 = 5.0, satFat100 = 1.0, salt100 = 0.5,
    )

    @Test fun sugaryCerealIsHighImpact() {
        val v = LabelRules.verdict(product(35.0, 80.0, 2.0, "Wheat flour, sugar, glucose syrup, salt"))
        assertEquals(Impact.HIGH, v.bloodSugarImpact)
        assertEquals(Quality.LIMIT, v.quality)
        assertEquals(120, v.caloriesLow) // 400 kcal/100g x 30g
        assertTrue(v.watchIngredients.any { it.name.startsWith("Glucose syrup") })
    }

    @Test fun highFibreOatsAreLowImpact() {
        val v = LabelRules.verdict(product(1.0, 30.0, 10.0, "Wholegrain oats"))
        assertEquals(Impact.LOW, v.bloodSugarImpact)
        assertEquals(Quality.GOOD, v.quality)
    }
}
