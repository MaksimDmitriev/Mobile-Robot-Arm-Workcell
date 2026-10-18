package sg.maksim.robot.workcell.domain.model

data class RobotPosition(val x: Float, val y: Float, val z: Float) {
    companion object {
        val EMPTY = RobotPosition(x = 0f, y = 0f, z = 0f)
    }
}

data class RobotState(
    val connected: Boolean,
    val position: RobotPosition,
    val gripperOpen: Boolean,
    /** Angles reported by the robot, keyed by joint ID (e.g. J6). Missing joints have no reading. */
    val jointAnglesDegrees: Map<String, Float> = emptyMap(),
) {
    companion object {
        val EMPTY = RobotState(connected = false, position = RobotPosition.EMPTY, gripperOpen = false)
    }
}

data class TaskPreset(
    val id: String,
    val name: String,
    val pick: RobotPosition,
    val place: RobotPosition,
) {
    companion object {
        val EMPTY = TaskPreset(id = "", name = "", pick = RobotPosition.EMPTY, place = RobotPosition.EMPTY)
    }
}
