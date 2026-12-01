package com.spikecheck.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.spikecheck.app.analysis.TreatIdea
import com.spikecheck.app.data.AlertLevel
import com.spikecheck.app.data.DayBudget
import com.spikecheck.app.data.DaySummary
import com.spikecheck.app.data.FoodLog
import com.spikecheck.app.health.ActivityToday
import com.spikecheck.app.ui.ImpactBadge
import com.spikecheck.app.ui.QualityBadge
import java.text.NumberFormat

private val fmt: NumberFormat = NumberFormat.getIntegerInstance()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    name: String,
    budget: DayBudget?,
    summary: DaySummary?,
    logs: List<FoodLog>,
    activity: ActivityToday?,
    healthConnectAvailable: Boolean,
    healthPermissions: Set<String>,
    treatIdeas: List<TreatIdea>?,
    onScan: () -> Unit,
    onSettings: () -> Unit,
    onDelete: (Long) -> Unit,
    onRefresh: () -> Unit,
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { onRefresh() }

    LaunchedEffect(Unit) { onRefresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hi $name") },
                actions = {
                    IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onScan,
                icon = { Icon(Icons.Filled.CameraAlt, contentDescription = null) },
                text = { Text("Scan food") },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            budget?.let { b -> item { BudgetCard(b) } }
            item {
                ActivityCard(activity, healthConnectAvailable) { permissionLauncher.launch(healthPermissions) }
            }
            summary?.let { s -> item { SummaryCard(s) } }
            if (budget?.showTreatIdeas == true && !treatIdeas.isNullOrEmpty()) {
                item { TreatCard(treatIdeas, budget) }
            }
            item {
                Text(
                    "Today's food",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            if (logs.isEmpty()) {
                item { Text("Nothing logged yet. Tap Scan food to start.") }
            }
            items(logs, key = { it.id }) { log -> LogRow(log, onDelete) }
            item {
                Text(
                    "Estimates only, not medical advice.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun BudgetCard(b: DayBudget) {
    val alertColors = when (b.alertLevel) {
        AlertLevel.OVER -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        AlertLevel.APPROACHING -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        AlertLevel.NONE -> CardDefaults.cardColors()
    }
    Card(colors = alertColors, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "${fmt.format(b.eatenToday)} of ${fmt.format(b.todayTarget)} kcal",
                style = MaterialTheme.typography.headlineSmall,
            )
            val fraction = (b.eatenToday.toFloat() / b.todayTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                        stateDescription = "${b.percentOfToday} percent of today's target"
                    },
            )
            when (b.alertLevel) {
                AlertLevel.OVER -> AlertLine("You've reached today's target.")
                AlertLevel.APPROACHING -> AlertLine("You're at ${b.percentOfToday}% of today's target. ${fmt.format(b.remainingToday)} kcal left.")
                AlertLevel.NONE -> Text("${fmt.format(b.remainingToday)} kcal left today")
            }
            val bankText = when {
                b.isWeekend -> "Treat day: today's target includes your banked calories."
                b.bankedSoFar >= 0 -> "Banked for the weekend so far: ${fmt.format(b.bankedSoFar)} kcal"
                else -> "Over this week by ${fmt.format(-b.bankedSoFar)} kcal, so nothing banked yet"
            }
            Text(bankText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun AlertLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Warning, contentDescription = "Warning")
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ActivityCard(activity: ActivityToday?, available: Boolean, onConnect: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.FitnessCenter, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                when {
                    activity != null -> {
                        Text("${fmt.format(activity.activeKcal)} kcal burned today", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${activity.workouts} workout(s). Shown separately, not added to your budget.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    available -> {
                        Text("See calories burned at the gym", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = onConnect, modifier = Modifier.padding(top = 4.dp)) {
                            Text("Connect Health Connect")
                        }
                    }
                    else -> Text("Install or update Health Connect to see gym calories.")
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(s: DaySummary) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("${s.headline} (${s.score}/100)", style = MaterialTheme.typography.titleMedium)
            Text(s.detail, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun TreatCard(ideas: List<TreatIdea>, b: DayBudget) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Weekend treat ideas", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            }
            Text("About ${fmt.format(b.bankedSoFar.coerceAtLeast(0))} kcal banked this week.", style = MaterialTheme.typography.bodySmall)
            ideas.forEach { idea ->
                Column {
                    val kcal = if (idea.calories > 0) " · ${idea.calories} kcal" else ""
                    Text("${idea.treat} — ${idea.portion}$kcal", style = MaterialTheme.typography.bodyLarge)
                    ImpactBadge(idea.bloodSugarImpact, Modifier.padding(vertical = 4.dp))
                    Text(idea.tip, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun LogRow(log: FoodLog, onDelete: (Long) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val treat = if (log.isTreat) " · Treat" else ""
                Text("${log.name}$treat", style = MaterialTheme.typography.titleSmall)
                Text("${log.portion} · ${fmt.format(log.calories)} kcal", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ImpactBadge(log.impact)
                    QualityBadge(log.quality)
                }
            }
            IconButton(onClick = { onDelete(log.id) }) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${log.name}")
            }
        }
    }
}
