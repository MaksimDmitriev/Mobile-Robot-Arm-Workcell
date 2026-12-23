package sg.maksim.robot.workcell.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.JointJogAction

@Serializable
internal data class EndEffectorPositionPayload(val x: Float, val y: Float, val z: Float)

@Serializable
internal data class RobotErrorResponse(
    val error: String? = null,
)

@Serializable
internal data class RobotControlResponse(
    @SerialName("has_control") val hasControl: Boolean,
)

@Serializable
internal data class RobotStateResponse(
    val joints: Map<String, Float>,
    @SerialName("end_effector_position") val endEffectorPosition: EndEffectorPositionPayload,
    @SerialName("has_control") val hasControl: Boolean? = null,
)

@Serializable
internal data class JointStepRequest(val direction: JointDirection)

@Serializable
internal data class JointJogRequest(
    val action: JointJogAction,
    @SerialName("jog_id") val jogId: String,
    val direction: JointDirection? = null,
)
