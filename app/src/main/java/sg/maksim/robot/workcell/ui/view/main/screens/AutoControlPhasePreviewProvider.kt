@file:Suppress("UnusedPrivateMember")

package sg.maksim.robot.workcell.ui.view.main.screens

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.model.AutoMilestone
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.AppUiState
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.main.WorkcellNavigation
import sg.maksim.robot.workcell.ui.view.main.WorkcellScreenSingleColumn
import sg.maksim.robot.workcell.ui.view.main.WorkcellScreenTwoColumns

internal class AutoControlPhasePreviewProvider : PreviewParameterProvider<AutoControlPhase> {
    override val values = AutoControlPhase.entries.asSequence()
}

@Preview(name = "Auto mode (light)", widthDp = 412, heightDp = 915)
@Preview(name = "Auto mode (dark)", widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AutoModePreview(
    @PreviewParameter(AutoControlPhasePreviewProvider::class) phase: AutoControlPhase,
) {
    AutoControlPreview(phase)
}

@Composable
internal fun AutoControlPreview(
    phase: AutoControlPhase,
    darkTheme: Boolean = isSystemInDarkTheme(),
    twoColumns: Boolean = false,
) {
    val robotUiState =
        when {
            phase == AutoControlPhase.NotReady -> RobotUiState.Disconnected
            phase.isActive -> RobotUiState.ExecutingAutoCommand
            else -> RobotUiState.Connected
        }
    val navigation = WorkcellNavigation(NavRoutes.AUTO_CONTROL, robotUiState) {}
    val snackbarHost = remember { SnackbarHostState() }
    val milestone =
        when (phase) {
            AutoControlPhase.Running -> AutoMilestone.PickedFrom2
            AutoControlPhase.ReturningHome, AutoControlPhase.JobComplete -> AutoMilestone.PlacedAt4
            AutoControlPhase.StopRequested, AutoControlPhase.Stopped -> AutoMilestone.PlacedAt3
            else -> null
        }
    val content: @Composable () -> Unit = {
        AutoControlContent(phase, milestone, canSendCommand = true, showAutoStop = navigation.showAutoStop)
    }
    WorkcellTheme(darkTheme = darkTheme) {
        if (twoColumns) {
            WorkcellScreenTwoColumns(
                navigation = navigation,
                snackbarHostState = snackbarHost,
                onStopAuto = {},
                settings = { enabled -> PreviewSettings(enabled) },
                content = content,
            )
        } else {
            WorkcellScreenSingleColumn(
                navigation = navigation,
                snackbarHostState = snackbarHost,
                onStopAuto = {},
                content = content,
            )
        }
    }
}

@Composable
private fun PreviewSettings(enabled: Boolean) {
    if (enabled) {
        SettingsContent(
            uiState = AppUiState(connectionSettings = RobotConnectionSettings.DEFAULT),
            onConnect = {},
            onSaveDashboard = {},
            connectionValidation = ConnectionValidation(isValidIpAddress = { true }, parsePort = String::toIntOrNull),
        )
    } else {
        Text(stringResource(R.string.settings_auto_active))
    }
}
