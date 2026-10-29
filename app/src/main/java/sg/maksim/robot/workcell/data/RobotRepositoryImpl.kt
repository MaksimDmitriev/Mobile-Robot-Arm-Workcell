package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@Suppress("TooManyFunctions")
class RobotRepositoryImpl
    @Inject
    constructor(
        private val robotModeDataSource: RobotModeDataSource,
        private val connectionPreferences: ConnectionPreferences,
        private val robotJointDataSource: RobotJointDataSource,
    ) : RobotRepository {
        private val robotState = MutableStateFlow(RobotState.EMPTY)
        private var readbackRevision = 0L

        override fun observeRobotState(): Flow<RobotState> = robotState.asStateFlow()

        override suspend fun setEndEffectorPosition(position: EndEffectorPosition) {
            try {
                val settings = connectionPreferences.connection.first()
                val readings = robotJointDataSource.setEndEffectorPosition(settings, position)
                publishReadback(readings)
            } catch (exception: RobotCommandRejectedException) {
                throw exception
            } catch (exception: IOException) {
                robotState.value = RobotState.EMPTY
                throw exception
            }
        }

        override suspend fun connect() {
            robotState.value = RobotState.EMPTY
            val settings = connectionPreferences.connection.first()
            publishReadback(robotJointDataSource.readRobotState(settings))
        }

        override suspend fun stepJoint(
            jointId: String,
            direction: JointDirection,
        ) {
            JointAngle.validateJointId(jointId)
            try {
                val settings = connectionPreferences.connection.first()
                val readings = robotJointDataSource.stepJoint(settings, jointId, direction)
                publishReadback(readings)
            } catch (exception: RobotCommandRejectedException) {
                throw exception
            } catch (exception: IOException) {
                robotState.value = RobotState.EMPTY
                throw exception
            }
        }

        override suspend fun setJointAngles(angles: Map<String, Float>) {
            JointAngle.validate(angles)
            try {
                val settings = connectionPreferences.connection.first()
                val readings = robotJointDataSource.setJointAngles(settings, angles)
                publishReadback(readings)
            } catch (exception: RobotCommandRejectedException) {
                throw exception
            } catch (exception: IOException) {
                robotState.value = RobotState.EMPTY
                throw exception
            }
        }

        private fun publishReadback(readings: RobotState) {
            robotState.value = readings.copy(readbackRevision = ++readbackRevision)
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
