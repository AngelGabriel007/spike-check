package com.spikecheck.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// All text/background pairs below meet WCAG 2.2 AA contrast (4.5:1 or better).
private val Light = lightColorScheme(
    primary = Color(0xFF1B6B4A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8EBD7),
    onPrimaryContainer = Color(0xFF002113),
    secondary = Color(0xFF4D6357),
    background = Color(0xFFFBFDF8),
    surface = Color(0xFFFBFDF8),
    error = Color(0xFFB3261E),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8DD5B0),
    onPrimary = Color(0xFF003822),
    primaryContainer = Color(0xFF005234),
    onPrimaryContainer = Color(0xFFC8EBD7),
    background = Color(0xFF191C1A),
    surface = Color(0xFF191C1A),
)

/** Verdict colours. Always paired with an icon and a word, never used alone. */
object VerdictColors {
    val goodBg = Color(0xFFD7F0E1); val goodFg = Color(0xFF0B4A2F)
    val okBg = Color(0xFFFFEBC2); val okFg = Color(0xFF5C3B00)
    val limitBg = Color(0xFFFFDAD6); val limitFg = Color(0xFF7A1410)
}

@Composable
fun SpikeCheckTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
