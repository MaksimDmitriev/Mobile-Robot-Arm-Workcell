package sg.maksim.robot.workcell.ui.view.main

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
import sg.maksim.robot.workcell.nav.NavRoutes

data class NavItem(
    val route: NavRoutes,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

val navItems =
    listOf(
        NavItem(NavRoutes.CONTROL, "Control", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
        NavItem(NavRoutes.STATUS, "Status", Icons.Filled.Speed, Icons.Outlined.Speed),
        NavItem(NavRoutes.CAMERA, "Camera", Icons.Filled.Videocam, Icons.Outlined.Videocam),
        NavItem(NavRoutes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
    )
