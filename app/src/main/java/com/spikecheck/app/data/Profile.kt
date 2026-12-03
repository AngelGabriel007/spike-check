package com.spikecheck.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The person using this phone. Data is on-phone only, so each person
 * installs the app on their own phone and sets their own profile.
 */
data class Profile(
    val name: String,
    val dailyTarget: Int,
    val alertPercent: Int,
    val bankPerWeekday: Int,
    val treats: List<String>,
) {
    companion object {
        const val DEFAULT_TARGET = 2400
        const val DEFAULT_ALERT_PERCENT = 70
        const val DEFAULT_BANK = 200
    }
}

private val Context.dataStore by preferencesDataStore(name = "profile")

class ProfileStore(private val context: Context) {
    private object Keys {
        val name = stringPreferencesKey("name")
        val target = intPreferencesKey("daily_target")
        val alert = intPreferencesKey("alert_percent")
        val bank = intPreferencesKey("bank_per_weekday")
        val treats = stringPreferencesKey("treats")
        val treatIdeasWeek = stringPreferencesKey("treat_ideas_week")
        val treatIdeas = stringPreferencesKey("treat_ideas_json")
    }

    /** Null until the person has finished setup. */
    val profile: Flow<Profile?> = context.dataStore.data.map { p -> p.toProfile() }

    private fun Preferences.toProfile(): Profile? {
        val name = this[Keys.name] ?: return null
        return Profile(
            name = name,
            dailyTarget = this[Keys.target] ?: Profile.DEFAULT_TARGET,
            alertPercent = this[Keys.alert] ?: Profile.DEFAULT_ALERT_PERCENT,
            bankPerWeekday = this[Keys.bank] ?: Profile.DEFAULT_BANK,
            treats = (this[Keys.treats] ?: "").split('\n').map { it.trim() }.filter { it.isNotEmpty() },
        )
    }

    suspend fun save(profile: Profile) {
        context.dataStore.edit {
            it[Keys.name] = profile.name
            it[Keys.target] = profile.dailyTarget
            it[Keys.alert] = profile.alertPercent
            it[Keys.bank] = profile.bankPerWeekday
            it[Keys.treats] = profile.treats.joinToString("\n")
        }
    }

    /** Adds a treat when a logged item is tagged as one, without duplicates. */
    suspend fun addTreat(name: String) {
        context.dataStore.edit { p ->
            val current = (p[Keys.treats] ?: "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            if (current.none { it.equals(name.trim(), ignoreCase = true) }) {
                p[Keys.treats] = (current + name.trim()).joinToString("\n")
            }
        }
    }

    /** Treat suggestions are cached per week so we call the AI at most once a week. */
    val cachedTreatIdeas: Flow<Pair<String, String>?> = context.dataStore.data.map { p ->
        val week = p[Keys.treatIdeasWeek] ?: return@map null
        val json = p[Keys.treatIdeas] ?: return@map null
        week to json
    }

    suspend fun cacheTreatIdeas(weekKey: String, json: String) {
        context.dataStore.edit {
            it[Keys.treatIdeasWeek] = weekKey
            it[Keys.treatIdeas] = json
        }
    }
}
