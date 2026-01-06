// ui/view/main/screens/StatusScreen.kt
package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.domain.RobotMode
import sg.maksim.robot.workcell.ui.view.RoboPilotUiState
import sg.maksim.robot.workcell.ui.view.main.components.DataCard
import sg.maksim.robot.workcell.ui.view.main.components.JointBar
import sg.maksim.robot.workcell.ui.view.main.components.StatusIndicator

@Composable
fun StatusScreen(ui: RoboPilotUiState) {
    val robot = ui.robot

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DataCard(title = "Connection") {
            StatusIndicator("Connected", if (robot?.connected == true) "Yes" else "No")
            StatusIndicator("Mode", robot?.mode?.name ?: RobotMode.IDLE.name)
        }

        DataCard(title = "Joints") {
            val joints = robot?.joints ?: emptyList()
            if (joints.isEmpty()) {
                Text("No joint data")
            } else {
                joints.forEachIndexed { idx, deg ->
                    JointBar(jointName = "J${idx + 1}", degrees = deg)
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        DataCard(title = "TCP Position") {
            val p = robot?.position
            StatusIndicator("X", p?.x?.toString() ?: "—")
            StatusIndicator("Y", p?.y?.toString() ?: "—")
            StatusIndicator("Z", p?.z?.toString() ?: "—")
        }

        DataCard(title = "Errors") {
            val errors = robot?.errors ?: emptyList()
            if (errors.isEmpty()) {
                Text("No errors")
            } else {
                errors.forEach { Text("• $it") }
            }
        }
    }
}
