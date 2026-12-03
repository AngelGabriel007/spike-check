package com.spikecheck.app.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spikecheck.app.ui.theme.SpikeCheckTheme

/** Shown by Health Connect when the person asks why Spike Check wants their activity data. */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpikeCheckTheme {
                Surface {
                    Column(Modifier.padding(24.dp)) {
                        Text(
                            "Why Spike Check reads your activity",
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            "Spike Check reads today's active calories and workouts so it can show " +
                                "calories out next to calories in. The data stays on your phone and is " +
                                "never uploaded or shared.",
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                        Button(onClick = { finish() }) { Text("Close") }
                    }
                }
            }
        }
    }
}
