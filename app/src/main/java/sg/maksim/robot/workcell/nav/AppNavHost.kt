package sg.maksim.robot.workcell.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.main.screens.CameraScreen
import sg.maksim.robot.workcell.ui.view.main.screens.ControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen

@Composable
fun AppNavHost(route: NavRoutes) {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass

    val isExpanded = windowSizeClass.isWidthAtLeastBreakpoint(Dimens.widthBreakpointExpanded)
    val screenEdgePadding =
        when {
            isExpanded -> Dimens.screenEdgePaddingExpanded
            windowSizeClass.isWidthAtLeastBreakpoint(Dimens.widthBreakpointMedium) -> Dimens.screenEdgePaddingMedium
            else -> Dimens.screenEdgePaddingCompact
        }

    @Composable
    fun Content() {
        when (route) {
            NavRoutes.CONTROL -> ControlScreen()
            NavRoutes.CAMERA -> CameraScreen()
            NavRoutes.SETTINGS -> SettingsScreen()
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(screenEdgePadding),
    ) {
        if (isExpanded) {
            // Keep a readable max width on expanded screens while centering content.
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxSize()
                        .widthIn(max = Dimens.screenMaxWidthExpanded),
            ) {
                Content()
            }
        } else {
            Content()
        }
    }
}
