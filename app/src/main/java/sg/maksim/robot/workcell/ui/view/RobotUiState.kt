package sg.maksim.robot.workcell.ui.view

sealed class RobotUiState {
    data object Disconnected : RobotUiState()

    data object Connected : RobotUiState()

    sealed class Active : RobotUiState()

    data object Connecting : Active()

    data object ExecutingManualCommand : Active()

    data object ExecutingAutoCommand : Active()
}

enum class LinkStatus {
    Disconnected,
    Connecting,
    Connected,
}

val RobotUiState.linkStatus: LinkStatus
    get() =
        when (this) {
            RobotUiState.Disconnected -> LinkStatus.Disconnected
            RobotUiState.Connecting -> LinkStatus.Connecting
            RobotUiState.Connected,
            RobotUiState.ExecutingManualCommand,
            RobotUiState.ExecutingAutoCommand,
            -> LinkStatus.Connected
        }

fun RobotUiState.canExecuteCommand(): Boolean = linkStatus == LinkStatus.Connected && this !is RobotUiState.Active
