package com.spikecheck.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields

/**
 * Treat days, option (a): budget within the week.
 *
 * - Weekly budget = daily target x 7.
 * - Monday-Friday aim for (target - bank), e.g. 2,400 - 200 = 2,200.
 * - Whatever you didn't eat on past weekdays (target - eaten) is "banked"
 *   and shared across the weekend days still to come. Overeating on a
 *   weekday reduces the bank.
 */
data class DayBudget(
    val date: LocalDate,
    val todayTarget: Int,
    val eatenToday: Int,
    val bankedSoFar: Int,
    val weeklyBudget: Int,
    val eatenThisWeek: Int,
    val alertPercent: Int,
) {
    val remainingToday: Int get() = todayTarget - eatenToday
    val percentOfToday: Int get() = if (todayTarget <= 0) 0 else eatenToday * 100 / todayTarget
    val isWeekend: Boolean get() = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

    /** Treat suggestions show from Friday so there's time to plan. */
    val showTreatIdeas: Boolean get() = date.dayOfWeek >= DayOfWeek.FRIDAY

    val alertLevel: AlertLevel
        get() = when {
            percentOfToday >= 100 -> AlertLevel.OVER
            percentOfToday >= alertPercent -> AlertLevel.APPROACHING
            else -> AlertLevel.NONE
        }

    companion object {
        fun weekKey(date: LocalDate): String =
            "${date.get(IsoFields.WEEK_BASED_YEAR)}-W${date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"

        fun weekStart(date: LocalDate): LocalDate = date.with(DayOfWeek.MONDAY)

        /** [eatenByDay] holds calories per date for the current week (missing days = 0). */
        fun compute(today: LocalDate, profile: Profile, eatenByDay: Map<LocalDate, Int>): DayBudget {
            val target = profile.dailyTarget
            val monday = weekStart(today)
            val pastWeekdays = generateSequence(monday) { it.plusDays(1) }
                .takeWhile { it.isBefore(today) && it.dayOfWeek <= DayOfWeek.FRIDAY }
                .toList()
            val pastWeekendDays = generateSequence(monday.plusDays(5)) { it.plusDays(1) }
                .takeWhile { it.isBefore(today) }
                .toList()
            // Each logged weekday banks what was left under the full target, capped at the planned
            // bank so a forgotten meal can't inflate the weekend. Days with nothing logged bank
            // nothing (we don't know what was eaten). Overeating reduces the bank.
            val banked = pastWeekdays.sumOf { day ->
                val eaten = eatenByDay[day] ?: return@sumOf 0
                minOf(target - eaten, profile.bankPerWeekday)
            } - pastWeekendDays.sumOf { day ->
                val eaten = eatenByDay[day] ?: return@sumOf 0
                eaten - target
            }

            val todayTarget = when (today.dayOfWeek) {
                DayOfWeek.SATURDAY -> target + banked.coerceAtLeast(0) / 2
                DayOfWeek.SUNDAY -> target + banked.coerceAtLeast(0)
                else -> target - profile.bankPerWeekday
            }
            return DayBudget(
                date = today,
                todayTarget = todayTarget,
                eatenToday = eatenByDay[today] ?: 0,
                bankedSoFar = banked,
                weeklyBudget = target * 7,
                eatenThisWeek = eatenByDay.filterKeys { !it.isBefore(monday) && !it.isAfter(today) }.values.sum(),
                alertPercent = profile.alertPercent,
            )
        }
    }
}

enum class AlertLevel { NONE, APPROACHING, OVER }

/** "Am I eating healthy today?" in one line, from the day's logged verdicts. */
data class DaySummary(val score: Int, val headline: String, val detail: String) {
    companion object {
        fun from(logs: List<FoodLog>): DaySummary? {
            if (logs.isEmpty()) return null
            val total = logs.sumOf { it.calories }.coerceAtLeast(1)
            // Calorie-weighted, so a large plate of jollof counts more than a cup of tea.
            fun weight(l: FoodLog) = l.calories.toDouble() / total
            val qualityScore = logs.sumOf { weight(it) * when (it.quality) { Quality.GOOD -> 1.0; Quality.OK -> 0.6; Quality.LIMIT -> 0.1 } }
            val sugarScore = logs.sumOf { weight(it) * when (it.impact) { Impact.LOW -> 1.0; Impact.MEDIUM -> 0.6; Impact.HIGH -> 0.1 } }
            val score = ((qualityScore + sugarScore) / 2 * 100).toInt()
            val highs = logs.count { it.impact == Impact.HIGH }
            val goods = logs.count { it.quality == Quality.GOOD }
            val headline = when {
                score >= 75 -> "Eating well today"
                score >= 50 -> "A mixed day"
                else -> "Lots of fast carbs today"
            }
            val detail = buildList {
                add("$goods of ${logs.size} items rated Good")
                if (highs > 0) add("$highs likely to spike blood sugar")
            }.joinToString(" · ")
            return DaySummary(score, headline, detail)
        }
    }
}
