package sg.maksim.robot.workcell.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AutoRun(
    @SerialName("run_id") val runId: String?,
    val status: AutoRunStatus,
    val milestone: AutoMilestone? = null,
    val error: String? = null,
)

@Serializable
enum class AutoMilestone {
    @SerialName("picked_from_1")
    PickedFrom1,

    @SerialName("placed_at_3")
    PlacedAt3,

    @SerialName("picked_from_2")
    PickedFrom2,

    @SerialName("placed_at_4")
    PlacedAt4,
}

@Serializable
enum class AutoRunStatus {
    @SerialName("idle")
    Idle,

    @SerialName("running")
    Running,

    @SerialName("stopping")
    Stopping,

    @SerialName("completed")
    Completed,

    @SerialName("stopped")
    Stopped,

    @SerialName("failed")
    Failed,
}
