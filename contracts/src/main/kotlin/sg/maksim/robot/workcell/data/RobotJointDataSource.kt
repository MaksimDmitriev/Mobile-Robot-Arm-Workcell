package sg.maksim.robot.workcell.data

import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings

interface RobotJointDataSource {
    suspend fun readJointAngles(settings: RobotConnectionSettings): Map<String, Float>

    suspend fun setJointAngle(
        settings: RobotConnectionSettings,
        jointId: String,
        degrees: Float,
    ): Map<String, Float>
}
