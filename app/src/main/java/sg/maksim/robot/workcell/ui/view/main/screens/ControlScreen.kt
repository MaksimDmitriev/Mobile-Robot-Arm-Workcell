package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RobotControlUiState
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import sg.maksim.robot.workcell.ui.view.main.components.RobotStatusField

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
                    onSetJointAngles = viewModel::setJointAngles,
                    onStepJoint = viewModel::stepJoint,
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
    onSetJointAngles: (Map<String, Float>) -> Unit = {},
    onStepJoint: (String, JointDirection) -> Unit = { _, _ -> },
    onSetEndEffectorPosition: (EndEffectorPosition) -> Unit = {},
) {
    val scrollState = rememberScrollState()
    Column(
        modifier =
            Modifier
                .testTag(MANUAL_CONTROL_SCREEN_TAG)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = MANUAL_CONTROL_BOTTOM_PADDING),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        JointAngleControls(robot, onSetJointAngles, onStepJoint)
        EndEffectorPositionCard(
            enabled = robot.robotUiState !is RobotUiState.Active,
            onSubmit = onSetEndEffectorPosition,
            reportedPosition = robot.readings.endEffectorPosition,
            readbackRevision = robot.readings.readbackRevision,
        )
    }
}
