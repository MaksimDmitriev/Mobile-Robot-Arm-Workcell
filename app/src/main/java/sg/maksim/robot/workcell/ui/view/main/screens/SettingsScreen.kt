package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import sg.maksim.robot.workcell.BuildConfig
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.CapsLetterSpacing
import sg.maksim.robot.workcell.ui.theme.Dimens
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
fun SettingsContent(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        SystemCard()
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
