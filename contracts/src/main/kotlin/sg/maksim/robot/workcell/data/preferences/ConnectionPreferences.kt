package sg.maksim.robot.workcell.data.preferences

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings

interface ConnectionPreferences {
    val connection: Flow<RobotConnectionSettings>

    suspend fun setConnection(settings: RobotConnectionSettings)
}
