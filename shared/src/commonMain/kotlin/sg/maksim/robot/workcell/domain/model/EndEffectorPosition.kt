package sg.maksim.robot.workcell.domain.model

/** Requested gripper position in centimetres; reachability is checked by the robot. */
data class EndEffectorPosition(val x: Float, val y: Float, val z: Float) {
    init {
        require(x.isFinite() && y.isFinite() && z.isFinite()) { "Coordinates must be finite numbers" }
    }

    companion object {
        fun parse(
            x: String,
            y: String,
            z: String,
        ): EndEffectorPosition? {
            val parsedX = x.toFloatOrNull()?.takeIf { it.isFinite() }
            val parsedY = y.toFloatOrNull()?.takeIf { it.isFinite() }
            val parsedZ = z.toFloatOrNull()?.takeIf { it.isFinite() }
            return if (parsedX != null && parsedY != null && parsedZ != null) {
                EndEffectorPosition(parsedX, parsedY, parsedZ)
            } else {
                null
            }
        }
    }
}
