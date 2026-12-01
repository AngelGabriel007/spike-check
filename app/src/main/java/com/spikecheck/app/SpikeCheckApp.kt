package com.spikecheck.app

import android.app.Application
import com.spikecheck.app.analysis.ClaudeAnalyzer
import com.spikecheck.app.analysis.OpenFoodFacts
import com.spikecheck.app.data.AppDatabase
import com.spikecheck.app.data.ProfileStore
import com.spikecheck.app.health.HealthConnect

/** Holds the app's single instances. Small enough that a DI framework isn't worth it. */
class SpikeCheckApp : Application() {
    val db by lazy { AppDatabase.create(this) }
    val profileStore by lazy { ProfileStore(this) }
    val openFoodFacts by lazy { OpenFoodFacts() }
    val healthConnect by lazy { HealthConnect(this) }

    /** Null when no API key was set at build time: photo scans are then unavailable. */
    val claude: ClaudeAnalyzer? by lazy {
        BuildConfig.ANTHROPIC_API_KEY.takeIf { it.isNotBlank() }?.let { ClaudeAnalyzer(it) }
    }
}
