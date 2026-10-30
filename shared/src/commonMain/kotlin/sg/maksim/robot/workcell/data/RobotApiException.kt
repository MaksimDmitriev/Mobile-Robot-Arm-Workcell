package sg.maksim.robot.workcell.data

import kotlinx.io.IOException

/** The robot answered, but rejected the request or returned invalid data. */
open class RobotApiException(message: String, cause: Throwable? = null) : IOException(message, cause)

/** The command was rejected before movement; the last successful readings remain valid as a snapshot. */
class RobotCommandRejectedException(message: String) : RobotApiException(message)

/** A command was sent, but its resulting state could not be read. */
interface RobotReadbackFailure

internal class RobotReadbackApiException(cause: RobotApiException) :
    RobotApiException("Command readback failed", cause), RobotReadbackFailure

internal class RobotReadbackTransportException(cause: IOException) :
    IOException("Command readback failed", cause), RobotReadbackFailure
