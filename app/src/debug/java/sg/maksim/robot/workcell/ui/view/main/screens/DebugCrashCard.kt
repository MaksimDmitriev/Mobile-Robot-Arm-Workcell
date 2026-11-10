package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.util.CrashReporter
import java.util.Locale

@Composable
internal fun DebugCrashCard() {
    val coroutineScope = rememberCoroutineScope()

    SettingsCard(
        title = stringResource(R.string.settings_debug_section_title).uppercase(Locale.getDefault()),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                CrashButton(R.string.settings_main_thread_crash) {
                    error("Test main-thread crash")
                }
                CrashButton(R.string.settings_background_thread_crash) {
                    Thread({ error("Test background-thread crash") }, "debug-crash-thread").start()
                }
                CrashButton(R.string.settings_handled_coroutine_exception) {
                    coroutineScope.launch(CrashReporter.globalCoroutineExceptionHandler) {
                        error("Test handled coroutine exception")
                    }
                }
            }
        },
    )
}

@Composable
private fun CrashButton(
    @StringRes label: Int,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
    ) {
        Text(stringResource(label))
    }
}
