package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import sg.maksim.robot.workcell.ui.theme.RoboPilotTheme

class ScreenshotTests {

    @PreviewTest
    @Preview(showBackground = true)
    @Composable
    fun SampleText() {
        RoboPilotTheme {
            Text(text = "Sample")
        }
    }
}


