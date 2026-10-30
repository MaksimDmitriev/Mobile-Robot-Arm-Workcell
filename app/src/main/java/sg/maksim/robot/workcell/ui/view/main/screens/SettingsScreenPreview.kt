@file:Suppress("UnusedPrivateMember")

package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.AppUiState

@Preview(name = "Settings - No Crashes", showBackground = true, widthDp = 360)
@Composable
private fun SettingsContentNoCrashesPreview() {
    WorkcellTheme {
        SettingsContent(
            uiState = AppUiState(connectionSettings = RobotConnectionSettings(ipAddress = "192.168.0.10", port = 5000)),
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
    WorkcellTheme {
        SettingsContent(
            uiState =
                AppUiState(
                    connectionSettings = RobotConnectionSettings(ipAddress = "10.0.0.12", port = 29999),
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
