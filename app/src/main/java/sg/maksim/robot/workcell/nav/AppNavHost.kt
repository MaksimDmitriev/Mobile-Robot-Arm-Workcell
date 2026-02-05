package sg.maksim.robot.workcell.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.main.screens.CameraScreen
import sg.maksim.robot.workcell.ui.view.main.screens.ControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen
import sg.maksim.robot.workcell.ui.view.main.screens.StatusScreen

@Composable
fun AppNavHost(route: NavRoutes) {
    Box(
        // Screen edge padding
        modifier = Modifier.padding(Dimens.paddingMedium),
    ) {
        when (route) {
            NavRoutes.STATUS -> StatusScreen()
            NavRoutes.CONTROL -> ControlScreen()
            NavRoutes.CAMERA -> CameraScreen()
            NavRoutes.SETTINGS -> SettingsScreen()
        }
    }
}
