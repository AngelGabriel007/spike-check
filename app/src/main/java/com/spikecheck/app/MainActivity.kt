package com.spikecheck.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.spikecheck.app.data.AlertLevel
import com.spikecheck.app.ui.screens.DishPickerScreen
import com.spikecheck.app.ui.screens.ScanScreen
import com.spikecheck.app.ui.screens.SetupScreen
import com.spikecheck.app.ui.screens.TodayScreen
import com.spikecheck.app.ui.screens.VerdictScreen
import com.spikecheck.app.ui.theme.SpikeCheckTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpikeCheckTheme {
                Surface(Modifier.fillMaxSize()) { App(vm) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh() // picks up a new day and fresh gym calories
    }
}

private object Routes {
    const val TODAY = "today"
    const val SCAN = "scan"
    const val VERDICT = "verdict"
    const val DISHES = "dishes"
    const val SETTINGS = "settings"
}

@Composable
private fun App(vm: AppViewModel) {
    val profileState by vm.profileState.collectAsStateWithLifecycle()

    when (val p = profileState) {
        null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        ProfileState.Missing -> SetupScreen(existing = null, onSave = { vm.saveProfile(it) }, modifier = Modifier.safeDrawingPadding())
        is ProfileState.Ready -> MainNav(vm, p)
    }
}

@Composable
private fun MainNav(vm: AppViewModel, profile: ProfileState.Ready) {
    val nav = rememberNavController()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()
    val logs by vm.todayLogs.collectAsStateWithLifecycle()
    val activity by vm.activity.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val treatIdeas by vm.treatIdeas.collectAsStateWithLifecycle()
    var alert by remember { mutableStateOf<AlertLevel?>(null) }

    LaunchedEffect(Unit) { vm.alerts.collect { alert = it } }

    alert?.let { level ->
        val b = budget
        AlertDialog(
            onDismissRequest = { alert = null },
            confirmButton = { TextButton(onClick = { alert = null }) { Text("OK") } },
            title = { Text(if (level == AlertLevel.OVER) "Today's target reached" else "Getting close to your target") },
            text = {
                Text(
                    if (b == null) "" else if (level == AlertLevel.OVER)
                        "You've eaten ${b.eatenToday} of ${b.todayTarget} kcal today."
                    else "You're at ${b.percentOfToday}% of today's target, with ${b.remainingToday} kcal left."
                )
            },
        )
    }

    fun goToVerdict() = nav.navigate(Routes.VERDICT) { popUpTo(Routes.TODAY) }
    fun backToToday() { vm.resetScan(); nav.popBackStack(Routes.TODAY, inclusive = false) }

    NavHost(nav, startDestination = Routes.TODAY) {
        composable(Routes.TODAY) {
            TodayScreen(
                name = profile.profile.name,
                budget = budget,
                summary = summary,
                logs = logs,
                activity = activity,
                healthConnectAvailable = vm.healthConnectAvailable,
                healthPermissions = vm.healthPermissions,
                treatIdeas = treatIdeas,
                onScan = { vm.resetScan(); nav.navigate(Routes.SCAN) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onDelete = { vm.deleteLog(it) },
                onRefresh = { vm.refresh() },
            )
        }
        composable(Routes.SCAN) {
            Box(Modifier.safeDrawingPadding()) {
                ScanScreen(
                    hasAi = vm.hasAi,
                    onBarcode = { vm.onBarcode(it); goToVerdict() },
                    onLabel = { vm.onLabelPhoto(it); goToVerdict() },
                    onMeal = { vm.onMealPhoto(it); goToVerdict() },
                    onPickDish = { nav.navigate(Routes.DISHES) },
                    onBack = { backToToday() },
                )
            }
        }
        composable(Routes.DISHES) {
            Box(Modifier.safeDrawingPadding()) {
                DishPickerScreen(onPick = { vm.onDish(it); goToVerdict() }, onBack = { nav.popBackStack() })
            }
        }
        composable(Routes.VERDICT) {
            VerdictScreen(
                state = scan,
                budget = budget,
                onLog = { v, treat -> vm.log(v, treat); backToToday() },
                onSkip = { backToToday() },
                onFeedback = { v, agree -> vm.feedback(v, agree) },
                onRetry = { vm.resetScan(); nav.navigate(Routes.SCAN) { popUpTo(Routes.TODAY) } },
                modifier = Modifier.safeDrawingPadding(),
            )
        }
        composable(Routes.SETTINGS) {
            SetupScreen(
                existing = profile.profile,
                onSave = { vm.saveProfile(it); nav.popBackStack() },
                modifier = Modifier.safeDrawingPadding(),
            )
        }
    }
}
