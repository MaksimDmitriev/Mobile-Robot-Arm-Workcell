package sg.maksim.robot.workcell.domain.repository

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotState

interface RobotControlRepository {
    fun observeRobotState(): Flow<RobotState>

    suspend fun connect()

    /** Checks the configured robot for valid state without publishing new readings. */
    suspend fun checkConnection()

    suspend fun setEndEffectorPosition(position: EndEffectorPosition)

    suspend fun stepJoint(
        jointId: String,
        direction: JointDirection,
    )

    suspend fun jogJoint(
        jointId: String,
        direction: JointDirection,
        released: Deferred<Unit>,
    )

    suspend fun setJointAngles(angles: Map<String, Float>)

    suspend fun runAuto(onStatus: (AutoRun) -> Unit)

    suspend fun stopAuto(runId: String)
}
