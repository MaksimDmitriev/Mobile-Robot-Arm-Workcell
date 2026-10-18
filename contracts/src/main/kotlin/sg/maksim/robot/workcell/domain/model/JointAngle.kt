package sg.maksim.robot.workcell.domain.model

object JointAngle {
    const val LIMIT = 90
    val jointIds = setOf("J1", "J3", "J4", "J5", "J6")
    private val inputPattern = Regex("-?[0-9]*([.][0-9]*)?")
    private val limit = LIMIT.toBigDecimal()

    fun acceptsInput(text: String): Boolean =
        when {
            !inputPattern.matches(text) -> false
            text in setOf("", "-", ".", "-.") -> true
            else -> text.toBigDecimalOrNull()?.let { it in -limit..limit } ?: false
        }

    fun parse(text: String): Float? = if (acceptsInput(text)) text.toFloatOrNull()?.takeIf { it.isFinite() } else null

    fun validate(
        jointId: String,
        degrees: Float,
    ) {
        require(jointId in jointIds) { "Unknown joint: $jointId" }
        require(degrees.isFinite() && degrees in -LIMIT.toFloat()..LIMIT.toFloat()) {
            "Joint angle must be from -$LIMIT to $LIMIT degrees"
        }
    }
}
