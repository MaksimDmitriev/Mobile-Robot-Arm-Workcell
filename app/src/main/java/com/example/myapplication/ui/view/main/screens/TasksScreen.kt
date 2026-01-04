// ui/view/main/screens/TasksScreen.kt
package com.example.myapplication.ui.view.main.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.domain.RobotPosition
import com.example.myapplication.ui.view.RoboPilotUiState
import com.example.myapplication.ui.view.main.components.DataCard

@Composable
fun TasksScreen(
    ui: RoboPilotUiState,
    onExecute: (pick: RobotPosition, place: RobotPosition) -> Unit,
    onMove: () -> Unit,
    onPick: () -> Unit,
    onPlace: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
