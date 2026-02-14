package sg.maksim.robot.workcell.nav

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import sg.maksim.robot.workcell.ui.theme.Dimens

enum class ScreenDisplayArea {
    SINGLE_COLUMN,
    TWO_COLUMNS,
}

/**
 * Single source of truth for adaptive layout selection.
 *
 * Logic intentionally matches the app's previous behavior (width + height breakpoints).
 *
 * - [ScreenDisplayArea.SINGLE_COLUMN]: show single column + bottom navigation
 * - [ScreenDisplayArea.TWO_COLUMNS]: show main content + settings side-by-side
 */
@Composable
fun rememberScreenDisplayArea(): ScreenDisplayArea {
    val windowSizeClass =
        currentWindowAdaptiveInfo(
            supportLargeAndXLargeWidth = true,
        ).windowSizeClass
    return remember(windowSizeClass) {
        val isWidthAtLeastExpanded =
            windowSizeClass.isWidthAtLeastBreakpoint(Dimens.WIDTH_BREAKPOINT_EXPANDED)
        val isHeightAtLeastMedium =
            windowSizeClass.isHeightAtLeastBreakpoint(Dimens.HEIGHT_BREAKPOINT_MEDIUM)
        val isWidthAtLeastMedium =
            windowSizeClass.isWidthAtLeastBreakpoint(Dimens.WIDTH_BREAKPOINT_MEDIUM)

        when {
            isWidthAtLeastExpanded -> {
                if (isHeightAtLeastMedium) {
                    ScreenDisplayArea.TWO_COLUMNS
                } else {
                    ScreenDisplayArea.SINGLE_COLUMN
                }
            }

            isWidthAtLeastMedium -> {
                ScreenDisplayArea.TWO_COLUMNS
            }

            else -> {
                ScreenDisplayArea.SINGLE_COLUMN
            }
        }
    }
}
