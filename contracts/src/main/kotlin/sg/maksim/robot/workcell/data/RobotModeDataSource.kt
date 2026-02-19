package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.OperationMode

interface RobotModeDataSource {
    val mode: Flow<OperationMode>

    suspend fun setMode(mode: OperationMode)
}
