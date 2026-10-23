package sg.maksim.robot.workcell.ui.view

sealed class RobotUiState {
    data object Disconnected : RobotUiState()

    data object Connected : RobotUiState()

    sealed class Active : RobotUiState()

    data object Connecting : Active()

    data object ExecutingCommand : Active()

    data class Error(val message: String) : RobotUiState()
}
