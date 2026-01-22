package sg.maksim.robot.workcell.ui.view.main

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.ui.graphics.vector.ImageVector
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.nav.NavRoutes

data class NavItem(
    val route: NavRoutes,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

val navItems =
    listOf(
        NavItem(NavRoutes.CONTROL, R.string.nav_control, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
        NavItem(NavRoutes.STATUS, R.string.nav_status, Icons.Filled.Speed, Icons.Outlined.Speed),
        NavItem(NavRoutes.CAMERA, R.string.nav_camera, Icons.Filled.Videocam, Icons.Outlined.Videocam),
        NavItem(NavRoutes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
    )
