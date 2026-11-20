package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest

class AutoScreenshotTests {
    @PreviewTest
    @Preview(name = "Auto not ready", device = "spec:width=412dp,height=915dp,dpi=160")
    @Composable
    fun NotReady() = AutoControlPreview(AutoControlPhase.NotReady)

    @PreviewTest
    @Preview(name = "Auto running", device = "spec:width=412dp,height=915dp,dpi=160")
    @Composable
    fun Running() = AutoControlPreview(AutoControlPhase.Running, darkTheme = true)

    @PreviewTest
    @Preview(name = "Auto returning home", device = "spec:width=412dp,height=915dp,dpi=160")
    @Composable
    fun ReturningHome() = AutoControlPreview(AutoControlPhase.ReturningHome)

    @PreviewTest
    @Preview(name = "Auto job complete", device = "spec:width=412dp,height=915dp,dpi=160")
    @Composable
    fun JobComplete() = AutoControlPreview(AutoControlPhase.JobComplete)

    @PreviewTest
    @Preview(name = "Auto stop requested", device = "spec:width=412dp,height=915dp,dpi=160")
    @Composable
    fun StopRequested() = AutoControlPreview(AutoControlPhase.StopRequested)

    @PreviewTest
    @Preview(name = "Auto stopped", device = "spec:width=412dp,height=915dp,dpi=160")
    @Composable
    fun Stopped() = AutoControlPreview(AutoControlPhase.Stopped, darkTheme = true)

    @PreviewTest
    @Preview(name = "Auto narrow phone", device = "spec:width=320dp,height=640dp,dpi=160")
    @Composable
    fun NarrowPhone() = AutoControlPreview(AutoControlPhase.Ready, darkTheme = true)

    @PreviewTest
    @Preview(name = "Auto phone running", device = "spec:width=360dp,height=800dp,dpi=160")
    @Composable
    fun PhoneRunning() = AutoControlPreview(AutoControlPhase.Running)

    @PreviewTest
    @Preview(name = "Auto small tablet stop requested", device = "spec:width=600dp,height=960dp,dpi=160")
    @Composable
    fun SmallTabletStopRequested() = AutoControlPreview(AutoControlPhase.StopRequested, darkTheme = true, twoColumns = true)

    @PreviewTest
    @Preview(name = "Auto landscape phone", device = "spec:width=800dp,height=360dp,dpi=160")
    @Composable
    fun LandscapePhone() = AutoControlPreview(AutoControlPhase.Ready, twoColumns = true)

    @PreviewTest
    @Preview(name = "Auto short wide stopped", device = "spec:width=960dp,height=400dp,dpi=160")
    @Composable
    fun ShortWideStopped() = AutoControlPreview(AutoControlPhase.Stopped)

    @PreviewTest
    @Preview(name = "Auto short wide stopped (dark)", device = "spec:width=960dp,height=400dp,dpi=160")
    @Composable
    fun ShortWideStoppedDark() = AutoControlPreview(AutoControlPhase.Stopped, darkTheme = true)

    @PreviewTest
    @Preview(name = "Auto wide tablet", device = "spec:width=1280dp,height=800dp,dpi=160")
    @Composable
    fun WideTablet() = AutoControlPreview(AutoControlPhase.Ready, twoColumns = true)
}
