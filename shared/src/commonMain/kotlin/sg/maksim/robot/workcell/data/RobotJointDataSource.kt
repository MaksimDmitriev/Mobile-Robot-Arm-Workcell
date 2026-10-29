package sg.maksim.robot.workcell.data

import kotlinx.io.IOException
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.coroutines.cancellation.CancellationException

interface RobotJointDataSource {
    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    suspend fun setEndEffectorPosition(
        settings: RobotConnectionSettings,
        position: EndEffectorPosition,
    ): Map<String, Float>

    @Throws(CancellationException::class, IOException::class)
    suspend fun readJointAngles(settings: RobotConnectionSettings): Map<String, Float>

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    suspend fun setJointAngle(
        settings: RobotConnectionSettings,
        jointId: String,
        degrees: Float,
    ): Map<String, Float>
}
