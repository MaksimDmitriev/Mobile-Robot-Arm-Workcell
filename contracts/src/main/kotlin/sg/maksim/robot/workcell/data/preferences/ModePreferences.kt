package sg.maksim.robot.workcell.data.preferences

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.OperationMode

interface ModePreferences {
    val mode: Flow<OperationMode>

    suspend fun setMode(mode: OperationMode)
}
