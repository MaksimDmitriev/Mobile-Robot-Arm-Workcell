package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import sg.maksim.robot.workcell.ui.theme.RoboPilotTheme

@PreviewTest
@Preview(showBackground = true, widthDp = 393, heightDp = 852)
@Composable
fun SettingsScreenScreenshotTest() {
    RoboPilotTheme(darkTheme = false) {
        Text(text = "123")
    }
}

