package sg.maksim.robot.workcell.domain.model

data class RobotConnectionSettings(
    val ipAddress: String,
    val port: Int,
) {
    companion object {
        const val DEFAULT_IP_ADDRESS = "192.168.149.1"
        const val DEFAULT_PORT = 8000

        val DEFAULT = RobotConnectionSettings(ipAddress = DEFAULT_IP_ADDRESS, port = DEFAULT_PORT)
    }
}
