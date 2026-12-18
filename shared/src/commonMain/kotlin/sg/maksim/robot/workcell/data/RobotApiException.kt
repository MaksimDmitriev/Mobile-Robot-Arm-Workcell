package sg.maksim.robot.workcell.data

import kotlinx.io.IOException

/** The robot answered, but rejected the request or returned invalid data. */
open class RobotApiException(message: String, cause: Throwable? = null) : IOException(message, cause)

/** The command was rejected before movement; the last successful readings remain valid as a snapshot. */
class RobotCommandRejectedException(message: String) : RobotApiException(message)

class RobotControlLostException(message: String = "Another phone has control. Tap Connect to take control.") :
    RobotApiException(message)
