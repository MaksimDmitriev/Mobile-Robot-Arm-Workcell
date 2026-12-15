package sg.maksim.robot.workcell.domain.model

/** Where the web dashboard's API listens for crash reports and mobile events. */
data class DashboardSettings(
    val ipAddress: String,
    val port: Int,
) {
    /** The dashboard API address, without a trailing slash. */
    val baseUrl: String get() = "https://$ipAddress:$port"

    companion object {
        const val DEFAULT_IP_ADDRESS = "192.168.1.100"
        const val DEFAULT_PORT = 8443

        val DEFAULT = DashboardSettings(ipAddress = DEFAULT_IP_ADDRESS, port = DEFAULT_PORT)
    }
}
