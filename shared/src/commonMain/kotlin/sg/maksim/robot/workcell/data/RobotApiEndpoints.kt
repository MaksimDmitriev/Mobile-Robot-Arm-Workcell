package sg.maksim.robot.workcell.data

internal object RobotApiEndpoints {
    const val STATE = "/state"
    const val AUTO = "/auto"
    const val AUTO_STOP = "/auto/stop"
    const val JOINT_ANGLES = "/joints/angles"
    const val JOINT_STEP = "/joints/{jointId}/step"
    const val END_EFFECTOR_POSITION = "/end-effector/position"

    fun jointStep(jointId: String): String = JOINT_STEP.replace("{jointId}", jointId)
}
