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
import sg.maksim.robot.workcell.domain.model.RobotJoint
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel

private val JOINT_BUTTON_SIZE = 72.dp
private const val JOINT_STEP_DEGREES = 10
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
        onStepJoint = viewModel::stepJoint,
    )
}

@Composable
internal fun ControlContent(
    desiredMode: OperationMode,
    selectedMode: OperationMode,
    onSetMode: (OperationMode) -> Unit,
    onStepJoint: (RobotJoint, Int) -> Unit,
) {
    // Keep the repository / VM mode aligned with the selected destination.
    LaunchedEffect(desiredMode, selectedMode) {
        if (selectedMode != desiredMode) {
            onSetMode(desiredMode)
        }
    }

    when (desiredMode) {
        OperationMode.MANUAL -> ManualControlScreen(onStepJoint = onStepJoint)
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
private fun ManualControlScreen(onStepJoint: (RobotJoint, Int) -> Unit) {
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
                jointNameRes = R.string.joint_base,
                onDecrease = { onStepJoint(RobotJoint.BASE, -JOINT_STEP_DEGREES) },
                onIncrease = { onStepJoint(RobotJoint.BASE, JOINT_STEP_DEGREES) },
            )
            JointControlRow(
                jointNameRes = R.string.joint_shoulder,
                onDecrease = { onStepJoint(RobotJoint.SHOULDER, -JOINT_STEP_DEGREES) },
                onIncrease = { onStepJoint(RobotJoint.SHOULDER, JOINT_STEP_DEGREES) },
            )
            JointControlRow(
                jointNameRes = R.string.joint_elbow,
                onDecrease = { onStepJoint(RobotJoint.ELBOW, -JOINT_STEP_DEGREES) },
                onIncrease = { onStepJoint(RobotJoint.ELBOW, JOINT_STEP_DEGREES) },
            )
            JointControlRow(
                jointNameRes = R.string.joint_wrist,
                onDecrease = { onStepJoint(RobotJoint.WRIST, -JOINT_STEP_DEGREES) },
                onIncrease = { onStepJoint(RobotJoint.WRIST, JOINT_STEP_DEGREES) },
            )
            JointControlRow(
                jointNameRes = R.string.joint_gripper,
                onDecrease = { onStepJoint(RobotJoint.GRIPPER, -JOINT_STEP_DEGREES) },
                onIncrease = { onStepJoint(RobotJoint.GRIPPER, JOINT_STEP_DEGREES) },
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
                    text = stringResource(jointNameRes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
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
