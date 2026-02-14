package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.onStart
import sg.maksim.robot.workcell.data.preferences.ConnectionPreferences
import sg.maksim.robot.workcell.data.source.RobotModeDataSource
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.model.TaskPreset
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RobotRepositoryImpl
    @Inject
    constructor(
        private val robotModeDataSource: RobotModeDataSource,
        private val connectionPreferences: ConnectionPreferences,
    ) : RobotRepository {
        override fun observeRobotState(): Flow<RobotState> =
            emptyFlow<RobotState>()
                .onStart { emit(RobotState.EMPTY) }

        override fun observeTaskPresets(): Flow<List<TaskPreset>> =
            emptyFlow<List<TaskPreset>>()
                .onStart { emit(emptyList()) }

        override fun observeMode(): Flow<OperationMode> = robotModeDataSource.mode

        override fun observeConnectionSettings(): Flow<RobotConnectionSettings> = connectionPreferences.connection

        override suspend fun setMode(mode: OperationMode) {
            robotModeDataSource.setMode(mode)
        }

        override suspend fun setConnectionSettings(settings: RobotConnectionSettings) {
            connectionPreferences.setConnection(settings)
        }

        override suspend fun emergencyStop() {
            // Best-effort safe fallback: drop back to MANUAL mode.
            // When robot control is implemented, this should call the controller's stop endpoint.
            robotModeDataSource.setMode(OperationMode.MANUAL)
        }
    }
