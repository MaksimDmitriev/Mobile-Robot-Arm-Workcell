package sg.maksim.robot.workcell.util

import sg.maksim.robot.workcell.data.RobotHttpEventListener

internal class RobotHttpInstrumentation(private val recorder: MobileEventRecorder) : RobotHttpEventListener {
    override fun onRequest(
        requestId: String?,
        endpoint: String,
        body: String?,
    ) {
        recorder.record(
            EventContract.EVENT_REQUEST,
            mapOf(
                EventContract.PARAM_REQUEST_ID to requestId,
                EventContract.PARAM_ENDPOINT to endpoint,
                EventContract.PARAM_BODY to body,
            ),
        )
    }

    override fun onResponse(
        requestId: String?,
        status: Int,
        body: String?,
    ) {
        recorder.record(
            EventContract.EVENT_RESPONSE,
            mapOf(
                EventContract.PARAM_REQUEST_ID to requestId,
                EventContract.PARAM_STATUS to status.toString(),
                EventContract.PARAM_BODY to body,
            ),
        )
    }
}
