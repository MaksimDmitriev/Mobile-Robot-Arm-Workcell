@file:Suppress("UnusedPrivateMember")

package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.ui.theme.RoboPilotTheme
import sg.maksim.robot.workcell.ui.view.RoboPilotUiState

@Preview(name = "Settings - No Crashes", showBackground = true, widthDp = 360)
@Composable
private fun SettingsContentNoCrashesPreview() {
    RoboPilotTheme {
        SettingsContent(
            uiState = RoboPilotUiState(connection = RobotConnectionSettings(ipAddress = "192.168.0.10", port = 5000)),
            onConnect = {},
            onReportClick = {},
            connectionValidation =
                ConnectionValidation(
                    isValidIpAddress = { true },
                    parsePort = { it.toIntOrNull() },
                ),
        )
    }
}

@Preview(name = "Settings - Crashes Pending", showBackground = true, widthDp = 840)
@Composable
private fun SettingsContentWithCrashesPreview() {
    RoboPilotTheme {
        SettingsContent(
            uiState =
                RoboPilotUiState(
                    connection = RobotConnectionSettings(ipAddress = "10.0.0.12", port = 29999),
                    pendingCrashReportsCount = 3,
                ),
            onConnect = {},
            onReportClick = {},
            connectionValidation =
                ConnectionValidation(
                    isValidIpAddress = { true },
                    parsePort = { it.toIntOrNull() },
                ),
        )
    }
}
