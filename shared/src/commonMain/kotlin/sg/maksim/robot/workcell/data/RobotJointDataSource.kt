package sg.maksim.robot.workcell.data

import kotlinx.io.IOException
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.JointJogAction
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import kotlin.coroutines.cancellation.CancellationException

interface RobotJointDataSource {
    @Throws(CancellationException::class, IOException::class)
    suspend fun claimControl(settings: RobotConnectionSettings) = Unit

    @Throws(CancellationException::class, IOException::class)
    suspend fun hasControl(settings: RobotConnectionSettings): Boolean? = null

    @Throws(CancellationException::class, IOException::class)
    suspend fun startAuto(settings: RobotConnectionSettings): AutoRun

    @Throws(CancellationException::class, IOException::class)
    suspend fun readAuto(settings: RobotConnectionSettings): AutoRun

    @Throws(CancellationException::class, IOException::class)
    suspend fun stopAuto(
        settings: RobotConnectionSettings,
        runId: String,
    )

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    suspend fun setEndEffectorPosition(
        settings: RobotConnectionSettings,
        position: EndEffectorPosition,
    ): RobotState

    @Throws(CancellationException::class, IOException::class)
    suspend fun readRobotState(settings: RobotConnectionSettings): RobotState

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    suspend fun stepJoint(
        settings: RobotConnectionSettings,
        jointId: String,
        direction: JointDirection,
    ): RobotState

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    suspend fun updateJointJog(
        settings: RobotConnectionSettings,
        jointId: String,
        jogId: String,
        action: JointJogAction,
        direction: JointDirection? = null,
    )

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    suspend fun setJointAngles(
        settings: RobotConnectionSettings,
        angles: Map<String, Float>,
    ): RobotState
}
