package sg.maksim.robot.workcell.domain.validation

/**
 * Default implementation for validating robot connection settings.
 */
class DefaultConnectionSettingsValidator : ConnectionSettingsValidator {
    companion object {
        const val IPV4_OCTET_COUNT = 4
        const val IPV4_MIN_OCTET = 0
        const val IPV4_MAX_OCTET = 255

        const val PORT_MIN = 1
        const val PORT_MAX = 65_535
    }

    override fun isValidIpv4(ip: String): Boolean {
        val parts = ip.split('.')
        if (parts.size != IPV4_OCTET_COUNT) return false
        return parts.all { part ->
            if (part.isEmpty()) return@all false
            // Allow "0" but avoid confusing octal-ish forms like "01"
            if (part.length > 1 && part.startsWith('0')) return@all false
            val n = part.toIntOrNull() ?: return@all false
            n in IPV4_MIN_OCTET..IPV4_MAX_OCTET
        }
    }

    override fun parsePort(portText: String): Int? {
        val port = portText.toIntOrNull() ?: return null
        return port.takeIf { it in PORT_MIN..PORT_MAX }
    }
}
