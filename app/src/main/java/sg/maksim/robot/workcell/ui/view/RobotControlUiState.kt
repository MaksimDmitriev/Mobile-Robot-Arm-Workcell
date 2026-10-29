package sg.maksim.robot.workcell.ui.view

import sg.maksim.robot.workcell.domain.model.RobotState

data class RobotControlUiState(
    val readings: RobotState = RobotState.EMPTY,
    val robotUiState: RobotUiState = RobotUiState.Disconnected,
)
