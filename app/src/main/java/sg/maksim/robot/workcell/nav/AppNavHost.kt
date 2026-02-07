package sg.maksim.robot.workcell.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import sg.maksim.robot.workcell.AppLog
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.main.screens.ControlScreen
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen

private const val TAG = "AppNavHost"

@Composable
fun AppNavHost(route: NavRoutes) {
    Box(
        // Screen edge padding
        modifier = Modifier.padding(Dimens.paddingMedium),
    ) {
        val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
        val isWidthExpanded =
            windowSizeClass.isWidthAtLeastBreakpoint(Dimens.WIDTH_BREAKPOINT_EXPANDED)
        val isHeightMedium =
            windowSizeClass.isHeightAtLeastBreakpoint(Dimens.HEIGHT_BREAKPOINT_MEDIUM)

        val screenEdgePadding =
            when {
                isWidthExpanded && !isHeightMedium -> {
                    AppLog.d(TAG, "expanded width, compact height")
                    Dimens.screenEdgePaddingExpanded
                }

                windowSizeClass.isWidthAtLeastBreakpoint(Dimens.WIDTH_BREAKPOINT_MEDIUM) -> {
                    AppLog.d(TAG, "medium")
                    Dimens.screenEdgePaddingMedium
                }

                else -> {
                    AppLog.d(TAG, "compact")
                    Dimens.screenEdgePaddingCompact
                }
            }
        when (route) {
            NavRoutes.CONTROL -> ControlScreen()
            NavRoutes.SETTINGS -> SettingsScreen()
        }
    }
}
