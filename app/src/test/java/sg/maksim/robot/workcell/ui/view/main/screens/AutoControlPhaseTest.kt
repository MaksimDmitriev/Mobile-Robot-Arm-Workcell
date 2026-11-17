package sg.maksim.robot.workcell.ui.view.main.screens

import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.ui.view.RobotUiState

class AutoControlPhaseTest {
    @Test
    fun idleAutoReadinessFollowsTheLink() {
        val expected =
            mapOf(
                RobotUiState.Disconnected to AutoControlPhase.NotReady,
                RobotUiState.Connecting to AutoControlPhase.NotReady,
                RobotUiState.Connected to AutoControlPhase.Ready,
                RobotUiState.ExecutingManualCommand to AutoControlPhase.Ready,
            )
        assertEquals(expected, expected.keys.associateWith { AutoControlPhase.forRobotState(it) })
    }

    @Test
    fun executingAutoCommandIsInProgress() {
        assertEquals(AutoControlPhase.Running, AutoControlPhase.forRobotState(RobotUiState.ExecutingAutoCommand))
    }
}
