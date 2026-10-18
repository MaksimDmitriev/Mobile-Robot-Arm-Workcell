package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel
import sg.maksim.robot.workcell.util.AppLog

private const val TAG = "ControlScreen"

private const val JOINT_ID_J1_GRIPPER = "J1"
private const val JOINT_ID_J3_WRIST = "J3"
private const val JOINT_ID_J4_ELBOW = "J4"
private const val JOINT_ID_J5_SHOULDER = "J5"
private const val JOINT_ID_J6_BASE = "J6"

private val JOINT_BUTTON_SIZE = 72.dp
const val MANUAL_CONTROL_SCREEN_TAG = "manual_control_screen"
const val AUTO_CONTROL_SCREEN_TAG = "auto_control_screen"

@Composable
fun ControlScreen(
    desiredMode: OperationMode,
    viewModel: RoboPilotViewModel = daggerViewModel(),
) {
    val uiState by viewModel.ui.collectAsStateWithLifecycle()
    ControlContent(
        desiredMode = desiredMode,
        selectedMode = uiState.selectedMode,
        onSetMode = viewModel::setMode,
    )
}

@Composable
internal fun ControlContent(
    desiredMode: OperationMode,
    selectedMode: OperationMode,
    onSetMode: (OperationMode) -> Unit,
) {
    // Keep the repository / VM mode aligned with the selected destination.
    LaunchedEffect(desiredMode, selectedMode) {
        if (selectedMode != desiredMode) {
            onSetMode(desiredMode)
        }
    }

    when (desiredMode) {
        OperationMode.MANUAL -> ManualControlScreen()
        OperationMode.AUTO -> AutoControlScreen()
    }
}

@Composable
private fun AutoControlScreen() {
    Text(
        text = "auto",
        modifier = Modifier.testTag(AUTO_CONTROL_SCREEN_TAG),
    )
}

@Composable
private fun ManualControlScreen() {
    val scrollState = rememberScrollState()
    Column(
        modifier =
            Modifier
                .testTag(MANUAL_CONTROL_SCREEN_TAG)
                .fillMaxSize()
                .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        JointControlsSection {
            JointControlRow(
                jointId = JOINT_ID_J6_BASE,
                jointNameRes = R.string.joint_base,
                onDecrease = { AppLog.d(TAG, "Robot control: Base ($JOINT_ID_J6_BASE) decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: Base ($JOINT_ID_J6_BASE) increase") },
            )
            JointControlRow(
                jointId = JOINT_ID_J5_SHOULDER,
                jointNameRes = R.string.joint_shoulder,
                onDecrease = { AppLog.d(TAG, "Robot control: Shoulder ($JOINT_ID_J5_SHOULDER) decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: Shoulder ($JOINT_ID_J5_SHOULDER) increase") },
            )
            JointControlRow(
                jointId = JOINT_ID_J4_ELBOW,
                jointNameRes = R.string.joint_elbow,
                onDecrease = { AppLog.d(TAG, "Robot control: Elbow ($JOINT_ID_J4_ELBOW) decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: Elbow ($JOINT_ID_J4_ELBOW) increase") },
            )
            JointControlRow(
                jointId = JOINT_ID_J3_WRIST,
                jointNameRes = R.string.joint_wrist,
                onDecrease = { AppLog.d(TAG, "Robot control: Wrist ($JOINT_ID_J3_WRIST) decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: Wrist ($JOINT_ID_J3_WRIST) increase") },
            )
            JointControlRow(
                jointId = JOINT_ID_J1_GRIPPER,
                jointNameRes = R.string.joint_gripper,
                onDecrease = { AppLog.d(TAG, "Robot control: Gripper ($JOINT_ID_J1_GRIPPER) decrease") },
                onIncrease = { AppLog.d(TAG, "Robot control: Gripper ($JOINT_ID_J1_GRIPPER) increase") },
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
