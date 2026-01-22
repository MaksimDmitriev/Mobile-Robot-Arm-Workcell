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
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.OperationMode
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel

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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OperationMode.entries.forEach { mode ->
            ModeButton(
                mode = mode,
                isSelected = selectedMode == mode,
                onClick = { onModeChange(mode) },
                modifier = Modifier.weight(1f),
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
            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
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
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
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
                color = contentColor.copy(alpha = 0.7f),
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
