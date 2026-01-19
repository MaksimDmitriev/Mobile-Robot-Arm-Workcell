package sg.maksim.robot.workcell.nav

import androidx.compose.runtime.Composable
import sg.maksim.robot.workcell.ui.view.main.screens.CameraScreen
import sg.maksim.robot.workcell.ui.view.main.screens.ControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen
import sg.maksim.robot.workcell.ui.view.main.screens.StatusScreen

@Composable
fun AppNavHost(route: NavRoutes) {
    when (route) {
        NavRoutes.STATUS -> StatusScreen()
        NavRoutes.CONTROL -> ControlScreen()
        NavRoutes.CAMERA -> CameraScreen()
        NavRoutes.SETTINGS -> SettingsScreen()
    }
}
