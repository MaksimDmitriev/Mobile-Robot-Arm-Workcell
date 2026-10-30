@file:Suppress("UnusedPrivateMember")

package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme

@Preview(name = "Control - Manual", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun ControlContentManualPreview() {
    WorkcellTheme {
        ControlContent(
            desiredMode = OperationMode.MANUAL,
            selectedMode = OperationMode.MANUAL,
            onSetMode = {},
        )
    }
}

@Preview(name = "Control - Auto", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ControlContentAutoPreview() {
    WorkcellTheme {
        ControlContent(
            desiredMode = OperationMode.AUTO,
            selectedMode = OperationMode.AUTO,
            onSetMode = {},
        )
    }
}
