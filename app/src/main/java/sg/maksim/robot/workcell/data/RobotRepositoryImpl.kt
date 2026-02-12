package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.onStart
import sg.maksim.robot.workcell.domain.OperationMode
import sg.maksim.robot.workcell.domain.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.RobotRepository
import sg.maksim.robot.workcell.domain.RobotState
import sg.maksim.robot.workcell.domain.TaskPreset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RobotRepositoryImpl
    @Inject
    constructor(
        private val modePreferences: ModePreferences,
        private val connectionPreferences: ConnectionPreferences,
    ) : RobotRepository {
        override fun observeRobotState(): Flow<RobotState> =
            emptyFlow<RobotState>()
                .onStart { emit(RobotState.EMPTY) }

        override fun observeTaskPresets(): Flow<List<TaskPreset>> =
            emptyFlow<List<TaskPreset>>()
                .onStart { emit(emptyList()) }

        override fun observeMode(): Flow<OperationMode> = modePreferences.mode

        override fun observeConnectionSettings(): Flow<RobotConnectionSettings> = connectionPreferences.connection

        override suspend fun setMode(mode: OperationMode) {
            modePreferences.setMode(mode)
        }

        override suspend fun setConnectionSettings(settings: RobotConnectionSettings) {
            connectionPreferences.setConnection(settings)
        }

        override suspend fun emergencyStop() {
            // Best-effort safe fallback: drop back to MANUAL mode.
            // When robot control is implemented, this should call the controller's stop endpoint.
            modePreferences.setMode(OperationMode.MANUAL)
        }
    }
