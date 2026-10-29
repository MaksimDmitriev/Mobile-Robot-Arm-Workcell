package sg.maksim.robot.workcell.domain.model

object JointAngle {
    const val BASE_ID = "J6"
    const val SHOULDER_ID = "J5"
    const val ELBOW_ID = "J4"
    const val WRIST_ID = "J3"
    const val GRIPPER_ID = "J1"

    const val LIMIT = 90
    val jointIds = setOf(GRIPPER_ID, WRIST_ID, ELBOW_ID, SHOULDER_ID, BASE_ID)
    private val inputPattern = Regex("-?[0-9]*([.][0-9]*)?")

    fun acceptsInput(text: String): Boolean =
        when {
            !inputPattern.matches(text) -> false
            text in setOf("", "-", ".", "-.") -> true
            else -> isWithinLimit(text)
        }

    fun parse(text: String): Float? = if (acceptsInput(text)) text.toFloatOrNull()?.takeIf { it.isFinite() } else null

    @Throws(IllegalArgumentException::class)
    fun validate(angles: Map<String, Float>) {
        require(angles.isNotEmpty()) { "At least one joint angle is required" }
        angles.forEach { (joint, degrees) -> validate(joint, degrees) }
    }

    @Throws(IllegalArgumentException::class)
    fun validate(
        jointId: String,
        degrees: Float,
    ) {
        validateJointId(jointId)
        require(degrees.isFinite() && degrees in -LIMIT.toFloat()..LIMIT.toFloat()) {
            "Joint angle must be from -$LIMIT to $LIMIT degrees"
        }
    }

    @Throws(IllegalArgumentException::class)
    fun validateJointId(jointId: String) {
        require(jointId in jointIds) { "Unknown joint: $jointId" }
    }

    private fun isWithinLimit(text: String): Boolean {
        // Compare decimal digits directly: converting to Float/Double can round
        // an out-of-range input such as 90.000000000000001 back to 90.
        val parts = text.removePrefix("-").split('.', limit = 2)
        val whole = parts[0].trimStart('0').ifEmpty { "0" }
        val limit = LIMIT.toString()
        return when {
            whole.length != limit.length -> whole.length < limit.length
            whole != limit -> whole < limit
            else -> parts.getOrElse(1) { "" }.all { it == '0' }
        }
    }
}
