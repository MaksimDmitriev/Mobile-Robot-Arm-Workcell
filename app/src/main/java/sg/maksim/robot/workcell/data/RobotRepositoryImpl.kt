package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RobotRepositoryImpl
    @Inject
    constructor(
        private val robotModeDataSource: RobotModeDataSource,
        private val connectionPreferences: ConnectionPreferences,
        private val robotJointDataSource: RobotJointDataSource,
    ) : RobotRepository {
        private val robotState = MutableStateFlow(RobotState.EMPTY)

        override fun observeRobotState(): Flow<RobotState> = robotState.asStateFlow()

        override suspend fun setEndEffectorPosition(position: EndEffectorPosition) {
            try {
                val settings = connectionPreferences.connection.first()
                val angles = robotJointDataSource.setEndEffectorPosition(settings, position)
                robotState.value = RobotState(jointAnglesDegrees = angles)
            } catch (exception: IOException) {
                robotState.value = RobotState.EMPTY
                throw exception
            }
        }

        override suspend fun connect() {
            robotState.value = RobotState.EMPTY
            val angles = robotJointDataSource.readJointAngles(connectionPreferences.connection.first())
            robotState.value = RobotState(jointAnglesDegrees = angles)
        }

        override suspend fun setJointAngle(
            jointId: String,
            degrees: Float,
        ) {
            JointAngle.validate(jointId, degrees)
            try {
                val settings = connectionPreferences.connection.first()
                val angles = robotJointDataSource.setJointAngle(settings, jointId, degrees)
                robotState.value = RobotState(jointAnglesDegrees = angles)
            } catch (exception: IOException) {
                robotState.value = RobotState.EMPTY
                throw exception
            }
        }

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
