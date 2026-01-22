package sg.maksim.robot.workcell.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.ui.view.main.screens.CameraScreen
import sg.maksim.robot.workcell.ui.view.main.screens.ControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen
import sg.maksim.robot.workcell.ui.view.main.screens.StatusScreen

@Composable
fun AppNavHost(route: NavRoutes) {
    Box(
        modifier = Modifier.padding(16.dp),
    ) {
        when (route) {
            NavRoutes.STATUS -> StatusScreen()
            NavRoutes.CONTROL -> ControlScreen()
            NavRoutes.CAMERA -> CameraScreen()
            NavRoutes.SETTINGS -> SettingsScreen()
        }
    }
}
