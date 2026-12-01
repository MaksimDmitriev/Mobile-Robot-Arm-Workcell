package sg.maksim.robot.workcell.nav

import androidx.compose.runtime.Composable
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.view.main.screens.ControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen

@Composable
fun AppNavHost(
    route: NavRoutes,
    showAutoStop: Boolean = false,
) {
    when (route) {
        NavRoutes.MANUAL_CONTROL -> ControlScreen(desiredMode = OperationMode.MANUAL)
        NavRoutes.AUTO_CONTROL -> ControlScreen(desiredMode = OperationMode.AUTO, showAutoStop = showAutoStop)
        NavRoutes.SETTINGS -> SettingsScreen()
    }
}
