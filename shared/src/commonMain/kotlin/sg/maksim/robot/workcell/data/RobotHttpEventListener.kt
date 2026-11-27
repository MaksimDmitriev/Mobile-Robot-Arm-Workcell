package sg.maksim.robot.workcell.data

interface RobotHttpEventListener {
    fun onRequest(
        requestId: String?,
        endpoint: String,
        body: String?,
    )

    fun onResponse(
        requestId: String?,
        status: Int,
        body: String?,
    )
}
