package sg.maksim.robot.workcell.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import sg.maksim.robot.workcell.domain.model.JointDirection

@Serializable
internal data class EndEffectorPositionPayload(val x: Float, val y: Float, val z: Float)

@Serializable
internal data class RobotErrorResponse(
    val error: String? = null,
)

@Serializable
internal data class RobotStateResponse(
    val joints: Map<String, Float>,
    @SerialName("end_effector_position") val endEffectorPosition: EndEffectorPositionPayload,
)

@Serializable
internal data class JointStepRequest(val direction: JointDirection)
