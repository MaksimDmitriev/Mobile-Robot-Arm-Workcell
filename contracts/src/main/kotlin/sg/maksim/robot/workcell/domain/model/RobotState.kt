package sg.maksim.robot.workcell.domain.model

data class RobotState(
    /** Angles reported by the robot, keyed by joint ID (e.g. J6). Missing joints have no reading. */
    val jointAnglesDegrees: Map<String, Float> = emptyMap(),
) {
    companion object {
        val EMPTY = RobotState()
    }
}
