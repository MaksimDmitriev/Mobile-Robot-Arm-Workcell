package sg.maksim.robot.workcell.data

internal object RobotApiEndpoints {
    const val CONTROL = "/control"
    const val CLAIM_CONTROL = "/control/claim"
    const val STATE = "/state"
    const val AUTO = "/auto"
    const val AUTO_STOP = "/auto/stop"
    const val JOINT_ANGLES = "/joints/angles"
    private const val JOINT_STEP = "/joints/{jointId}/step"
    const val END_EFFECTOR_POSITION = "/end-effector/position"

    private const val JOINT_JOG = "/joints/{jointId}/jog"

    fun jointJog(jointId: String): String = JOINT_JOG.replace("{jointId}", jointId)

    fun jointStep(jointId: String): String = JOINT_STEP.replace("{jointId}", jointId)
}
