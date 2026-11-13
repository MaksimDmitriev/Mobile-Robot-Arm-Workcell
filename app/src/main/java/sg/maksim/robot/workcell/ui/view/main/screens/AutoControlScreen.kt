package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RobotUiState

@Composable
internal fun AutoControlContent(robotUiState: RobotUiState) {
    val isExecutingAuto = robotUiState == RobotUiState.ExecutingAutoCommand
    Column(
        modifier = Modifier.testTag(AUTO_CONTROL_SCREEN_TAG),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text(
            stringResource(
                if (isExecutingAuto) R.string.auto_status_running else R.string.auto_status_idle,
            ),
        )
        if (!isExecutingAuto) Text(stringResource(R.string.auto_unavailable))
        // Enable only once real start/stop commands and execution feedback are available.
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.auto_start))
        }
    }
}
