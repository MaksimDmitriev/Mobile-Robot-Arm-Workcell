package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Deferred
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RobotControlUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import sg.maksim.robot.workcell.ui.view.canExecuteCommand

private val MANUAL_CONTROL_BOTTOM_PADDING = 120.dp
const val MANUAL_CONTROL_SCREEN_TAG = "manual_control_screen"
const val AUTO_CONTROL_SCREEN_TAG = "auto_control_screen"

@Composable
fun ControlScreen(
    desiredMode: OperationMode,
    viewModel: WorkcellViewModel = daggerViewModel(),
    showAutoStop: Boolean = false,
) {
    val controlState by viewModel.ui.collectAsStateWithLifecycle()
    val autoRun by viewModel.autoRun.collectAsStateWithLifecycle()
    LaunchedEffect(desiredMode, controlState.app.selectedMode) {
        if (controlState.app.selectedMode != desiredMode) viewModel.setMode(desiredMode)
    }
    Box(Modifier.fillMaxSize()) {
        when (desiredMode) {
            OperationMode.MANUAL ->
                ManualControlContent(
                    robot = controlState.robot,
                    onSetJointAngles = viewModel::setJointAngles,
                    onStepJoint = viewModel::stepJoint,
                    onJogJoint = viewModel::jogJoint,
                    onSetEndEffectorPosition = viewModel::setEndEffectorPosition,
                )
            OperationMode.AUTO -> {
                val robotState = controlState.robot.robotUiState
                AutoControlContent(
                    phase = AutoControlPhase.forRun(robotState, autoRun),
                    milestone = autoRun?.milestone,
                    canSendCommand = robotState.canExecuteCommand(),
                    onStart = viewModel::startAuto,
                    onReset = viewModel::resetAuto,
                    showAutoStop = showAutoStop,
                )
            }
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

    Box(Modifier.fillMaxSize()) {
        when (desiredMode) {
            OperationMode.MANUAL -> ManualControlContent(robotControlUiState)
            OperationMode.AUTO ->
                AutoControlContent(AutoControlPhase.forRobotState(robotControlUiState.robotUiState))
        }
    }
}

@Composable
internal fun ManualControlContent(
    robot: RobotControlUiState = RobotControlUiState(),
    onSetJointAngles: (Map<String, Float>) -> Unit = {},
    onStepJoint: (String, JointDirection) -> Unit = { _, _ -> },
    onSetEndEffectorPosition: (EndEffectorPosition) -> Unit = {},
    onJogJoint: (String, JointDirection, Deferred<Unit>) -> Unit = { _, _, _ -> Unit },
) {
    val scrollState = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .testTag(MANUAL_CONTROL_SCREEN_TAG)
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    // No top padding, so the first joint card lines up with the Settings panel.
                    .padding(bottom = MANUAL_CONTROL_BOTTOM_PADDING),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            JointAngleControls(robot, onSetJointAngles, onStepJoint, onJogJoint)
            EndEffectorPositionCard(
                enabled = robot.robotUiState.canExecuteCommand(),
                onSubmit = onSetEndEffectorPosition,
                reportedPosition = robot.readings.endEffectorPosition,
                readbackRevision = robot.readings.readbackRevision,
            )
        }
        // Fade only once content scrolls under the top edge; at rest it would wash out the first card.
        if (scrollState.canScrollBackward) {
            val fade = Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, Color.Transparent))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(Dimens.paddingLarge)
                    .background(fade),
            )
        }
    }
}
