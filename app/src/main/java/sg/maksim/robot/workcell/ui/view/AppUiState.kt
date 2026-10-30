package sg.maksim.robot.workcell.ui.view

import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings

data class AppUiState(
    val selectedMode: OperationMode = OperationMode.MANUAL,
    val connectionSettings: RobotConnectionSettings = RobotConnectionSettings.DEFAULT,
    val pendingCrashReportsCount: Int = 0,
)
