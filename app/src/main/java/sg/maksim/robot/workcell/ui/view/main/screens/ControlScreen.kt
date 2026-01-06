// ui/view/main/screens/ControlScreen.kt
package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.ui.view.RoboPilotUiState
import sg.maksim.robot.workcell.ui.view.main.components.DataCard

@Composable
fun ControlScreen(
    ui: RoboPilotUiState,
    onJog: (axis: String, direction: Int) -> Unit,
    onGripper: (open: Boolean) -> Unit,
) {
    val gripperOpen = ui.robot?.gripperOpen ?: true

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DataCard(title = "Jog") {
            AxisRow("X", onJog)
            AxisRow("Y", onJog)
            AxisRow("Z", onJog)
        }

        DataCard(title = "Gripper") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { onGripper(true) }, enabled = !gripperOpen) { Text("Open") }
                Button(onClick = { onGripper(false) }, enabled = gripperOpen) { Text("Close") }
            }
            Spacer(Modifier.height(8.dp))
            Text("Current: ${if (gripperOpen) "Open" else "Closed"}")
        }
    }
}

@Composable
private fun AxisRow(
    axis: String,
    onJog: (axis: String, direction: Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            modifier = Modifier.weight(1f),
            onClick = { onJog(axis, -1) },
        ) { Text("$axis -") }

        OutlinedButton(
            modifier = Modifier.weight(1f),
            onClick = { onJog(axis, +1) },
        ) { Text("$axis +") }
    }
    Spacer(Modifier.height(8.dp))
}
