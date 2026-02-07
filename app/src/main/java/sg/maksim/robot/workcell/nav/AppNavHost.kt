package sg.maksim.robot.workcell.nav

import androidx.compose.runtime.Composable
import sg.maksim.robot.workcell.ui.view.main.screens.AutoControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.ManualControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen

@Composable
fun AppNavHost(route: NavRoutes) {
    when (route) {
        NavRoutes.MANUAL_CONTROL -> ManualControlScreen()
        NavRoutes.AUTO_CONTROL -> AutoControlScreen()
        NavRoutes.SETTINGS -> SettingsScreen()
    }
}
