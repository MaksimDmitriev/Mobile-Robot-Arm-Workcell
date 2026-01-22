package sg.maksim.robot.workcell.ui.view.main

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.nav.AppNavHost
import sg.maksim.robot.workcell.nav.NavRoutes

/**
 * Based on
 * https://developer.android.com/develop/ui/compose/layouts/adaptive/use-window-size-classes
 */
private const val MEDIUM_SCREEN_MIN_WIDTH = 600
private const val TAG = "RoboPilot"

@Composable
fun RoboPilot() {
    val snackbarHostState = remember { mutableStateOf(SnackbarHostState()) }
    val route = remember { mutableStateOf(NavRoutes.STATUS) }

    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    if (windowSizeClass.isWidthAtLeastBreakpoint(MEDIUM_SCREEN_MIN_WIDTH)) {
        RoboPilotScreenLarge(
            route = route,
            snackbarHostState = snackbarHostState,
        )
    } else {
        RoboPilotScreenCompact(
            route = route,
            snackbarHostState = snackbarHostState,
        )
    }
}

@Composable
fun RoboPilotScreenCompact(
    route: MutableState<NavRoutes>,
    snackbarHostState: MutableState<SnackbarHostState>,
) {
    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("Robotic Arm Operator Console") },
                actions = {
                    FilledTonalButton(
                        onClick = {
                            Log.d(TAG, "EMERGENCY STOP pressed (dummy)")
                        },
                        colors =
                            ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                    ) { Text("E-STOP") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState.value) },
        bottomBar = {
            RoboPilotScreenCompactBottomBar(route)
        },
    ) { inner ->
        Box(
            Modifier
                .padding(inner)
                .fillMaxSize(),
        ) {
            AppNavHost(route = route.value)
        }
    }
}

@Composable
private fun RoboPilotScreenCompactBottomBar(route: MutableState<NavRoutes>) {
    NavigationBar {
        navItems.forEach { item ->
            val selected = route.value == item.route
            NavigationBarItem(
                selected = selected,
                onClick = { route.value = item.route },
                icon = {
                    Icon(
                        if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                    )
                },
                label = { Text(item.label) },
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        }
    }
}

@Composable
fun RoboPilotScreenLarge(
    route: MutableState<NavRoutes>,
    snackbarHostState: MutableState<SnackbarHostState>,
) {
    Row(Modifier.fillMaxSize()) {
        NavigationRail(
            header = {
                Column(Modifier.padding(12.dp)) {
                    Text("RoboPilot", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            Log.d(TAG, "EMERGENCY STOP pressed (dummy)")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) { Text("E-STOP") }
                }
            },
        ) {
            navItems.forEach { item ->
                val selected = route.value == item.route
                NavigationRailItem(
                    selected = selected,
                    onClick = { route.value = item.route },
                    icon = {
                        Icon(
                            if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                        )
                    },
                    label = { Text(item.label) },
                )
            }
        }

        VerticalDivider()

        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState.value) }) { inner ->
            Box(
                Modifier
                    .padding(inner)
                    .fillMaxSize(),
            ) {
                AppNavHost(route = route.value)
            }
        }
    }
}
