package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sg.maksim.robot.workcell.BuildConfig
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.CapsLetterSpacing
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.AppUiState
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import java.util.Locale

private const val DEBUG = "debug"
const val SETTINGS_SCREEN_TAG = "settings_screen"

data class ConnectionValidation(
    val isValidIpAddress: (String) -> Boolean,
    val parsePort: (String) -> Int?,
)

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: WorkcellViewModel = daggerViewModel(),
    enabled: Boolean = true,
) {
    val uiState by viewModel.ui.collectAsStateWithLifecycle()
    if (!enabled || uiState.robot.robotUiState == RobotUiState.ExecutingAutoCommand) {
        Text(stringResource(R.string.settings_auto_active), modifier.testTag(SETTINGS_SCREEN_TAG))
        return
    }
    SettingsContent(
        uiState = uiState.app,
        connectionBusy = uiState.robot.robotUiState is RobotUiState.Active,
        onConnect = viewModel::setConnectionSettings,
        onReportClick = viewModel::reportPendingCrashReports,
        connectionValidation =
            ConnectionValidation(
                isValidIpAddress = viewModel::isValidIpAddress,
                parsePort = viewModel::parsePort,
            ),
        modifier = modifier,
    )
}

/**
 * Reusable settings UI that can be shown as a full screen (SingleColumn)
 * or as a side panel (TwoColumns).
 */
@Suppress("LongParameterList")
@Composable
fun SettingsContent(
    uiState: AppUiState,
    onConnect: (RobotConnectionSettings) -> Unit,
    onReportClick: () -> Unit,
    connectionValidation: ConnectionValidation,
    modifier: Modifier = Modifier,
    connectionBusy: Boolean = false,
) {
    val scrollState = rememberScrollState()

    Column(
        modifier =
            modifier
                .testTag(SETTINGS_SCREEN_TAG)
                .fillMaxSize()
                .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        ConnectionCard(
            initialSettings = uiState.connectionSettings,
            busy = connectionBusy,
            onConnect = onConnect,
            isValidIpAddress = connectionValidation.isValidIpAddress,
            parsePort = connectionValidation.parsePort,
        )
        ReportCrashCard(
            hasCrashesToReport = uiState.pendingCrashReportsCount > 0,
            onReportClick = onReportClick,
        )
        DebugCrashCard()
        AboutCard()
    }
}

@Suppress("LongParameterList")
@Composable
private fun ConnectionCard(
    initialSettings: RobotConnectionSettings,
    busy: Boolean,
    onConnect: (RobotConnectionSettings) -> Unit,
    isValidIpAddress: (String) -> Boolean,
    parsePort: (String) -> Int?,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var ipAddress by rememberSaveable(initialSettings.ipAddress) {
        mutableStateOf(initialSettings.ipAddress)
    }
    var portText by rememberSaveable(initialSettings.port.toString()) {
        mutableStateOf(initialSettings.port.toString())
    }

    val trimmedIp = remember(ipAddress) { ipAddress.trim() }
    val trimmedPort = remember(portText) { portText.trim() }

    val isIpValid = isValidIpAddress(trimmedIp)
    val parsedPort = parsePort(trimmedPort)
    val isPortValid = parsedPort != null

    // Connect is unavailable while the robot is connecting or running a command.
    val canConnect = isIpValid && isPortValid && !busy
    val onConnectClick = onConnectClick@{
        if (!canConnect) return@onConnectClick
        val port = parsedPort ?: return@onConnectClick
        // In hardware keyboard mode, clearing focus refocuses the first field and reopens the IME.
        if (inputModeManager.inputMode == InputMode.Touch) focusManager.clearFocus()
        keyboardController?.hide()
        onConnect(RobotConnectionSettings(ipAddress = trimmedIp, port = port))
    }
    val formState =
        ConnectionFormState(
            ipAddress = ipAddress,
            portText = portText,
            canConnect = canConnect,
        )

    SettingsCard(
        modifier = modifier,
        title = sectionTitle(R.string.settings_connection_section_title),
        content = {
            ConnectionCardForm(
                state = formState,
                onIpAddressChange = { ipAddress = it },
                onPortTextChange = { portText = it },
                onConnectClick = onConnectClick,
            )
        },
    )
}

private data class ConnectionFormState(
    val ipAddress: String,
    val portText: String,
    val canConnect: Boolean,
)

@Composable
private fun ConnectionCardForm(
    state: ConnectionFormState,
    onIpAddressChange: (String) -> Unit,
    onPortTextChange: (String) -> Unit,
    onConnectClick: () -> Unit,
) {
    ConnectionTextField(
        value = state.ipAddress,
        onValueChange = onIpAddressChange,
        labelText = stringResource(R.string.settings_robot_ip_address_label),
        keyboardType = KeyboardType.Decimal,
        onSubmit = onConnectClick,
    )

    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

    ConnectionTextField(
        value = state.portText,
        onValueChange = onPortTextChange,
        labelText = stringResource(R.string.settings_robot_port_label),
        keyboardType = KeyboardType.Number,
        onSubmit = onConnectClick,
    )

    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

    SettingsButton(
        text = stringResource(R.string.settings_connect_button_label),
        enabled = state.canConnect,
        onClick = onConnectClick,
    )
}

@Composable
private fun ConnectionTextField(
    value: String,
    onValueChange: (String) -> Unit,
    labelText: String,
    keyboardType: KeyboardType,
    onSubmit: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(labelText) },
        modifier =
            Modifier.fillMaxWidth().onPreviewKeyEvent { event ->
                if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                    if (event.type == KeyEventType.KeyUp) onSubmit()
                    true
                } else {
                    false
                }
            },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
    )
}

@Composable
private fun SettingsButton(
    enabled: Boolean,
    text: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ReportCrashCard(
    hasCrashesToReport: Boolean,
    onReportClick: () -> Unit,
) {
    SettingsCard(
        title = sectionTitle(R.string.settings_report_crash_title),
        content =
            if (hasCrashesToReport) {
                {
                    CrashesToReport(onReportClick = onReportClick)
                }
            } else {
                {
                    NoCrashesToReport()
                }
            },
    )
}

@Composable
private fun CrashesToReport(onReportClick: () -> Unit) {
    Column {
        SettingsBodyText(text = stringResource(R.string.settings_report_crashes_message))
        Spacer(modifier = Modifier.height(Dimens.paddingMedium))
        SettingsButton(
            enabled = true,
            text = stringResource(R.string.settings_report),
            onClick = onReportClick,
        )
    }
}

@Composable
private fun NoCrashesToReport() {
    SettingsBodyText(text = stringResource(R.string.settings_report_no_crashes_message))
}

@Composable
fun AboutCard() {
    SettingsCard(
        title = sectionTitle(R.string.settings_about_section_title),
        content = {
            SettingsBodyText(
                text = buildAppVersionLabel(stringResource(R.string.settings_app_version)),
                textAlign = TextAlign.Center,
            )
        },
    )
}

@Composable
internal fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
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
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = CapsLetterSpacing,
            )
            Spacer(modifier = Modifier.height(Dimens.paddingMedium))
            content()
        }
    }
}

@Composable
private fun sectionTitle(
    @StringRes titleRes: Int,
): String = stringResource(titleRes).uppercase(Locale.getDefault())

@Composable
private fun SettingsBodyText(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth(),
        textAlign = textAlign,
    )
}

private fun buildAppVersionLabel(versionLabel: String): String {
    val debugSuffix = if (BuildConfig.DEBUG) " ($DEBUG)" else ""
    return "$versionLabel ${BuildConfig.VERSION_NAME}$debugSuffix"
}
