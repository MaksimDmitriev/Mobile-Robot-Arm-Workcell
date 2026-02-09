package sg.maksim.robot.workcell.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf

interface RobotRepository {
    fun observeRobotState(): Flow<RobotState>

    fun observeTaskPresets(): Flow<List<TaskPreset>>

    fun observeMode(): Flow<OperationMode>

    fun observeConnectionSettings(): Flow<RobotConnectionSettings>

    suspend fun setMode(mode: OperationMode)

    suspend fun setConnectionSettings(settings: RobotConnectionSettings)

    /**
     * Immediately stop robot motion (best-effort).
     *
     * Note: current implementation is a placeholder until the real robot control layer is wired in.
     */
    suspend fun emergencyStop()

    companion object {
        val EMPTY =
            object : RobotRepository {
                override fun observeRobotState(): Flow<RobotState> = emptyFlow()

                override fun observeTaskPresets(): Flow<List<TaskPreset>> = flowOf(emptyList())

                override fun observeMode(): Flow<OperationMode> = flowOf(OperationMode.MANUAL)

                @Suppress("MaxLineLength")
                override fun observeConnectionSettings(): Flow<RobotConnectionSettings> = flowOf(RobotConnectionSettings.DEFAULT)

                override suspend fun setMode(mode: OperationMode) {}

                override suspend fun setConnectionSettings(settings: RobotConnectionSettings) {}

                override suspend fun emergencyStop() {}
            }
    }
}
