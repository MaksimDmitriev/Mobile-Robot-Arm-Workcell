package sg.maksim.robot.workcell.data

interface RobotCommandDataSource {
    suspend fun sendRobotCommand(
        host: String,
        port: Int,
        command: String,
    ): String
}
