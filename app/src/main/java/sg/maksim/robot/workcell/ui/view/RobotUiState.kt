package sg.maksim.robot.workcell.ui.view

import androidx.annotation.StringRes
import sg.maksim.robot.workcell.R

sealed class RobotUiState(
    @param:StringRes @get:StringRes internal val statusLabelRes: Int,
) {
    data object Disconnected : RobotUiState(R.string.robot_status_not_connected)

    data object Connected : RobotUiState(R.string.robot_status_connected)

    sealed class Active(
        @StringRes statusLabelRes: Int,
    ) : RobotUiState(statusLabelRes)

    data object Connecting : Active(R.string.robot_status_connecting)

    data object ExecutingManualCommand : Active(R.string.robot_status_in_progress)

    data object ExecutingAutoCommand : Active(R.string.robot_status_in_progress)

    companion object {
        internal val statusLabelResources: Set<Int> by lazy {
            setOf(
                Disconnected.statusLabelRes,
                Connecting.statusLabelRes,
                Connected.statusLabelRes,
                ExecutingManualCommand.statusLabelRes,
                ExecutingAutoCommand.statusLabelRes,
            )
        }
    }
}

fun RobotUiState.canExecuteCommand(): Boolean = this == RobotUiState.Connected
