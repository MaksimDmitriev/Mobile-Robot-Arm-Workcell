package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.StringRes
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.model.AutoMilestone
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.AutoRunStatus
import sg.maksim.robot.workcell.ui.theme.AutoTone
import sg.maksim.robot.workcell.ui.view.RobotUiState

internal enum class AutoControlPhase(
    @param:StringRes val title: Int,
    val isActive: Boolean = false,
) {
    NotReady(R.string.auto_not_ready),
    Ready(R.string.auto_ready),
    Running(R.string.robot_status_pick_and_place_in_progress, isActive = true),
    ReturningHome(R.string.auto_returning_home, isActive = true),
    JobComplete(R.string.auto_job_complete),
    StopRequested(R.string.auto_stop_requested, isActive = true),
    Stopped(R.string.auto_stopped),
    Failed(R.string.auto_failed),
    ;

    val showsLastConfirmedLayout: Boolean
        get() = this == StopRequested || this == Stopped || this == Failed

    val allowsStart: Boolean
        get() = this == Ready || this == JobComplete || this == Failed

    companion object {
        fun forRun(
            state: RobotUiState,
            run: AutoRun?,
        ): AutoControlPhase {
            if (state != RobotUiState.Connected && state != RobotUiState.ExecutingAutoCommand) {
                return forRobotState(state)
            }
            return when (run?.status) {
                AutoRunStatus.Stopping -> if (state == RobotUiState.ExecutingAutoCommand) StopRequested else Ready
                AutoRunStatus.Completed -> JobComplete
                AutoRunStatus.Stopped -> Stopped
                AutoRunStatus.Failed -> Failed
                AutoRunStatus.Running ->
                    if (state == RobotUiState.ExecutingAutoCommand && run.milestone == AutoMilestone.PlacedAt4) {
                        ReturningHome
                    } else {
                        forRobotState(state)
                    }
                else -> forRobotState(state)
            }
        }

        fun forRobotState(state: RobotUiState) =
            when (state) {
                RobotUiState.Disconnected, RobotUiState.Connecting, RobotUiState.ExecutingManualCommand -> NotReady
                RobotUiState.Connected -> Ready
                RobotUiState.ExecutingAutoCommand -> Running
            }
    }
}

internal enum class TransferStatus {
    Pending,
    Picking,
    Placed,
    ;

    val source: StationOccupancy
        get() =
            when (this) {
                Placed -> StationOccupancy.Empty
                Picking -> StationOccupancy.Picking
                else -> StationOccupancy.Occupied
            }

    val destination: StationOccupancy
        get() = if (this == Placed) StationOccupancy.Placed else StationOccupancy.Empty
}

internal enum class StationOccupancy(
    @param:StringRes val label: Int,
    val artwork: AutoArtwork,
    val tone: AutoTone? = null,
) {
    Occupied(R.string.auto_occupied, AutoArtwork.Cube),
    Empty(R.string.auto_empty, AutoArtwork.EmptyCube),
    Picking(R.string.auto_picking, AutoArtwork.PickingCube, AutoTone.Picking),
    Placed(R.string.auto_placed, AutoArtwork.PlacedCube, AutoTone.Success),
}

private const val FIRST_SOURCE_STATION = 1
private const val FIRST_DESTINATION_STATION = 3
private const val SECOND_SOURCE_STATION = 2
private const val SECOND_DESTINATION_STATION = 4

internal enum class AutoTransfer(
    val source: Int,
    val destination: Int,
) {
    First(FIRST_SOURCE_STATION, FIRST_DESTINATION_STATION),
    Second(SECOND_SOURCE_STATION, SECOND_DESTINATION_STATION),
    ;

    fun after(milestone: AutoMilestone?): TransferStatus =
        when (this) {
            First ->
                when (milestone) {
                    AutoMilestone.PickedFrom1 -> TransferStatus.Picking
                    AutoMilestone.PlacedAt3, AutoMilestone.PickedFrom2, AutoMilestone.PlacedAt4 -> TransferStatus.Placed
                    null -> TransferStatus.Pending
                }
            Second ->
                when (milestone) {
                    AutoMilestone.PickedFrom2 -> TransferStatus.Picking
                    AutoMilestone.PlacedAt4 -> TransferStatus.Placed
                    AutoMilestone.PickedFrom1, AutoMilestone.PlacedAt3, null -> TransferStatus.Pending
                }
        }
}
