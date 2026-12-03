package com.spikecheck.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spikecheck.app.ScanState
import com.spikecheck.app.data.Confidence
import com.spikecheck.app.data.DayBudget
import com.spikecheck.app.data.Verdict
import com.spikecheck.app.ui.ImpactBadge
import com.spikecheck.app.ui.QualityBadge
import com.spikecheck.app.ui.kcalRange

@Composable
fun VerdictScreen(
    state: ScanState,
    budget: DayBudget?,
    onLog: (Verdict, Boolean) -> Unit,
    onSkip: () -> Unit,
    onFeedback: (Verdict, Boolean) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        is ScanState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Text(
                    state.message,
                    modifier = Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        is ScanState.Error -> Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(state.message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
            Button(onClick = onRetry) { Text("Try again") }
            TextButton(onClick = onSkip) { Text("Back to today") }
        }
        is ScanState.Result -> VerdictCard(state.verdict, state.note, budget, onLog, onSkip, onFeedback, modifier)
        ScanState.Idle -> Unit
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun VerdictCard(
    v: Verdict,
    note: String?,
    budget: DayBudget?,
    onLog: (Verdict, Boolean) -> Unit,
    onSkip: () -> Unit,
    onFeedback: (Verdict, Boolean) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    var feedback by remember { mutableStateOf<Boolean?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(v.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text(v.portion, style = MaterialTheme.typography.bodyMedium)

        val confidence = when (v.confidence) {
            Confidence.HIGH -> ""
            Confidence.MEDIUM -> " (estimate)"
            Confidence.LOW -> " (rough estimate)"
        }
        Text(kcalRange(v.caloriesLow, v.caloriesHigh) + confidence, style = MaterialTheme.typography.headlineMedium)
        note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        budget?.let { b ->
            val after = b.remainingToday - v.caloriesEstimate
            val fmt = java.text.NumberFormat.getIntegerInstance()
            Text(
                if (after >= 0) "Leaves you ${fmt.format(after)} kcal for today"
                else "Takes you ${fmt.format(-after)} kcal over today's target",
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ImpactBadge(v.bloodSugarImpact)
            QualityBadge(v.quality)
        }
        Text(v.bloodSugarReason)
        Text(v.qualityReason)

        if (v.watchIngredients.isNotEmpty()) {
            HorizontalDivider()
            Text("Ingredients to watch", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            v.watchIngredients.forEach { w ->
                Column {
                    Text(w.name, style = MaterialTheme.typography.titleSmall)
                    Text(w.reason, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        HorizontalDivider()
        Button(onClick = { onLog(v, false) }, modifier = Modifier.fillMaxWidth()) { Text("Log it") }
        OutlinedButton(onClick = { onLog(v, true) }, modifier = Modifier.fillMaxWidth()) { Text("Log as treat") }
        if (v.isPackaged) {
            OutlinedButton(
                onClick = {
                    val q = Uri.encode(v.name)
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.trolley.co.uk/search/?q=$q")))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                Text("  Find cheaper on Trolley")
            }
        }
        TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) { Text("Skip, don't log") }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Does the blood-sugar verdict look right?", modifier = Modifier.weight(1f))
            IconToggleButton(checked = feedback == true, onCheckedChange = { feedback = true; onFeedback(v, true) }) {
                Icon(Icons.Filled.ThumbUp, contentDescription = "Yes, looks right")
            }
            IconToggleButton(checked = feedback == false, onCheckedChange = { feedback = false; onFeedback(v, false) }) {
                Icon(Icons.Filled.ThumbDown, contentDescription = "No, looks wrong")
            }
        }
        Text("Estimates only, not medical advice.", style = MaterialTheme.typography.bodySmall)
    }
}
