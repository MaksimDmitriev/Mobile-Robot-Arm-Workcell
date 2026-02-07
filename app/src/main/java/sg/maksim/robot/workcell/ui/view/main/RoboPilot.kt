package sg.maksim.robot.workcell.ui.view.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.AppLog
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.TAG
import sg.maksim.robot.workcell.nav.AppNavHost
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel
import sg.maksim.robot.workcell.ui.view.main.components.EmergencyStopFab
import java.util.Locale

/**
 * Based on
 * https://developer.android.com/develop/ui/compose/layouts/adaptive/use-window-size-classes
 */
private const val MEDIUM_SCREEN_MIN_WIDTH = 600

@Composable
fun RoboPilot() {
    val snackbarHostState = remember { mutableStateOf(SnackbarHostState()) }
    val route = remember { mutableStateOf(NavRoutes.CONTROL) }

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
    val viewModel: RoboPilotViewModel = daggerViewModel()

    Scaffold(
        topBar = {
            Column {
                @OptIn(ExperimentalMaterial3Api::class)
                TopAppBar(
                    title = { Text(stringResource(R.string.robo_pilot_top_bar_title)) },
                )
                HorizontalDivider()
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState.value) },
        floatingActionButton = {
            val scope = rememberCoroutineScope()
            val haptics = LocalHapticFeedback.current
            val stopLabel = getStopLabel()
            val stopContentDescription =
                stringResource(R.string.emergency_stop_button_content_description)
            val snackbarMessage = stringResource(R.string.emergency_stop_triggered_snackbar)
            EmergencyStopFab(
                label = stopLabel,
                contentDescription = stopContentDescription,
                onClick = {
                    // "Industrial thud" feedback
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.emergencyStop()
                    scope.launch {
                        snackbarHostState.value.showSnackbar(snackbarMessage)
                    }
                },
            )
        },
        floatingActionButtonPosition = FabPosition.End,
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
                        contentDescription = stringResource(item.labelRes),
                    )
                },
                label = { Text(stringResource(item.labelRes)) },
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
    val viewModel: RoboPilotViewModel = daggerViewModel()

    Row(Modifier.fillMaxSize()) {
        NavigationRail(
            header = {
                Column(Modifier.padding(Dimens.paddingMedium)) {
                    Text(
                        stringResource(R.string.robo_pilot_rail_header),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            },
        ) {
            NavigationRailContent(route)
        }

        VerticalDivider()

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState.value) },
            floatingActionButton = {
                val scope = rememberCoroutineScope()
                val haptics = LocalHapticFeedback.current
                val stopLabel = getStopLabel()
                val stopContentDescription =
                    stringResource(R.string.emergency_stop_button_content_description)
                val snackbarMessage = stringResource(R.string.emergency_stop_triggered_snackbar)
                EmergencyStopFab(
                    label = stopLabel,
                    contentDescription = stopContentDescription,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.emergencyStop()
                        scope.launch {
                            snackbarHostState.value.showSnackbar(snackbarMessage)
                        }
                    },
                )
            },
            floatingActionButtonPosition = FabPosition.End,
        ) { inner ->
            AppLog.d(TAG, "inner paddings: $inner")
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

@Composable
private fun getStopLabel(): String = stringResource(R.string.emergency_stop_button_label).uppercase(Locale.getDefault())

@Composable
private fun NavigationRailContent(route: MutableState<NavRoutes>) {
    navItems.forEach { item ->
        val selected = route.value == item.route
        NavigationRailItem(
            selected = selected,
            onClick = { route.value = item.route },
            icon = {
                Icon(
                    if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = stringResource(item.labelRes),
                )
            },
            label = { Text(stringResource(item.labelRes)) },
            colors =
                NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
        )
    }
}
