package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.AppLog
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.OperationMode
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel

private const val TAG = "ControlScreen"
private const val MODE_BUTTON_WEIGHT = 1f

// Lower alpha reads more "tool-like" and keeps cyan reserved for truly active states.
private const val SELECTED_BACKGROUND_ALPHA = 0.12f
private const val SUPPORTING_TEXT_ALPHA = 0.7f

private const val JOINT_ID_J1 = "J1"
private const val JOINT_ID_J2 = "J2"
private const val JOINT_ID_J3 = "J3"
private const val JOINT_ID_J4 = "J4"

private val JOINT_BUTTON_SIZE = 72.dp

@Composable
fun ControlScreen() {
    val viewModel: RoboPilotViewModel = daggerViewModel()
    val uiState by viewModel.ui.collectAsState()
    val selectedMode = uiState.selectedMode

    Column(verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
        OperationModeSelector(
            selectedMode = selectedMode,
            onModeChange = { mode -> viewModel.setMode(mode) },
        )

        JointControlsSection {
            JointControlRow(
                jointId = JOINT_ID_J1,
                jointNameRes = R.string.joint_base,
                onDecrease = { AppLog.d(TAG, "Robot control: $JOINT_ID_J1 decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: $JOINT_ID_J1 increase") },
            )
            JointControlRow(
                jointId = JOINT_ID_J2,
                jointNameRes = R.string.joint_shoulder,
                onDecrease = { AppLog.d(TAG, "Robot control: $JOINT_ID_J2 decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: $JOINT_ID_J2 increase") },
            )
            JointControlRow(
                jointId = JOINT_ID_J3,
                jointNameRes = R.string.joint_elbow,
                onDecrease = { AppLog.d(TAG, "Robot control: $JOINT_ID_J3 decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: $JOINT_ID_J3 increase") },
            )
            JointControlRow(
                jointId = JOINT_ID_J4,
                jointNameRes = R.string.joint_wrist_1,
                onDecrease = { AppLog.d(TAG, "Robot control: $JOINT_ID_J4 decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: $JOINT_ID_J4 increase") },
            )
        }
    }
}

@Composable
private fun JointControlsSection(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        content()
    }
}

@Composable
private fun JointControlRow(
    jointId: String,
    @StringRes jointNameRes: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = MaterialTheme.colorScheme.surface,
        border =
            BorderStroke(
                Dimens.borderThin,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = CARD_BORDER_ALPHA),
            ),
    ) {
        Row(
            modifier = Modifier.padding(Dimens.paddingMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = jointId,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(jointNameRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                JointStepButton(
                    symbol = "−",
                    onClick = onDecrease,
                )
                JointStepButton(
                    symbol = "+",
                    onClick = onIncrease,
                )
            }
        }
    }
}

@Composable
private fun JointStepButton(
    symbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(JOINT_BUTTON_SIZE),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border =
            BorderStroke(
                width = Dimens.borderThin,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = CARD_BORDER_ALPHA),
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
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
            MaterialTheme.colorScheme.outlineVariant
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
            modifier =
                Modifier.padding(
                    vertical = Dimens.paddingSmall,
                    horizontal = Dimens.paddingMedium,
                ),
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
