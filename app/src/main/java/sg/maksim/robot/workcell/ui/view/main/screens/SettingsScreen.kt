package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import sg.maksim.robot.workcell.BuildConfig
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.RobotConnectionSettings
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
        SystemCard()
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
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val trimmedIp = remember(ipAddress) { ipAddress.trim() }
    val trimmedPort = remember(portText) { portText.trim() }

    val isIpValid = isValidIpAddress(trimmedIp)
    val parsedPort = parsePort(trimmedPort)
    val isPortValid = parsedPort != null

    val canConnect = isIpValid && isPortValid
    val ipIsError = showErrors && !isIpValid
    val portIsError = showErrors && !isPortValid
    val onConnectClick = onConnectClick@{
        showErrors = true
        val port = parsedPort ?: return@onConnectClick
        if (!isIpValid) return@onConnectClick
        onConnect(RobotConnectionSettings(ipAddress = trimmedIp, port = port))
    }
    val formState =
        ConnectionFormState(
            ipAddress = ipAddress,
            portText = portText,
            ipIsError = ipIsError,
            portIsError = portIsError,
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
    val ipIsError: Boolean,
    val portIsError: Boolean,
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
        isError = state.ipIsError,
    )

    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

    ConnectionPortField(
        value = state.portText,
        onValueChange = onPortTextChange,
        isError = state.portIsError,
    )

    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

    ConnectionConnectButton(
        enabled = state.canConnect,
        onClick = onConnectClick,
    )
}

@Composable
private fun ConnectionIpAddressField(
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.settings_robot_ip_address_label)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        supportingText = {
            if (isError) {
                Text(stringResource(R.string.settings_ip_address_error_invalid))
            }
        },
    )
}

@Composable
private fun ConnectionPortField(
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.settings_robot_port_label)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = {
            if (isError) {
                Text(stringResource(R.string.settings_port_error_invalid))
            }
        },
    )
}

@Composable
private fun ConnectionConnectButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall)) {
            Icon(
                imageVector = Icons.Outlined.Wifi,
                contentDescription = stringResource(R.string.settings_connect_button_content_description),
            )
            Text(
                text = stringResource(R.string.settings_connect_button_label),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SystemCard() {
    SettingsCard(
        title = stringResource(R.string.settings_system_section_title).uppercase(Locale.getDefault()),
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
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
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
