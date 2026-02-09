package sg.maksim.robot.workcell.ui.view.main

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.ui.graphics.vector.ImageVector
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.nav.ScreenDisplayArea

data class NavItem(
    val route: NavRoutes,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val manualControlNavItem =
    NavItem(
        route = NavRoutes.MANUAL_CONTROL,
        labelRes = R.string.operation_mode_manual_label,
        selectedIcon = Icons.Filled.Build,
        unselectedIcon = Icons.Outlined.Build,
    )

private val autoControlNavItem =
    NavItem(
        route = NavRoutes.AUTO_CONTROL,
        labelRes = R.string.operation_mode_auto_label,
        selectedIcon = Icons.Filled.SmartToy,
        unselectedIcon = Icons.Outlined.SmartToy,
    )

private val settingsNavItem =
    NavItem(
        route = NavRoutes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    )

fun navItemsFor(displayArea: ScreenDisplayArea): List<NavItem> =
    when (displayArea) {
        ScreenDisplayArea.SINGLE_COLUMN -> listOf(manualControlNavItem, autoControlNavItem, settingsNavItem)
        ScreenDisplayArea.TWO_COLUMNS -> listOf(manualControlNavItem, autoControlNavItem)
    }
