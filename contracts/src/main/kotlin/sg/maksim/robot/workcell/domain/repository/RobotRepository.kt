package sg.maksim.robot.workcell.domain.repository

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState

interface RobotRepository {
    fun observeRobotState(): Flow<RobotState>

    fun observeMode(): Flow<OperationMode>

    fun observeConnectionSettings(): Flow<RobotConnectionSettings>

    suspend fun connect()

    suspend fun setEndEffectorPosition(position: EndEffectorPosition)

    suspend fun stepJoint(
        jointId: String,
        direction: JointDirection,
    )

    suspend fun setJointAngles(angles: Map<String, Float>)

    suspend fun setMode(mode: OperationMode)

    suspend fun setConnectionSettings(settings: RobotConnectionSettings)

    /**
     * Immediately stop robot motion (best-effort).
     *
     * Note: current implementation is a placeholder until the real robot control layer is wired in.
     */
    suspend fun emergencyStop()
}
