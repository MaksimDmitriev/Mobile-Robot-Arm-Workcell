@file:Suppress("UnusedPrivateMember")

package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.theme.RoboPilotTheme

@Preview(name = "Control - Manual", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun ControlContentManualPreview() {
    RoboPilotTheme {
        ControlContent(
            desiredMode = OperationMode.MANUAL,
            selectedMode = OperationMode.MANUAL,
            onSetMode = {},
            onStepJoint = { _, _ -> },
        )
    }
}

@Preview(name = "Control - Auto", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ControlContentAutoPreview() {
    RoboPilotTheme {
        ControlContent(
            desiredMode = OperationMode.AUTO,
            selectedMode = OperationMode.AUTO,
            onSetMode = {},
            onStepJoint = { _, _ -> },
        )
    }
}
