package sg.maksim.robot.workcell.domain.validation

/**
 * Validates connection inputs entered by the user (pure and shared across platforms).
 */
interface ConnectionSettingsValidator {
    fun isValidIpv4(ip: String): Boolean

    /**
     * @return parsed port if valid; otherwise null.
     */
    fun parsePort(portText: String): Int?
}
