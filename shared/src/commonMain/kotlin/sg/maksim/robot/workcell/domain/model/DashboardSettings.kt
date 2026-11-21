package sg.maksim.robot.workcell.domain.model

/** Where the web dashboard's API listens for crash reports and mobile events. */
data class DashboardSettings(
    val ipAddress: String,
    val port: Int,
) {
    /** The dashboard API address, without a trailing slash. */
    val baseUrl: String get() = "http://$ipAddress:$port"

    companion object {
        // 10.0.2.2 is the computer running the Android emulator; the dashboard API listens on port 3001.
        const val DEFAULT_IP_ADDRESS = "10.0.2.2"
        const val DEFAULT_PORT = 3001

        val DEFAULT = DashboardSettings(ipAddress = DEFAULT_IP_ADDRESS, port = DEFAULT_PORT)
    }
}
