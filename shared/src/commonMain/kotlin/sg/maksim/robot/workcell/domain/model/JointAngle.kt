package sg.maksim.robot.workcell.domain.model

object JointAngle {
    const val LIMIT = 90
    val jointIds = setOf("J1", "J3", "J4", "J5", "J6")
    private val inputPattern = Regex("-?[0-9]*([.][0-9]*)?")

    fun acceptsInput(text: String): Boolean =
        when {
            !inputPattern.matches(text) -> false
            text in setOf("", "-", ".", "-.") -> true
            else -> isWithinLimit(text)
        }

    fun parse(text: String): Float? = if (acceptsInput(text)) text.toFloatOrNull()?.takeIf { it.isFinite() } else null

    @Throws(IllegalArgumentException::class)
    fun validate(
        jointId: String,
        degrees: Float,
    ) {
        require(jointId in jointIds) { "Unknown joint: $jointId" }
        require(degrees.isFinite() && degrees in -LIMIT.toFloat()..LIMIT.toFloat()) {
            "Joint angle must be from -$LIMIT to $LIMIT degrees"
        }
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
