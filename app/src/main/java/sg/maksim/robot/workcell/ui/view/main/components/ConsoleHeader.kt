package sg.maksim.robot.workcell.ui.view.main.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RobotUiState

private val MIN_TITLE_WIDTH = 128.dp
private val STATUS_LABEL_STATES =
    listOf(
        RobotUiState.Disconnected,
        RobotUiState.Connecting,
        RobotUiState.Connected,
        RobotUiState.ExecutingManualCommand,
    )

@Composable
internal fun ConsoleHeader(
    robotUiState: RobotUiState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labels = STATUS_LABEL_STATES.map { robotStatusLabel(it) }
    // Reserve the widest localized label so changing state never shifts the controls below.
    val labelWidth = labels.maxOf { measurer.measure(it, LinkStatusTextStyle, softWrap = false).size.width }
    val pillWidth = with(density) { labelWidth.toDp() } + LinkStatusLabelInsets
    BoxWithConstraints(modifier.fillMaxWidth().padding(Dimens.paddingMedium)) {
        if (maxWidth - pillWidth - Dimens.paddingSmall < MIN_TITLE_WIDTH * density.fontScale) {
            // Accessibility text can outgrow a narrow row. Keep both labels complete in the header.
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall)) {
                ConsoleTitle()
                LinkStatusPill(robotUiState, Modifier.align(Alignment.End))
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                ConsoleTitle(Modifier.weight(1f))
                Box(Modifier.width(pillWidth), contentAlignment = Alignment.CenterEnd) {
                    LinkStatusPill(robotUiState)
                }
            }
        }
    }
}

@Composable
private fun ConsoleTitle(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.workcell_top_bar_title),
        modifier = modifier,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
}
