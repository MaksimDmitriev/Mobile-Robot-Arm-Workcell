package sg.maksim.robot.workcell.data

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.AutoRunStatus
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.JointJogAction
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.repository.RobotControlRepository
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

private const val AUTO_POLL_INTERVAL_MILLIS = 500L
private const val JOG_KEEPALIVE_MILLIS = 250L

@Singleton
@Suppress("TooManyFunctions")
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
            robotJointDataSource.claimControl(settings)
            val readings = robotJointDataSource.readRobotState(settings)
            publishReadback(readings)
            if (readings.hasControl == false) throw RobotControlLostException()
        }

        override suspend fun checkConnection() {
            val settings = connectionPreferences.connection.first()
            val ownsControl =
                robotJointDataSource.hasControl(settings) ?: robotJointDataSource.readRobotState(settings).hasControl
            if (ownsControl == false) throw RobotControlLostException()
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

        override suspend fun jogJoint(
            jointId: String,
            direction: JointDirection,
            released: Deferred<Unit>,
        ) {
            val settings = connectionPreferences.connection.first()
            if (released.isCompleted) return
            val jogId = UUID.randomUUID().toString()
            try {
                robotJointDataSource.updateJointJog(settings, jointId, jogId, JointJogAction.START, direction)
                maintainJointJog(settings, jointId, jogId, released)
            } catch (exception: RobotCommandRejectedException) {
                throw exception
            } catch (exception: IOException) {
                robotState.value = RobotState.EMPTY
                throw exception
            }
        }

        private suspend fun maintainJointJog(
            settings: RobotConnectionSettings,
            jointId: String,
            jogId: String,
            released: Deferred<Unit>,
        ) {
            try {
                while (withTimeoutOrNull(JOG_KEEPALIVE_MILLIS.milliseconds) { released.await() } == null) {
                    if (released.isCompleted) break
                    robotJointDataSource.updateJointJog(settings, jointId, jogId, JointJogAction.KEEPALIVE)
                }
            } finally {
                withContext(NonCancellable) { stopJointJog(settings, jointId, jogId) }
            }
        }

        private suspend fun stopJointJog(
            settings: RobotConnectionSettings,
            jointId: String,
            jogId: String,
        ) {
            try {
                robotJointDataSource.updateJointJog(settings, jointId, jogId, JointJogAction.STOP)
            } catch (exception: IOException) {
                throw IOException("Could not confirm the joint stopped. Check robot state.", exception)
            }
            publishReadback(robotJointDataSource.readRobotState(settings))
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
