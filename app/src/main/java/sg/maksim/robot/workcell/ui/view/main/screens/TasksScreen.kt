// ui/view/main/screens/TasksScreen.kt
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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.domain.RobotPosition
import sg.maksim.robot.workcell.ui.view.RoboPilotUiState
import sg.maksim.robot.workcell.ui.view.main.components.DataCard

@Composable
fun TasksScreen(
    ui: RoboPilotUiState,
    onExecute: (pick: RobotPosition, place: RobotPosition) -> Unit,
    onMove: () -> Unit,
    onPick: () -> Unit,
    onPlace: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DataCard(title = "Quick Actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onMove) { Text("Move") }
                Button(onClick = onPick) { Text("Pick") }
                Button(onClick = onPlace) { Text("Place") }
            }
        }

        DataCard(title = "Presets") {
            ui.presets.forEach { preset ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(preset.name, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Text("Pick: ${preset.pick}")
                        Text("Place: ${preset.place}")
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { onExecute(preset.pick, preset.place) }) {
                            Text("Execute")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            if (ui.presets.isEmpty()) Text("No presets")
        }
    }
}
