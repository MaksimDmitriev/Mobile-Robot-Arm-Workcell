package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.AutoTone
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.theme.autoAccentColor
import sg.maksim.robot.workcell.ui.view.main.components.EMERGENCY_STOP_FAB_SIZE

private val NARROW_PANE = 290.dp
private val LARGE_MAP_PANE = 360.dp
private val SHORT_PANE_HEIGHT = 400.dp
private val COMPACT_ACTIVE_PANE_HEIGHT = 720.dp

@Composable
internal fun AutoControlContent(
    phase: AutoControlPhase,
    previewActions: Boolean = false,
) {
    BoxWithConstraints(Modifier.fillMaxSize().testTag(AUTO_CONTROL_SCREEN_TAG)) {
        val short = maxHeight < SHORT_PANE_HEIGHT
        val mapSize =
            when {
                short || maxWidth < NARROW_PANE -> AutoMapSize.Compact
                maxWidth < LARGE_MAP_PANE -> AutoMapSize.Medium
                else -> AutoMapSize.Regular
            }
        val compact = mapSize == AutoMapSize.Compact || (phase.isActive && maxHeight < COMPACT_ACTIVE_PANE_HEIGHT)
        val gap =
            when {
                short -> Dimens.paddingSmall
                compact -> Dimens.spacingSmall
                else -> Dimens.paddingMedium
            }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    // Keep the scroll viewport above the fixed STOP button.
                    .padding(bottom = if (phase.isActive) EMERGENCY_STOP_FAB_SIZE else 0.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Dimens.paddingSmall),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            // The shared header already shows In progress while Auto is running.
            if (phase != AutoControlPhase.Running) AutoPhaseStatus(phase)
            WorkcellMap(phase, mapSize)
            TransferProgress(phase, compact)
            val extraGap = if (mapSize == AutoMapSize.Regular) gap else 0.dp
            AutoActions(phase, previewActions, Modifier.padding(top = extraGap))
        }
    }
}

@Composable
private fun AutoPhaseStatus(phase: AutoControlPhase) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.paddingTiny)) {
        Text(
            text = stringResource(phase.title),
            style = MaterialTheme.typography.titleLarge,
            color = autoPhaseColor(phase),
        )
        val detail = phase.detail
        if (detail != null) {
            Text(
                stringResource(detail),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun autoPhaseColor(phase: AutoControlPhase) =
    when (phase) {
        AutoControlPhase.ReturningHome -> autoAccentColor()
        AutoControlPhase.JobComplete -> AutoTone.Success.contentColor()
        AutoControlPhase.StopRequested -> AutoTone.Warning.contentColor()
        AutoControlPhase.Stopped -> AutoTone.Error.contentColor()
        else -> MaterialTheme.colorScheme.onBackground
    }

@Composable
private fun AutoActions(
    phase: AutoControlPhase,
    previewActions: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall)) {
        // Preview actions show their designed state without starting a workcell operation.
        Button(
            onClick = {},
            enabled = previewActions && (phase == AutoControlPhase.Ready || phase == AutoControlPhase.JobComplete),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.auto_start))
        }
        if (phase == AutoControlPhase.Stopped) {
            OutlinedButton(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(Dimens.borderThin, autoAccentColor()),
            ) {
                Text(stringResource(R.string.auto_reset), color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}
