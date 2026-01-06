// nav/AppNavHost.kt
package sg.maksim.robot.workcell.nav

import androidx.compose.runtime.Composable
import sg.maksim.robot.workcell.ui.view.RoboPilotUiState
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel
import sg.maksim.robot.workcell.ui.view.main.screens.CameraScreen
import sg.maksim.robot.workcell.ui.view.main.screens.ControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.StatusScreen
import sg.maksim.robot.workcell.ui.view.main.screens.TasksScreen

@Composable
fun AppNavHost(
    route: NavRoutes,
    ui: RoboPilotUiState,
    vm: RoboPilotViewModel,
    onToast: (String) -> Unit,
) {
    when (route) {
        NavRoutes.STATUS -> StatusScreen(ui = ui)
        NavRoutes.CONTROL ->
            ControlScreen(
                ui = ui,
                onJog = { axis, dir -> onToast("Jog $axis ${if (dir > 0) "+" else "-"}") },
                onGripper = { open ->
                    vm.setGripper(open)
                    onToast("Gripper ${if (open) "opened" else "closed"}")
                },
            )
        NavRoutes.TASKS ->
            TasksScreen(
                ui = ui,
                onExecute = { pick, place -> onToast("Execute: pick=$pick place=$place") },
                onMove = { onToast("Move") },
                onPick = { onToast("Pick") },
                onPlace = { onToast("Place") },
            )
        NavRoutes.CAMERA ->
            CameraScreen(
                onCalibrate = { onToast("Camera calibration started...") },
                onCapture = { onToast("Frame captured") },
            )
    }
}
