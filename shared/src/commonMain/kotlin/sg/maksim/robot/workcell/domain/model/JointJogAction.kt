package sg.maksim.robot.workcell.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class JointJogAction {
    @SerialName("start")
    START,

    @SerialName("keepalive")
    KEEPALIVE,

    @SerialName("stop")
    STOP,
}
