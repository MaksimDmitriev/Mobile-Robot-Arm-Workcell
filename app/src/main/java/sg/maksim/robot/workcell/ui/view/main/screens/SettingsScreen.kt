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
import androidx.compose.foundation.text.KeyboardOptions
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
        )
        SystemCard()
    }
}

@Composable
private fun ConnectionCard(
    initialSettings: RobotConnectionSettings,
    onConnect: (RobotConnectionSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var ipAddress by rememberSaveable(initialSettings.ipAddress) { mutableStateOf(initialSettings.ipAddress) }
    var portText by rememberSaveable(initialSettings.port.toString()) { mutableStateOf(initialSettings.port.toString()) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val trimmedIp = remember(ipAddress) { ipAddress.trim() }
    val trimmedPort = remember(portText) { portText.trim() }

    val isIpValid = isValidIpv4(trimmedIp)
    val parsedPort = parsePort(trimmedPort)
    val isPortValid = parsedPort != null

    val canConnect = isIpValid && isPortValid
    val ipIsError = showErrors && !isIpValid
    val portIsError = showErrors && !isPortValid

    SettingsCard(
        modifier = modifier,
        title =
            stringResource(R.string.settings_connection_section_title)
                .uppercase(Locale.getDefault()),
        content = {
            OutlinedTextField(
                value = ipAddress,
                onValueChange = { ipAddress = it },
                label = { Text(stringResource(R.string.settings_robot_ip_address_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = ipIsError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = {
                    if (ipIsError) {
                        Text(stringResource(R.string.settings_ip_address_error_invalid))
                    }
                },
            )

            Spacer(modifier = Modifier.height(Dimens.paddingMedium))

            OutlinedTextField(
                value = portText,
                onValueChange = { portText = it },
                label = { Text(stringResource(R.string.settings_robot_port_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = portIsError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = {
                    if (portIsError) {
                        Text(stringResource(R.string.settings_port_error_invalid))
                    }
                },
            )

            Spacer(modifier = Modifier.height(Dimens.paddingMedium))

            Button(
                onClick = {
                    showErrors = true
                    val port = parsedPort ?: return@Button
                    if (!isIpValid) return@Button
                    onConnect(RobotConnectionSettings(ipAddress = trimmedIp, port = port))
                },
                enabled = canConnect,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall)) {
                    Icon(
                        imageVector = Icons.Outlined.Wifi,
                        contentDescription =
                            stringResource(R.string.settings_connect_button_content_description),
                    )
                    Text(
                        text = stringResource(R.string.settings_connect_button_label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    )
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

private fun isValidIpv4(ip: String): Boolean {
    val parts = ip.split('.')
    if (parts.size != 4) return false
    return parts.all { part ->
        if (part.isEmpty()) return@all false
        if (part.length > 1 && part.startsWith('0')) return@all false
        val n = part.toIntOrNull() ?: return@all false
        n in 0..255
    }
}

private fun parsePort(portText: String): Int? {
    val port = portText.toIntOrNull() ?: return null
    return port.takeIf { it in 1..65535 }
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
