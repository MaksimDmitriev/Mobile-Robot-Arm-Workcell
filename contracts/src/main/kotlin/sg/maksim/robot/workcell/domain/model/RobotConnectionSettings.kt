package sg.maksim.robot.workcell.domain.model

data class RobotConnectionSettings(
    val ipAddress: String,
    val port: Int,
) {
    companion object {
        val DEFAULT = RobotConnectionSettings(ipAddress = "192.168.1.100", port = 30002)
    }
}
