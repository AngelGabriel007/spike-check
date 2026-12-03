package com.spikecheck.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spikecheck.app.data.Profile

/** First-run setup, reused as the Settings screen. Each person sets their own target. */
@Composable
fun SetupScreen(existing: Profile?, onSave: (Profile) -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var target by rememberSaveable { mutableStateOf((existing?.dailyTarget ?: Profile.DEFAULT_TARGET).toString()) }
    var alert by rememberSaveable { mutableStateOf((existing?.alertPercent ?: Profile.DEFAULT_ALERT_PERCENT).toString()) }
    var bank by rememberSaveable { mutableStateOf((existing?.bankPerWeekday ?: Profile.DEFAULT_BANK).toString()) }
    var treats by rememberSaveable { mutableStateOf(existing?.treats?.joinToString(", ") ?: "") }

    val targetN = target.toIntOrNull()
    val alertN = alert.toIntOrNull()
    val bankN = bank.toIntOrNull()
    val targetError = targetN == null || targetN !in 1000..6000
    val alertError = alertN == null || alertN !in 10..99
    val bankError = bankN == null || bankN !in 0..1000
    val canSave = name.isNotBlank() && !targetError && !alertError && !bankError

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            if (existing == null) "Set up Spike Check" else "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (existing == null) {
            Text("Your data stays on this phone. Your partner sets up their own profile on their phone.")
        }
        OutlinedTextField(
            value = name, onValueChange = { name = it }, label = { Text("Your name") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = target, onValueChange = { target = it.filter(Char::isDigit) },
            label = { Text("Daily calorie target (kcal)") },
            isError = targetError,
            supportingText = { Text(if (targetError) "Enter a number between 1000 and 6000" else "e.g. 2400") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = alert, onValueChange = { alert = it.filter(Char::isDigit) },
            label = { Text("Warn me at this % of my target") },
            isError = alertError,
            supportingText = { Text(if (alertError) "Enter a number between 10 and 99" else "Default 70%") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = bank, onValueChange = { bank = it.filter(Char::isDigit) },
            label = { Text("Calories to bank each weekday for the weekend") },
            isError = bankError,
            supportingText = { Text(if (bankError) "Enter a number between 0 and 1000" else "Default 200 kcal, about 1,000 for the weekend") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = treats, onValueChange = { treats = it },
            label = { Text("Favourite treats, separated by commas") },
            supportingText = { Text("Used for weekend treat ideas. e.g. popcorn, digestives") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            enabled = canSave,
            onClick = {
                onSave(
                    Profile(
                        name = name.trim(),
                        dailyTarget = targetN!!,
                        alertPercent = alertN!!,
                        bankPerWeekday = bankN!!,
                        treats = treats.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save") }
    }
}
