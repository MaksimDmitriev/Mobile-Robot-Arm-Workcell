package sg.maksim.robot.workcell.domain.model

import kotlinx.serialization.Serializable

/** One mobile event in the dashboard's POST /api/events format. */
@Serializable
data class MobileEvent(
    val clientEventId: String,
    val occurredAt: String,
    val event: String,
    val params: Map<String, String?>,
)
