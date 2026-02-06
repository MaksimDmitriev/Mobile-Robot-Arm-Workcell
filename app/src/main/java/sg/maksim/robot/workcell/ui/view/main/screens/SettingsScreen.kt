package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.tooling.preview.Preview
import sg.maksim.robot.workcell.BuildConfig
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.Dimens
import java.util.Locale

@Composable
fun SettingsScreen() {
    Column {
//        SystemCard()
    }
}

@Preview
@Composable
fun Dummy() {
    SystemCard()
}

@Composable
fun SystemCard(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            Dimens.borderThin,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            // Title
            val appVersion = StringBuilder()
                .append(stringResource(R.string.settings_app_version))
                .append(" ")
                .append(BuildConfig.VERSION_NAME)
                .apply {
                    if (BuildConfig.DEBUG) {
                        append(" (debug)")
                    }
                }
                .toString()
            Text(
                text = stringResource(R.string.settings_system_section_title).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = Dimens.letterSpacingCaps
            )

            Spacer(modifier = Modifier.height(Dimens.paddingMedium))

            // App Version
            Text(
                text = appVersion,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}