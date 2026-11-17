package sg.maksim.robot.workcell.ui.view.main.screens

import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.AutoMilestone
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.AutoRunStatus
import sg.maksim.robot.workcell.ui.view.RobotUiState

class AutoControlPhaseTest {
    @Test
    fun idleAutoReadinessFollowsTheLink() {
        val expected =
            mapOf(
                RobotUiState.Disconnected to AutoControlPhase.NotReady,
                RobotUiState.Connecting to AutoControlPhase.NotReady,
                RobotUiState.Connected to AutoControlPhase.Ready,
                RobotUiState.ExecutingManualCommand to AutoControlPhase.NotReady,
            )
        assertEquals(expected, expected.keys.associateWith { AutoControlPhase.forRobotState(it) })
    }

    @Test
    fun executingAutoCommandIsInProgress() {
        assertEquals(AutoControlPhase.Running, AutoControlPhase.forRobotState(RobotUiState.ExecutingAutoCommand))
    }

    @Test
    fun secondPlacementShowsReturningHomeUntilTheRunCompletes() {
        val run = AutoRun("run", AutoRunStatus.Running, AutoMilestone.PlacedAt4)
        assertEquals(AutoControlPhase.ReturningHome, AutoControlPhase.forRun(RobotUiState.ExecutingAutoCommand, run))
        assertEquals(
            AutoControlPhase.JobComplete,
            AutoControlPhase.forRun(RobotUiState.Connected, run.copy(status = AutoRunStatus.Completed)),
        )
    }
}
