package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.ui.theme.RoboPilotTheme
import sg.maksim.robot.workcell.ui.view.RoboPilotUiState

class ScreenshotTests {
    @PreviewTest
    @Preview(name = "Settings content - no crashes", showBackground = false, widthDp = 360, heightDp = 800)
    @Composable
    fun SettingsContentNoCrashes() {
        ScreenshotRoot {
            SettingsContent(
                uiState =
                    RoboPilotUiState(
                        connection = RobotConnectionSettings(ipAddress = "192.168.0.120", port = 5000),
                        pendingCrashReportsCount = 0,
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

    @PreviewTest
    @Preview(name = "Settings content - no crashes (dark)", showBackground = false, widthDp = 360, heightDp = 800)
    @Composable
    fun SettingsContentNoCrashesDark() {
        ScreenshotRoot(darkTheme = true) {
            SettingsContent(
                uiState =
                    RoboPilotUiState(
                        connection = RobotConnectionSettings(ipAddress = "192.168.0.120", port = 5000),
                        pendingCrashReportsCount = 0,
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

    @PreviewTest
    @Preview(name = "Settings content - crashes pending", showBackground = false, widthDp = 840, heightDp = 900)
    @Composable
    fun SettingsContentWithPendingCrashes() {
        ScreenshotRoot {
            SettingsContent(
                uiState =
                    RoboPilotUiState(
                        connection = RobotConnectionSettings(ipAddress = "10.0.0.2", port = 29999),
                        pendingCrashReportsCount = 2,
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

    @PreviewTest
    @Preview(name = "Settings content - crashes pending (dark)", showBackground = false, widthDp = 840, heightDp = 900)
    @Composable
    fun SettingsContentWithPendingCrashesDark() {
        ScreenshotRoot(darkTheme = true) {
            SettingsContent(
                uiState =
                    RoboPilotUiState(
                        connection = RobotConnectionSettings(ipAddress = "10.0.0.2", port = 29999),
                        pendingCrashReportsCount = 2,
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

    @PreviewTest
    @Preview(name = "Control content - manual", showBackground = false, widthDp = 360, heightDp = 800)
    @Composable
    fun ControlContentManual() {
        ScreenshotRoot {
            ControlContent(
                desiredMode = OperationMode.MANUAL,
                selectedMode = OperationMode.MANUAL,
                onSetMode = {},
                onStepJoint = { _, _ -> },
            )
        }
    }

    @PreviewTest
    @Preview(name = "Control content - manual (dark)", showBackground = false, widthDp = 360, heightDp = 800)
    @Composable
    fun ControlContentManualDark() {
        ScreenshotRoot(darkTheme = true) {
            ControlContent(
                desiredMode = OperationMode.MANUAL,
                selectedMode = OperationMode.MANUAL,
                onSetMode = {},
                onStepJoint = { _, _ -> },
            )
        }
    }

    @PreviewTest
    @Preview(name = "Control content - auto", showBackground = false, widthDp = 360, heightDp = 600)
    @Composable
    fun ControlContentAuto() {
        ScreenshotRoot {
            ControlContent(
                desiredMode = OperationMode.AUTO,
                selectedMode = OperationMode.AUTO,
                onSetMode = {},
                onStepJoint = { _, _ -> },
            )
        }
    }

    @PreviewTest
    @Preview(name = "Control content - auto (dark)", showBackground = false, widthDp = 360, heightDp = 600)
    @Composable
    fun ControlContentAutoDark() {
        ScreenshotRoot(darkTheme = true) {
            ControlContent(
                desiredMode = OperationMode.AUTO,
                selectedMode = OperationMode.AUTO,
                onSetMode = {},
                onStepJoint = { _, _ -> },
            )
        }
    }
}

@Composable
private fun ScreenshotRoot(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    RoboPilotTheme(darkTheme = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            content()
        }
    }
}
