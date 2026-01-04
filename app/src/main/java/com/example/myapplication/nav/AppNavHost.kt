// nav/AppNavHost.kt
package com.example.myapplication.nav

import androidx.compose.runtime.*
import com.example.myapplication.ui.view.main.screens.CameraScreen
import com.example.myapplication.ui.view.main.screens.ControlScreen
import com.example.myapplication.ui.view.main.screens.StatusScreen
import com.example.myapplication.ui.view.main.screens.TasksScreen
import com.example.myapplication.ui.view.RoboPilotUiState
import com.example.myapplication.ui.view.RoboPilotViewModel

@Composable
fun AppNavHost(
    route: NavRoutes,
    ui: RoboPilotUiState,
    vm: RoboPilotViewModel,
    onToast: (String) -> Unit,
) {
    when (route) {
        NavRoutes.STATUS -> StatusScreen(ui = ui)
        NavRoutes.CONTROL -> ControlScreen(
            ui = ui,
            onJog = { axis, dir -> onToast("Jog $axis ${if (dir > 0) "+" else "-"}") },
            onGripper = { open -> vm.setGripper(open); onToast("Gripper ${if (open) "opened" else "closed"}") }
        )
        NavRoutes.TASKS -> TasksScreen(
            ui = ui,
            onExecute = { pick, place -> onToast("Execute: pick=$pick place=$place") },
            onMove = { onToast("Move") },
            onPick = { onToast("Pick") },
            onPlace = { onToast("Place") }
        )
        NavRoutes.CAMERA -> CameraScreen(
            onCalibrate = { onToast("Camera calibration started...") },
            onCapture = { onToast("Frame captured") }
        )
    }
}
