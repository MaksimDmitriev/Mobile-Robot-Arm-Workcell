package sg.maksim.robot.workcell.nav

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import sg.maksim.robot.workcell.util.AppLog
import sg.maksim.robot.workcell.ui.theme.Dimens

private const val TAG = "ScreenDisplayArea"

enum class ScreenDisplayArea {
    SINGLE_COLUMN,
    TWO_COLUMNS,
}

fun resolveScreenDisplayArea(
    widthDp: Int,
    heightDp: Int,
): ScreenDisplayArea =
    resolveScreenDisplayArea(
        isWidthAtLeastExpanded = widthDp >= Dimens.WIDTH_BREAKPOINT_EXPANDED,
        isHeightAtLeastMedium = heightDp >= Dimens.HEIGHT_BREAKPOINT_MEDIUM,
        isWidthAtLeastMedium = widthDp >= Dimens.WIDTH_BREAKPOINT_MEDIUM,
    )

fun resolveScreenDisplayArea(
    isWidthAtLeastExpanded: Boolean,
    isHeightAtLeastMedium: Boolean,
    isWidthAtLeastMedium: Boolean,
): ScreenDisplayArea =
    when {
        isWidthAtLeastExpanded ->
            if (isHeightAtLeastMedium) {
                AppLog.d(TAG, "width expanded, height medium")
                ScreenDisplayArea.TWO_COLUMNS
            } else {
                AppLog.d(TAG, "width expanded, height less than medium")
                ScreenDisplayArea.SINGLE_COLUMN
            }
        isWidthAtLeastMedium -> {
            AppLog.d(TAG, "width medium")
            ScreenDisplayArea.TWO_COLUMNS
        }
        else -> {
            AppLog.d(TAG, "width compact")
            ScreenDisplayArea.SINGLE_COLUMN
        }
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
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    return remember(windowSizeClass) {
        val res =
            resolveScreenDisplayArea(
                isWidthAtLeastExpanded =
                    windowSizeClass.isWidthAtLeastBreakpoint(Dimens.WIDTH_BREAKPOINT_EXPANDED),
                isHeightAtLeastMedium =
                    windowSizeClass.isHeightAtLeastBreakpoint(Dimens.HEIGHT_BREAKPOINT_MEDIUM),
                isWidthAtLeastMedium =
                    windowSizeClass.isWidthAtLeastBreakpoint(Dimens.WIDTH_BREAKPOINT_MEDIUM),
            )
        AppLog.d(TAG, "res=$res")
        res
    }
}
