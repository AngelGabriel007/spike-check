package com.spikecheck.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.spikecheck.app.data.Impact
import com.spikecheck.app.data.Quality
import com.spikecheck.app.ui.theme.VerdictColors

/**
 * A verdict badge. Meaning is carried by the word and the icon; colour is a
 * secondary cue only (WCAG 1.4.1, use of colour). TalkBack reads one phrase.
 */
@Composable
fun Badge(label: String, value: String, icon: ImageVector, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(bg, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = "$label: $value" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text("$label: $value", color = fg, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ImpactBadge(impact: Impact, modifier: Modifier = Modifier) = when (impact) {
    Impact.LOW -> Badge("Blood sugar", "Low", Icons.AutoMirrored.Filled.TrendingFlat, VerdictColors.goodBg, VerdictColors.goodFg, modifier)
    Impact.MEDIUM -> Badge("Blood sugar", "Medium", Icons.AutoMirrored.Filled.TrendingUp, VerdictColors.okBg, VerdictColors.okFg, modifier)
    Impact.HIGH -> Badge("Blood sugar", "High", Icons.Filled.Warning, VerdictColors.limitBg, VerdictColors.limitFg, modifier)
}

@Composable
fun QualityBadge(quality: Quality, modifier: Modifier = Modifier) = when (quality) {
    Quality.GOOD -> Badge("Quality", "Good", Icons.Filled.CheckCircle, VerdictColors.goodBg, VerdictColors.goodFg, modifier)
    Quality.OK -> Badge("Quality", "OK", Icons.Filled.Remove, VerdictColors.okBg, VerdictColors.okFg, modifier)
    Quality.LIMIT -> Badge("Quality", "Limit", Icons.AutoMirrored.Filled.TrendingDown, VerdictColors.limitBg, VerdictColors.limitFg, modifier)
}

fun kcalRange(low: Int, high: Int): String = if (low == high) "$low kcal" else "$low–$high kcal"
