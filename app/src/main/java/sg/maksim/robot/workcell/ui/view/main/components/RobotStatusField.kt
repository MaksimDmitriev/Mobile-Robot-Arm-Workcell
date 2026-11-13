package sg.maksim.robot.workcell.ui.view.main.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.view.RobotUiState

const val ROBOT_STATUS_FIELD_TAG = "robot_status_field"

@Composable
internal fun RobotStatusField(
    robotUiState: RobotUiState,
    modifier: Modifier = Modifier,
) {
    val text =
        when (robotUiState) {
            RobotUiState.Connecting -> stringResource(R.string.robot_status_connecting)
            RobotUiState.ExecutingManualCommand -> stringResource(R.string.robot_status_in_progress)
            RobotUiState.ExecutingAutoCommand -> stringResource(R.string.auto_status_running)
            RobotUiState.Connected -> stringResource(R.string.robot_status_connected)
            RobotUiState.Disconnected -> stringResource(R.string.robot_status_not_connected)
        }
    Text(
        text = text,
        modifier =
            modifier
                .fillMaxWidth()
                .testTag(ROBOT_STATUS_FIELD_TAG)
                .horizontalScroll(rememberScrollState())
                .semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.onSurface,
        minLines = 1,
        maxLines = 1,
        softWrap = false,
    )
}
