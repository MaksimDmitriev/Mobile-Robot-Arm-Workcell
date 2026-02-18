package sg.maksim.robot.workcell.ui.view.main.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import sg.maksim.robot.workcell.BuildConfig
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.CapsLetterSpacing
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel
import java.util.Locale

private const val SPACE = ' '
private const val LEFT_PARENTHESIS = '('
private const val RIGHT_PARENTHESIS = ')'
private const val DEBUG = "debug"
const val SETTINGS_SCREEN_TAG = "settings_screen"

@Composable
fun SettingsScreen() {
    SettingsContent()
}

/**
 * Reusable settings UI that can be shown as a full screen (SingleColumn)
 * or as a side panel (TwoColumns).
 */
@Composable
fun SettingsContent(modifier: Modifier = Modifier) {
    val viewModel: RoboPilotViewModel = daggerViewModel()
    val uiState by viewModel.ui.collectAsState()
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
            initialSettings = uiState.connection,
            onConnect = viewModel::setConnectionSettings,
            isValidIpAddress = viewModel::isValidIpAddress,
            parsePort = viewModel::parsePort,
        )
        ReportCrashCard()
        AboutCard()
    }
}

@Composable
private fun ConnectionCard(
    initialSettings: RobotConnectionSettings,
    onConnect: (RobotConnectionSettings) -> Unit,
    isValidIpAddress: (String) -> Boolean,
    parsePort: (String) -> Int?,
    modifier: Modifier = Modifier,
) {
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

    val canConnect = isIpValid && isPortValid
    val onConnectClick = onConnectClick@{
        val port = parsedPort ?: return@onConnectClick
        if (!isIpValid) return@onConnectClick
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
        title =
            stringResource(R.string.settings_connection_section_title)
                .uppercase(Locale.getDefault()),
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
    ConnectionIpAddressField(
        value = state.ipAddress,
        onValueChange = onIpAddressChange,
    )

    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

    ConnectionPortField(
        value = state.portText,
        onValueChange = onPortTextChange,
    )

    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

    SettingsButton(
        text = stringResource(R.string.settings_connect_button_label),
        enabled = state.canConnect,
        onClick = onConnectClick,
    )
}

@Composable
private fun ConnectionIpAddressField(
    value: String,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.settings_robot_ip_address_label)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

@Composable
private fun ConnectionPortField(
    value: String,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.settings_robot_port_label)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun SettingsButton(
    enabled: Boolean,
    text: String,
    onClick: () -> Unit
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
fun ReportCrashCard() {
    SettingsCard(
        title = stringResource(R.string.settings_report_crash_title).uppercase(Locale.getDefault()),
        content = if (false) {
            {
                CrashesToReport()
            }
        } else {
            {
                NoCrashesToReport()
            }
        },
    )
}

@Composable
private fun CrashesToReport() {
    Column {
        Text(
            text = stringResource(R.string.settings_report_crashes_message),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(Dimens.paddingMedium))
        SettingsButton(
            enabled = true,
            text = stringResource(R.string.settings_report),
            onClick = {}
        )
    }
}

@Composable
private fun NoCrashesToReport() {
    Text(
        text = stringResource(R.string.settings_report_no_crashes_message),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun AboutCard() {
    SettingsCard(
        title = stringResource(R.string.settings_about_section_title).uppercase(Locale.getDefault()),
        content = {
            val appVersion =
                StringBuilder()
                    .append(stringResource(R.string.settings_app_version))
                    .append(SPACE)
                    .append(BuildConfig.VERSION_NAME)
                    .apply {
                        if (BuildConfig.DEBUG) {
                            append(SPACE)
                            append(LEFT_PARENTHESIS)
                            append(DEBUG)
                            append(RIGHT_PARENTHESIS)
                        }
                    }
                    .toString()
            Text(
                text = appVersion,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        },
    )
}

@Composable
private fun SettingsCard(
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
