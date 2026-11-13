package sg.maksim.robot.workcell.ui.view

sealed class RobotUiState {
    data object Disconnected : RobotUiState()

    data object Connected : RobotUiState()

    sealed class Active : RobotUiState()

    data object Connecting : Active()

    data object ExecutingManualCommand : Active()

    data object ExecutingAutoCommand : Active()
}

fun RobotUiState.canExecuteCommand(): Boolean = this is RobotUiState.Connected
