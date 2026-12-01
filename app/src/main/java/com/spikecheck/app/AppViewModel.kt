package com.spikecheck.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spikecheck.app.analysis.AnalysisException
import com.spikecheck.app.analysis.LabelRules
import com.spikecheck.app.analysis.TreatIdea
import com.spikecheck.app.analysis.TreatIdeas
import com.spikecheck.app.data.AlertLevel
import com.spikecheck.app.data.DayBudget
import com.spikecheck.app.data.DaySummary
import com.spikecheck.app.data.FoodLog
import com.spikecheck.app.data.Impact
import com.spikecheck.app.data.Profile
import com.spikecheck.app.data.Verdict
import com.spikecheck.app.data.VerdictFeedback
import com.spikecheck.app.health.ActivityToday
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed interface ScanState {
    data object Idle : ScanState
    data class Loading(val message: String) : ScanState
    data class Result(val verdict: Verdict, val note: String? = null) : ScanState
    data class Error(val message: String) : ScanState
}

/** null = still loading from disk; [ProfileState.Missing] = setup not done yet. */
sealed interface ProfileState {
    data object Missing : ProfileState
    data class Ready(val profile: Profile) : ProfileState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SpikeCheckApp
    private val dao = app.db.foodLogDao()
    private val json = Json { ignoreUnknownKeys = true }

    val hasAi: Boolean get() = app.claude != null

    private val today = MutableStateFlow(LocalDate.now())

    val profileState: StateFlow<ProfileState?> = app.profileStore.profile
        .map { p -> if (p == null) ProfileState.Missing else ProfileState.Ready(p) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val todayLogs: StateFlow<List<FoodLog>> = today
        .flatMapLatest { dao.forDay(it.toEpochDay()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val weekLogs = today.flatMapLatest { d ->
        dao.between(DayBudget.weekStart(d).toEpochDay(), d.toEpochDay())
    }

    val budget: StateFlow<DayBudget?> = combine(today, app.profileStore.profile, weekLogs) { d, p, logs ->
        p ?: return@combine null
        val byDay = logs.groupBy { LocalDate.ofEpochDay(it.epochDay) }.mapValues { e -> e.value.sumOf { it.calories } }
        DayBudget.compute(d, p, byDay)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val summary: StateFlow<DaySummary?> = todayLogs.map { DaySummary.from(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _activity = MutableStateFlow<ActivityToday?>(null)
    val activity: StateFlow<ActivityToday?> = _activity.asStateFlow()

    private val _scan = MutableStateFlow<ScanState>(ScanState.Idle)
    val scan: StateFlow<ScanState> = _scan.asStateFlow()

    private val _treatIdeas = MutableStateFlow<List<TreatIdea>?>(null)
    val treatIdeas: StateFlow<List<TreatIdea>?> = _treatIdeas.asStateFlow()

    /** Fires when a log pushes today past the alert threshold or past the target. */
    private val _alerts = MutableSharedFlow<AlertLevel>(extraBufferCapacity = 1)
    val alerts: SharedFlow<AlertLevel> = _alerts

    val healthConnectAvailable: Boolean get() = app.healthConnect.isAvailable
    val healthPermissions get() = app.healthConnect.permissions

    fun refresh() {
        today.value = LocalDate.now()
        viewModelScope.launch {
            _activity.value = runCatching { app.healthConnect.today() }.getOrNull()
        }
        loadTreatIdeas()
    }

    fun saveProfile(profile: Profile) = viewModelScope.launch { app.profileStore.save(profile) }

    // --- Scanning ---------------------------------------------------------

    fun resetScan() { _scan.value = ScanState.Idle }

    fun onBarcode(code: String) = runScan("Looking up barcode $code…") {
        val product = app.openFoodFacts.lookup(code)
            ?: throw AnalysisException(
                "We couldn't find barcode $code. Products from African stores are often missing — " +
                    "take a photo of the label instead."
            )
        val claude = app.claude
        if (claude == null) {
            ScanState.Result(LabelRules.verdict(product))
        } else {
            // Prefer the AI verdict; fall back to the offline rules if it fails.
            runCatching { ScanState.Result(claude.analyzeProduct(product)) }
                .getOrElse { ScanState.Result(LabelRules.verdict(product), note = "AI unavailable, so this uses the basic label rules.") }
        }
    }

    fun onLabelPhoto(jpeg: ByteArray) = runScan("Reading the label…") {
        val claude = app.claude ?: throw AnalysisException(NO_AI)
        ScanState.Result(claude.analyzeLabel(jpeg))
    }

    fun onMealPhoto(jpeg: ByteArray) = runScan("Looking at your meal…") {
        val claude = app.claude ?: throw AnalysisException(NO_AI)
        ScanState.Result(
            claude.analyzeMeal(jpeg, note = null),
            note = "Photo estimates can be off by 30–50% because of hidden oil and sauces.",
        )
    }

    fun onDish(verdict: Verdict) { _scan.value = ScanState.Result(verdict) }

    private fun runScan(message: String, block: suspend () -> ScanState) {
        _scan.value = ScanState.Loading(message)
        viewModelScope.launch {
            _scan.value = try {
                block()
            } catch (e: AnalysisException) {
                ScanState.Error(e.message ?: "Something went wrong.")
            } catch (e: Exception) {
                ScanState.Error("Couldn't connect. Check your internet and try again.")
            }
        }
    }

    // --- Logging ----------------------------------------------------------

    fun log(verdict: Verdict, asTreat: Boolean) = viewModelScope.launch {
        val before = budget.value?.alertLevel ?: AlertLevel.NONE
        val expectedEaten = (budget.value?.eatenToday ?: 0) + verdict.caloriesEstimate
        val now = Instant.now()
        dao.insert(
            FoodLog(
                timestamp = now.toEpochMilli(),
                epochDay = now.atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay(),
                name = verdict.name,
                portion = verdict.portion,
                calories = verdict.caloriesEstimate,
                caloriesLow = verdict.caloriesLow,
                caloriesHigh = verdict.caloriesHigh,
                impact = verdict.bloodSugarImpact,
                quality = verdict.quality,
                source = verdict.source,
                isTreat = asTreat,
            )
        )
        if (asTreat) app.profileStore.addTreat(verdict.name)
        // Wait for the budget to reflect the new log, then alert on a level change.
        val after = budget.first { it != null && it.eatenToday >= expectedEaten }!!.alertLevel
        if (after.ordinal > before.ordinal) _alerts.tryEmit(after)
    }

    fun deleteLog(id: Long) = viewModelScope.launch { dao.delete(id) }

    fun feedback(verdict: Verdict, agree: Boolean) = viewModelScope.launch {
        dao.insertFeedback(
            VerdictFeedback(
                timestamp = System.currentTimeMillis(),
                name = verdict.name,
                source = verdict.source,
                impact = verdict.bloodSugarImpact,
                agree = agree,
            )
        )
    }

    // --- Treat days -------------------------------------------------------

    private fun loadTreatIdeas() = viewModelScope.launch {
        val b = budget.first { it != null } ?: return@launch
        val profile = (profileState.value as? ProfileState.Ready)?.profile ?: return@launch
        if (!b.showTreatIdeas || profile.treats.isEmpty()) { _treatIdeas.value = null; return@launch }

        val week = DayBudget.weekKey(b.date)
        val cached = app.profileStore.cachedTreatIdeas.first()
        if (cached != null && cached.first == week) {
            _treatIdeas.value = runCatching { json.decodeFromString<TreatIdeas>(cached.second).ideas }.getOrNull()
            if (_treatIdeas.value != null) return@launch
        }

        // On Friday, assume today's bank will land too, so the estimate isn't one day short.
        val headroom = b.bankedSoFar.coerceAtLeast(0) + if (b.isWeekend) 0 else profile.bankPerWeekday
        val claude = app.claude
        val ideas = if (claude != null) {
            runCatching { claude.treatIdeas(profile.treats, headroom) }.getOrNull()
        } else null
        if (ideas != null) {
            app.profileStore.cacheTreatIdeas(week, json.encodeToString(TreatIdeas.serializer(), TreatIdeas(ideas)))
            _treatIdeas.value = ideas
        } else {
            // Offline fallback: treats with known calories from earlier logs.
            val known = dao.treats().distinctBy { it.name.lowercase() }
            _treatIdeas.value = profile.treats.take(3).map { t ->
                val log = known.firstOrNull { it.name.equals(t, ignoreCase = true) }
                TreatIdea(
                    treat = t,
                    portion = log?.portion ?: "Your usual portion",
                    calories = log?.calories ?: 0,
                    bloodSugarImpact = log?.impact ?: Impact.MEDIUM,
                    tip = if (log == null) "Scan it once to see its calories." else "Enjoy it with some protein to soften the spike.",
                )
            }
        }
    }

    companion object {
        private const val NO_AI = "Photo scanning needs an API key. Add ANTHROPIC_API_KEY to local.properties and rebuild."
    }
}
