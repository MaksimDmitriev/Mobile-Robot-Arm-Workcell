package sg.maksim.robot.workcell.ui.view

data class RobotControlUiState(
    val jointAnglesDegrees: Map<String, Float> = emptyMap(),
    val robotUiState: RobotUiState = RobotUiState.Disconnected,
)
