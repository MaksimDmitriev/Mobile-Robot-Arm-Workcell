package sg.maksim.robot.workcell.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.model.TaskPreset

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
                override fun observeRobotState(): Flow<RobotState> = emptyRobotStateFlow()

                override fun observeTaskPresets(): Flow<List<TaskPreset>> = emptyTaskPresetsFlow()

                override fun observeMode(): Flow<OperationMode> = flowOf(OperationMode.MANUAL)

                override fun observeConnectionSettings(): Flow<RobotConnectionSettings> =
                    flowOf(RobotConnectionSettings.DEFAULT)

                override suspend fun setMode(mode: OperationMode) {}

                override suspend fun setConnectionSettings(settings: RobotConnectionSettings) {}

                override suspend fun emergencyStop() {}

                private fun emptyRobotStateFlow(): Flow<RobotState> =
                    emptyFlow<RobotState>()
                        .onStart {
                            emit(RobotState.EMPTY)
                        }

                private fun emptyTaskPresetsFlow(): Flow<List<TaskPreset>> =
                    emptyFlow<List<TaskPreset>>()
                        .onStart {
                            emit(emptyList())
                        }
            }
    }
}
