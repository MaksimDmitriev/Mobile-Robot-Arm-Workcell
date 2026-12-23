package sg.maksim.robot.workcell.domain.model

data class RobotState(
    /** Angles reported by the robot, keyed by joint ID (e.g. J6). Missing joints have no reading. */
    val jointAnglesDegrees: Map<String, Float> = emptyMap(),
    /** Advances on every successful readback, including identical readings. */
    val readbackRevision: Long = 0,
    /** Controller-derived gripper position in cm, or EMPTY when unavailable. */
    val endEffectorPosition: EndEffectorPosition = EndEffectorPosition.EMPTY,
    val hasControl: Boolean? = null,
) {
    companion object {
        val EMPTY = RobotState()
    }
}
