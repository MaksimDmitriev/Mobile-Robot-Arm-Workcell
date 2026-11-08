package sg.maksim.robot.workcell.domain.repository

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotState

interface RobotControlRepository {
    fun observeRobotState(): Flow<RobotState>

    suspend fun connect()

    suspend fun setEndEffectorPosition(position: EndEffectorPosition)

    suspend fun stepJoint(
        jointId: String,
        direction: JointDirection,
    )

    suspend fun setJointAngles(angles: Map<String, Float>)

    /**
     * Immediately stop robot motion (best-effort).
     *
     * Note: current implementation is a placeholder until the real robot control layer is wired in.
     */
    suspend fun emergencyStop()
}
