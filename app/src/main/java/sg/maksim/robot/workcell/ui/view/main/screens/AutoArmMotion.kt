@file:Suppress("MagicNumber") // Joint angles and timings for the illustrated arm.

package sg.maksim.robot.workcell.ui.view.main.screens

import sg.maksim.robot.workcell.domain.model.AutoMilestone

internal data class AutoArmPose(val shoulder: Float, val elbow: Float)

internal enum class AutoArmDirection(val pose: AutoArmPose) {
    Home(AutoArmPose(-117.82f, 72.82f)),
    UpperLeft(AutoArmPose(-178.01f, 90.35f)),
    LowerLeft(AutoArmPose(-275.58f, 121.23f)),
    UpperRight(AutoArmPose(-101.05f, 90.35f)),
    LowerRight(AutoArmPose(-40.98f, 121.23f)),
    ;

    val mirrored: AutoArmDirection
        get() =
            when (this) {
                Home -> Home
                UpperLeft -> UpperRight
                LowerLeft -> LowerRight
                UpperRight -> UpperLeft
                LowerRight -> LowerLeft
            }
}

internal data class AutoArmMove(val direction: AutoArmDirection, val durationMillis: Int)

// Matches MOVE_DURATION_SECONDS for each turn in the MasterPi command server.
private const val CONTROLLER_MOVE_MILLIS = 3_000
private const val VIA_HOME_MILLIS = CONTROLLER_MOVE_MILLIS / 2

internal enum class AutoArmMotion(
    val confirmedDirection: AutoArmDirection,
    vararg val moves: AutoArmMove,
) {
    Home(AutoArmDirection.Home),
    ApproachFirst(AutoArmDirection.Home, AutoArmMove(AutoArmDirection.UpperLeft, CONTROLLER_MOVE_MILLIS)),
    CarryFirst(AutoArmDirection.UpperLeft, AutoArmMove(AutoArmDirection.UpperRight, CONTROLLER_MOVE_MILLIS)),
    ApproachSecond(
        AutoArmDirection.UpperRight,
        AutoArmMove(AutoArmDirection.Home, VIA_HOME_MILLIS),
        AutoArmMove(AutoArmDirection.LowerLeft, VIA_HOME_MILLIS),
    ),
    CarrySecond(
        AutoArmDirection.LowerLeft,
        AutoArmMove(AutoArmDirection.Home, VIA_HOME_MILLIS),
        AutoArmMove(AutoArmDirection.LowerRight, VIA_HOME_MILLIS),
    ),
    ReturnHome(AutoArmDirection.LowerRight, AutoArmMove(AutoArmDirection.Home, CONTROLLER_MOVE_MILLIS)),
    ;

    companion object {
        fun forPhase(
            phase: AutoControlPhase,
            milestone: AutoMilestone?,
        ): AutoArmMotion =
            if (phase.isActive || phase.showsLastConfirmedLayout) {
                when (milestone) {
                    null -> ApproachFirst
                    AutoMilestone.PickedFrom1 -> CarryFirst
                    AutoMilestone.PlacedAt3 -> ApproachSecond
                    AutoMilestone.PickedFrom2 -> CarrySecond
                    AutoMilestone.PlacedAt4 -> ReturnHome
                }
            } else {
                Home
            }
    }
}
