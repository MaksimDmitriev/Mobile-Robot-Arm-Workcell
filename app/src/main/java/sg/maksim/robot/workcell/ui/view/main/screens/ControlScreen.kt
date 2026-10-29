package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RobotControlUiState
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import sg.maksim.robot.workcell.ui.view.main.components.RobotStatusField
import sg.maksim.robot.workcell.util.AppLog

private const val TAG = "ControlScreen"

private const val JOINT_ID_J1_GRIPPER = "J1"
private const val JOINT_ID_J3_WRIST = "J3"
private const val JOINT_ID_J4_ELBOW = "J4"
private const val JOINT_ID_J5_SHOULDER = "J5"
private const val JOINT_ID_J6_BASE = "J6"

private val JOINT_BUTTON_SIZE = 72.dp
private val COMPACT_JOINT_BUTTON_SIZE = 48.dp
private val JOINT_ROW_COMPACT_WIDTH = 400.dp
private val JOINT_DEGREES_FIELD_WIDTH = 88.dp
private val MANUAL_CONTROL_BOTTOM_PADDING = 120.dp
const val MANUAL_CONTROL_SCREEN_TAG = "manual_control_screen"
const val AUTO_CONTROL_SCREEN_TAG = "auto_control_screen"

@Composable
fun ControlScreen(
    desiredMode: OperationMode,
    viewModel: WorkcellViewModel = daggerViewModel(),
) {
    val controlState by viewModel.ui.collectAsStateWithLifecycle()
    LaunchedEffect(desiredMode, controlState.app.selectedMode) {
        if (controlState.app.selectedMode != desiredMode) viewModel.setMode(desiredMode)
    }
    ControlLayout(controlState.robot.robotUiState) {
        when (desiredMode) {
            OperationMode.MANUAL -> {
                val uiState by viewModel.ui.collectAsStateWithLifecycle()
                ManualControlContent(
                    robot = uiState.robot,
                    onSetJointAngle = viewModel::setJointAngle,
                    onSetEndEffectorPosition = viewModel::setEndEffectorPosition,
                )
            }
            OperationMode.AUTO -> AutoControlScreen()
        }
    }
}

@Composable
internal fun ControlContent(
    desiredMode: OperationMode,
    selectedMode: OperationMode,
    onSetMode: (OperationMode) -> Unit,
    robotControlUiState: RobotControlUiState = RobotControlUiState(),
) {
    // Keep the repository / VM mode aligned with the selected destination.
    LaunchedEffect(desiredMode, selectedMode) {
        if (selectedMode != desiredMode) {
            onSetMode(desiredMode)
        }
    }

    ControlLayout(robotControlUiState.robotUiState) {
        when (desiredMode) {
            OperationMode.MANUAL -> ManualControlContent(robotControlUiState)
            OperationMode.AUTO -> AutoControlScreen()
        }
    }
}

@Composable
private fun ControlLayout(
    robotUiState: RobotUiState,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        RobotStatusField(robotUiState = robotUiState)
        Box(Modifier.weight(1f)) { content() }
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
internal fun ManualControlContent(
    robot: RobotControlUiState = RobotControlUiState(),
    onSetJointAngle: (String, Float) -> Unit = { _, _ -> },
    onSetEndEffectorPosition: (EndEffectorPosition) -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val onSubmit: (String, Float) -> Unit = { joint, angle ->
        if (robot.robotUiState !is RobotUiState.Active) onSetJointAngle(joint, angle)
    }
    Column(
        modifier =
            Modifier
                .testTag(MANUAL_CONTROL_SCREEN_TAG)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = MANUAL_CONTROL_BOTTOM_PADDING),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        JointControlsSection {
            JointControlRow(
                jointId = JOINT_ID_J6_BASE,
                degrees = robot.jointAnglesDegrees[JOINT_ID_J6_BASE],
                jointNameRes = R.string.joint_base,
                onSetJointAngle = onSubmit,
            )
            JointControlRow(
                jointId = JOINT_ID_J5_SHOULDER,
                degrees = robot.jointAnglesDegrees[JOINT_ID_J5_SHOULDER],
                jointNameRes = R.string.joint_shoulder,
                onSetJointAngle = onSubmit,
            )
            JointControlRow(
                jointId = JOINT_ID_J4_ELBOW,
                degrees = robot.jointAnglesDegrees[JOINT_ID_J4_ELBOW],
                jointNameRes = R.string.joint_elbow,
                onSetJointAngle = onSubmit,
            )
            JointControlRow(
                jointId = JOINT_ID_J3_WRIST,
                degrees = robot.jointAnglesDegrees[JOINT_ID_J3_WRIST],
                jointNameRes = R.string.joint_wrist,
                onSetJointAngle = onSubmit,
            )
            JointControlRow(
                jointId = JOINT_ID_J1_GRIPPER,
                degrees = robot.jointAnglesDegrees[JOINT_ID_J1_GRIPPER],
                jointNameRes = R.string.joint_gripper,
                onSetJointAngle = onSubmit,
            )
        }
        EndEffectorPositionCard(
            enabled = robot.robotUiState !is RobotUiState.Active,
            onSubmit = onSetEndEffectorPosition,
        )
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
    degrees: Float?,
    onSetJointAngle: (String, Float) -> Unit,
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
        BoxWithConstraints {
            val buttonSize =
                if (maxWidth < JOINT_ROW_COMPACT_WIDTH) COMPACT_JOINT_BUTTON_SIZE else JOINT_BUTTON_SIZE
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

                JointDegreesField(jointId = jointId, degrees = degrees, onSubmit = { onSetJointAngle(jointId, it) })

                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                    JointStepButton(
                        symbol = "−",
                        onClick = { AppLog.d(TAG, "Robot control: $jointId decrease") },
                        modifier = Modifier.size(buttonSize),
                    )
                    JointStepButton(
                        symbol = "+",
                        onClick = { AppLog.d(TAG, "Robot control: $jointId increase") },
                        modifier = Modifier.size(buttonSize),
                    )
                }
            }
        }
    }
}

@Composable
private fun JointDegreesField(
    jointId: String,
    degrees: Float?,
    onSubmit: (Float) -> Unit,
) {
    val reportedDegrees = degrees?.takeIf { it.isFinite() }?.toString().orEmpty()
    var text by rememberSaveable(jointId, reportedDegrees) { mutableStateOf(reportedDegrees) }
    val focusManager = LocalFocusManager.current
    val description = stringResource(R.string.joint_degrees_content_description, jointId)

    val submit = {
        JointAngle.parse(text)?.let { angle ->
            onSubmit(angle)
            focusManager.clearFocus()
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { input -> if (JointAngle.acceptsInput(input)) text = input },
        modifier =
            Modifier
                .width(JOINT_DEGREES_FIELD_WIDTH)
                .testTag("joint_degrees_$jointId")
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        if (event.type == KeyEventType.KeyUp) submit()
                        true
                    } else {
                        false
                    }
                }
                .semantics { contentDescription = description },
        placeholder = { Text(stringResource(R.string.joint_degrees_unavailable)) },
        suffix = { Text(stringResource(R.string.joint_degrees_suffix)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
    )
}

@Composable
private fun JointStepButton(
    symbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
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
