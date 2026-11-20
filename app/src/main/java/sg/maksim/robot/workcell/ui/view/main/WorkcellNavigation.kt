package sg.maksim.robot.workcell.ui.view.main

import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.ui.view.RobotUiState

internal class WorkcellNavigation(
    val route: NavRoutes,
    val robotUiState: RobotUiState,
    private val canStopAuto: Boolean = true,
    val onRouteChange: (NavRoutes) -> Unit,
) {
    val autoActive: Boolean
        get() = robotUiState == RobotUiState.ExecutingAutoCommand

    val showAutoStop: Boolean
        get() = autoActive && canStopAuto

    fun isEnabled(destination: NavRoutes): Boolean = !autoActive || destination == NavRoutes.AUTO_CONTROL
}
