package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.OperationMode
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel

private const val MODE_BUTTON_WEIGHT = 1f
private const val SELECTED_BACKGROUND_ALPHA = 0.2f
private const val SUPPORTING_TEXT_ALPHA = 0.7f

@Composable
fun StatusScreen() {
    val viewModel: RoboPilotViewModel = daggerViewModel()
    val uiState by viewModel.ui.collectAsState()
    val selectedMode = uiState.selectedMode

    Column {
        OperationModeSelector(
            selectedMode = selectedMode,
            onModeChange = { mode -> viewModel.setMode(mode) },
        )

        Text(text = stringResource(R.string.status_other_content))
    }
}

@Composable
fun OperationModeSelector(
    modifier: Modifier = Modifier,
    selectedMode: OperationMode,
    onModeChange: (OperationMode) -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
    ) {
        OperationMode.entries.forEach { mode ->
            ModeButton(
                mode = mode,
                isSelected = selectedMode == mode,
                onClick = { onModeChange(mode) },
                modifier = Modifier.weight(MODE_BUTTON_WEIGHT),
            )
        }
    }
}

@Composable
private fun ModeButton(
    mode: OperationMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = SELECTED_BACKGROUND_ALPHA)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }

    val borderColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline
        }

    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = backgroundColor,
        border = BorderStroke(Dimens.borderThin, borderColor),
    ) {
        Column(
            // Keep touch targets comfortable while staying on the 8dp grid.
            modifier = Modifier.padding(vertical = Dimens.paddingSmall, horizontal = Dimens.paddingMedium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(mode.label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
            Text(
                text = stringResource(mode.description),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = SUPPORTING_TEXT_ALPHA),
            )
        }
    }
}

@Composable
@Preview
fun StatusScreenPreview() {
    OperationModeSelector(
        selectedMode = OperationMode.MANUAL,
        onModeChange = {},
    )
}
