package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.StringRes
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.AutoTone
import sg.maksim.robot.workcell.ui.view.LinkStatus
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.linkStatus

internal enum class AutoControlPhase(
    @param:StringRes val title: Int,
    @param:StringRes val detail: Int? = null,
    val firstTransfer: TransferStatus = TransferStatus.Pending,
    val secondTransfer: TransferStatus = TransferStatus.Pending,
    val isActive: Boolean = false,
) {
    NotReady(R.string.auto_not_ready),
    Ready(R.string.auto_ready, R.string.auto_ready_detail),
    Running(
        R.string.robot_status_in_progress,
        firstTransfer = TransferStatus.Placed,
        secondTransfer = TransferStatus.Picking,
        isActive = true,
    ),
    ReturningHome(
        R.string.auto_returning_home,
        firstTransfer = TransferStatus.Placed,
        secondTransfer = TransferStatus.Placed,
        isActive = true,
    ),
    JobComplete(
        R.string.auto_job_complete,
        R.string.auto_job_complete_detail,
        TransferStatus.Placed,
        TransferStatus.Placed,
    ),
    StopRequested(
        R.string.auto_stop_requested,
        R.string.auto_stop_requested_detail,
        TransferStatus.Placed,
        TransferStatus.Stopping,
        isActive = true,
    ),
    Stopped(R.string.auto_stopped, R.string.auto_stopped_detail, TransferStatus.Placed, TransferStatus.Interrupted),
    ;

    val showsLastConfirmedLayout: Boolean
        get() = this == StopRequested || this == Stopped

    companion object {
        fun forRobotState(state: RobotUiState) =
            when {
                state == RobotUiState.ExecutingAutoCommand -> Running
                state.linkStatus == LinkStatus.Connected -> Ready
                else -> NotReady
            }
    }
}

internal enum class TransferStatus(
    val artwork: AutoArtwork,
    val tone: AutoTone? = null,
    @param:StringRes val label: Int? = null,
) {
    Pending(AutoArtwork.Transfer),
    Picking(AutoArtwork.PickingTransfer, AutoTone.Picking),
    Placed(AutoArtwork.PlacedTransfer, AutoTone.Success, R.string.auto_placed),
    Stopping(AutoArtwork.StoppingTransfer, AutoTone.Warning, R.string.auto_stopping),
    Interrupted(AutoArtwork.InterruptedTransfer, AutoTone.Error, R.string.auto_interrupted),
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

internal enum class AutoTransfer(val source: Int, val destination: Int) {
    First(FIRST_SOURCE_STATION, FIRST_DESTINATION_STATION),
    Second(SECOND_SOURCE_STATION, SECOND_DESTINATION_STATION),
}
