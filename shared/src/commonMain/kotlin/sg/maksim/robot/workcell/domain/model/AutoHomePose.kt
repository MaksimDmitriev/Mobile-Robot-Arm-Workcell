package sg.maksim.robot.workcell.domain.model

/** The joint targets used at the start and end of the MasterPi controller's Auto cycle. */
object AutoHomePose {
    @Suppress("MagicNumber")
    val jointAnglesDegrees: Map<String, Float> =
        mapOf(
            JointAngle.GRIPPER_ID to 32f,
            JointAngle.WRIST_ID to -14.76f,
            JointAngle.ELBOW_ID to 86.4f,
            JointAngle.SHOULDER_ID to 2.61f,
            JointAngle.BASE_ID to -1.8f,
        )
}
