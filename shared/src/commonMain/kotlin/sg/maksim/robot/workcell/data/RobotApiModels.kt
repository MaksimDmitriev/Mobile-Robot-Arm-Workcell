package sg.maksim.robot.workcell.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class EndEffectorPositionRequest(val x: Float, val y: Float, val z: Float)

@Serializable
internal data class SetJointAngleRequest(
    @SerialName("angle_degrees") val angleDegrees: Float,
)

@Serializable
internal data class RobotStateResponse(
    val joints: Map<String, JointReadingResponse>,
)

@Serializable
internal data class JointReadingResponse(
    @SerialName("angle_degrees") val angleDegrees: Float,
)

@Serializable
internal data class RobotErrorResponse(
    val error: String? = null,
)
