package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import sg.maksim.robot.workcell.data.preferences.ConnectionPreferences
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
        private val connectionPreferences: ConnectionPreferences,
    ) : RobotRepository {
        private val robotState = MutableStateFlow(RobotState.EMPTY)

        override fun observeRobotState(): Flow<RobotState> =
            robotState.asStateFlow()

        override fun observeTaskPresets(): Flow<List<TaskPreset>> =
            flowOf(emptyList())

        override fun observeMode(): Flow<OperationMode> =
            observeRobotState()
                .map { it.mode }
                .distinctUntilChanged()

        override fun observeConnectionSettings(): Flow<RobotConnectionSettings> = connectionPreferences.connection

        override suspend fun setMode(mode: OperationMode) {
            // Mode source of truth is robot telemetry. This command will be wired to robot control later.
        }

        override suspend fun setConnectionSettings(settings: RobotConnectionSettings) {
            connectionPreferences.setConnection(settings)
        }

        override suspend fun emergencyStop() {
            // Best-effort placeholder until robot control layer is implemented.
        }
    }
