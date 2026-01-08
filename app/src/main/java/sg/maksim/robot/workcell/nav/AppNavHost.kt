package sg.maksim.robot.workcell.nav

import androidx.compose.runtime.Composable
import sg.maksim.robot.workcell.ui.view.main.screens.StatusScreen
import sg.maksim.robot.workcell.ui.view.main.screens.TasksScreen

@Composable
fun AppNavHost(
    route: NavRoutes
) {
    when (route) {
        NavRoutes.STATUS -> StatusScreen()
        NavRoutes.TASKS -> TasksScreen()
    }
}
