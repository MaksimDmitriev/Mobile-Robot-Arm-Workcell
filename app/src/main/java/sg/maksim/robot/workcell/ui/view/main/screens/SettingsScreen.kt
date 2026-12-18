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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import sg.maksim.robot.workcell.domain.model.DashboardSettings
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
    val pairingDigest by viewModel.pairingDigest.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.loadPairingDigest() }
    SettingsContent(
        uiState = uiState.app,
        connectionBusy = uiState.robot.robotUiState is RobotUiState.Active,
        onConnect = viewModel::setConnectionSettings,
        onSaveDashboard = viewModel::saveDashboardSettings,
        connectionValidation =
            ConnectionValidation(
                isValidIpAddress = viewModel::isValidIpAddress,
                parsePort = viewModel::parsePort,
            ),
        modifier = modifier,
        onConnectPressed = viewModel::onConnectPressed,
        pairingDigest = pairingDigest,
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
    onSaveDashboard: (DashboardSettings) -> Unit,
    connectionValidation: ConnectionValidation,
    modifier: Modifier = Modifier,
    connectionBusy: Boolean = false,
    onConnectPressed: () -> Unit = {},
    pairingDigest: String? = null,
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
        AddressCard(
            labels =
                AddressCardLabels(
                    title = R.string.settings_connection_section_title,
                    ipAddress = R.string.settings_robot_ip_address_label,
                    button = R.string.settings_connect_button_label,
                ),
            initialIpAddress = uiState.connectionSettings.ipAddress,
            initialPort = uiState.connectionSettings.port,
            onSubmit = { ip, port -> onConnect(RobotConnectionSettings(ipAddress = ip, port = port)) },
            isValidIpAddress = connectionValidation.isValidIpAddress,
            parsePort = connectionValidation.parsePort,
            busy = connectionBusy,
            onButtonPressed = onConnectPressed,
        )
        AddressCard(
            labels =
                AddressCardLabels(
                    title = R.string.settings_dashboard_section_title,
                    ipAddress = R.string.settings_dashboard_ip_address_label,
                    button = R.string.settings_save_button_label,
                ),
            initialIpAddress = uiState.dashboardSettings.ipAddress,
            initialPort = uiState.dashboardSettings.port,
            onSubmit = { ip, port -> onSaveDashboard(DashboardSettings(ipAddress = ip, port = port)) },
            isValidIpAddress = connectionValidation.isValidIpAddress,
            parsePort = connectionValidation.parsePort,
        )
        if (pairingDigest != null) {
            SettingsCard(title = sectionTitle(R.string.settings_pairing_title), content = {
                SettingsBodyText(stringResource(R.string.settings_pairing_description))
                Spacer(Modifier.height(Dimens.paddingMedium))
                SelectionContainer { SettingsBodyText(pairingDigest) }
            })
        }
        DebugCrashCard()
        AboutCard()
    }
}

private data class AddressCardLabels(
    @StringRes val title: Int,
    @StringRes val ipAddress: Int,
    @StringRes val button: Int,
)

/** An IP address and port form with a submit button, used for both the robot and the dashboard. */
@Suppress("LongParameterList")
@Composable
private fun AddressCard(
    labels: AddressCardLabels,
    initialIpAddress: String,
    initialPort: Int,
    onSubmit: (ipAddress: String, port: Int) -> Unit,
    isValidIpAddress: (String) -> Boolean,
    parsePort: (String) -> Int?,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
    onButtonPressed: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var ipAddress by rememberSaveable(initialIpAddress) { mutableStateOf(initialIpAddress) }
    var portText by rememberSaveable(initialPort.toString()) { mutableStateOf(initialPort.toString()) }

    val trimmedIp = remember(ipAddress) { ipAddress.trim() }
    val trimmedPort = remember(portText) { portText.trim() }

    val isIpValid = isValidIpAddress(trimmedIp)
    val parsedPort = parsePort(trimmedPort)
    val isPortValid = parsedPort != null

    // Submitting is unavailable while busy, e.g. the robot is connecting or running a command.
    val canSubmit = isIpValid && isPortValid && !busy
    val onSubmitClick = onSubmitClick@{
        if (!canSubmit) return@onSubmitClick
        val port = parsedPort ?: return@onSubmitClick
        // In hardware keyboard mode, clearing focus refocuses the first field and reopens the IME.
        if (inputModeManager.inputMode == InputMode.Touch) focusManager.clearFocus()
        keyboardController?.hide()
        onSubmit(trimmedIp, port)
    }
    val formState =
        ConnectionFormState(
            labels = labels,
            ipAddress = ipAddress,
            portText = portText,
            canSubmit = canSubmit,
        )

    SettingsCard(
        modifier = modifier,
        title = sectionTitle(labels.title),
        content = {
            AddressCardForm(
                state = formState,
                onIpAddressChange = { ipAddress = it },
                onPortTextChange = { portText = it },
                onSubmitClick = onSubmitClick,
                onButtonClick = {
                    onButtonPressed()
                    onSubmitClick()
                },
            )
        },
    )
}

private data class ConnectionFormState(
    val labels: AddressCardLabels,
    val ipAddress: String,
    val portText: String,
    val canSubmit: Boolean,
)

@Composable
private fun AddressCardForm(
    state: ConnectionFormState,
    onIpAddressChange: (String) -> Unit,
    onPortTextChange: (String) -> Unit,
    onSubmitClick: () -> Unit,
    onButtonClick: () -> Unit,
) {
    ConnectionTextField(
        value = state.ipAddress,
        onValueChange = onIpAddressChange,
        labelText = stringResource(state.labels.ipAddress),
        keyboardType = KeyboardType.Decimal,
        onSubmit = onSubmitClick,
    )

    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

    ConnectionTextField(
        value = state.portText,
        onValueChange = onPortTextChange,
        labelText = stringResource(R.string.settings_robot_port_label),
        keyboardType = KeyboardType.Number,
        onSubmit = onSubmitClick,
    )

    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

    SettingsButton(
        text = stringResource(state.labels.button),
        enabled = state.canSubmit,
        onClick = onButtonClick,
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
