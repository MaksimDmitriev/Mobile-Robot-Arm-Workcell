package sg.maksim.robot.workcell.ui.view.main.screens

import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.AutoMilestone

private const val EXPECTED_CONTROLLER_MOVE_MILLIS = 3_000

class AutoArmMotionTest {
    @Test
    fun activeRunPointsTowardTheNextStation() {
        val routes =
            listOf(
                Triple(null, AutoArmDirection.Home, AutoArmDirection.UpperLeft),
                Triple(AutoMilestone.PickedFrom1, AutoArmDirection.UpperLeft, AutoArmDirection.UpperRight),
                Triple(AutoMilestone.PlacedAt3, AutoArmDirection.UpperRight, AutoArmDirection.LowerLeft),
                Triple(AutoMilestone.PickedFrom2, AutoArmDirection.LowerLeft, AutoArmDirection.LowerRight),
            )

        for ((milestone, confirmed, next) in routes) {
            val motion = AutoArmMotion.forPhase(AutoControlPhase.Running, milestone)
            assertEquals(confirmed, motion.confirmedDirection)
            assertEquals(next, motion.moves.last().direction)
            assertEquals(EXPECTED_CONTROLLER_MOVE_MILLIS, motion.moves.sumOf { it.durationMillis })
        }
    }

    @Test
    fun interruptedRunPointsTowardTheLastConfirmedStation() {
        for (phase in listOf(AutoControlPhase.StopRequested, AutoControlPhase.Stopped, AutoControlPhase.Failed)) {
            val stopped = AutoArmMotion.forPhase(phase, AutoMilestone.PickedFrom2)
            assertEquals(AutoArmDirection.LowerLeft, stopped.confirmedDirection)
        }
    }

    @Test
    fun secondPlacementStartsReturnHomeAndCompletionShowsHome() {
        val milestone = AutoMilestone.PlacedAt4
        val returning = AutoArmMotion.forPhase(AutoControlPhase.ReturningHome, milestone)
        assertEquals(AutoArmDirection.LowerRight, returning.confirmedDirection)
        assertEquals(AutoArmDirection.Home, returning.moves.last().direction)
        assertEquals(EXPECTED_CONTROLLER_MOVE_MILLIS, returning.moves.sumOf { it.durationMillis })

        for (phase in listOf(AutoControlPhase.JobComplete, AutoControlPhase.Ready, AutoControlPhase.NotReady)) {
            assertEquals(AutoArmMotion.Home, AutoArmMotion.forPhase(phase, milestone))
        }
    }
}
