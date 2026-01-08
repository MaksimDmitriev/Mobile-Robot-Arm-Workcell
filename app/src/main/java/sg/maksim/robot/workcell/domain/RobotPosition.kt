package sg.maksim.robot.workcell.domain

data class RobotPosition(val x: Float, val y: Float, val z: Float)

data class RobotState(
    val connected: Boolean,
    val mode: RobotMode,
    val position: RobotPosition,
    val gripperOpen: Boolean,
    val errors: List<String>,
)

data class TaskPreset(
    val id: String,
    val name: String,
    val pick: RobotPosition,
    val place: RobotPosition,
)
