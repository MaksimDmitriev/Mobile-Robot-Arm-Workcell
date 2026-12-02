package sg.maksim.robot.workcell.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.AutoRunStatus
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.repository.RobotControlRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

private const val AUTO_POLL_INTERVAL_MILLIS = 500L

@Singleton
class RobotControlRepositoryImpl
    @Inject
    constructor(
        private val connectionPreferences: ConnectionPreferences,
        private val robotJointDataSource: RobotJointDataSource,
    ) : RobotControlRepository {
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

        override suspend fun checkConnection() {
            val settings = connectionPreferences.connection.first()
            robotJointDataSource.readRobotState(settings)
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

        override suspend fun runAuto(onStatus: (AutoRun) -> Unit) {
            val settings = connectionPreferences.connection.first()
            try {
                var run = robotJointDataSource.startAuto(settings)
                val runId = run.runId ?: throw RobotApiException("Robot did not return an Auto run ID")
                while (true) {
                    if (run.runId != runId) throw RobotApiException("Auto run status is no longer available")
                    onStatus(run)
                    when (run.status) {
                        AutoRunStatus.Running, AutoRunStatus.Stopping -> {
                            delay(AUTO_POLL_INTERVAL_MILLIS.milliseconds)
                            run = robotJointDataSource.readAuto(settings)
                        }
                        AutoRunStatus.Completed, AutoRunStatus.Stopped -> {
                            publishReadback(robotJointDataSource.readRobotState(settings))
                            return
                        }
                        AutoRunStatus.Failed -> throw RobotApiException(run.error ?: "Auto cycle failed")
                        AutoRunStatus.Idle -> throw RobotApiException("Robot did not start an Auto run")
                    }
                }
            } catch (exception: RobotCommandRejectedException) {
                throw exception
            } catch (exception: IOException) {
                robotState.value = RobotState.EMPTY
                throw exception
            }
        }

        override suspend fun stopAuto(runId: String) {
            robotJointDataSource.stopAuto(connectionPreferences.connection.first(), runId)
        }
    }
