package sg.maksim.robot.workcell.ui.view

data class WorkcellUiState(
    val app: AppUiState = AppUiState(),
    val robot: RobotControlUiState = RobotControlUiState(),
)
