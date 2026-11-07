package sg.maksim.robot.workcell.domain.repository

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings

interface AppRepository {
    fun observeMode(): Flow<OperationMode>

    fun observeConnectionSettings(): Flow<RobotConnectionSettings>

    suspend fun setMode(mode: OperationMode)

    suspend fun setConnectionSettings(settings: RobotConnectionSettings)
}
