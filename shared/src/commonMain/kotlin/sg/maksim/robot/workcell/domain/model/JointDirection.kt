package sg.maksim.robot.workcell.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class JointDirection {
    @SerialName("increase")
    INCREASE,

    @SerialName("decrease")
    DECREASE,
}
