package sg.maksim.robot.workcell.ui.view.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.nav.AppNavHost
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.nav.ScreenDisplayArea
import sg.maksim.robot.workcell.nav.rememberScreenDisplayArea
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import sg.maksim.robot.workcell.ui.view.main.components.ConsoleHeader
import sg.maksim.robot.workcell.ui.view.main.components.EmergencyStopFab
import sg.maksim.robot.workcell.ui.view.main.components.RobotSnackbarEffect
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen
import java.util.Locale

private const val TWO_COLUMNS_MAIN_CONTENT_WEIGHT = 0.54f
private const val TWO_COLUMNS_SETTINGS_WEIGHT = 0.46f

@Composable
fun WorkcellApp() {
    val viewModel: WorkcellViewModel = daggerViewModel()
    val uiState by viewModel.ui.collectAsStateWithLifecycle()
    val robotUiState = uiState.robot.robotUiState
    val snackbarHostState = remember { SnackbarHostState() }
    RobotSnackbarEffect(viewModel.messages, snackbarHostState, viewModel::dismissMessage)
    var route by rememberSaveable { mutableStateOf(NavRoutes.MANUAL_CONTROL) }
    val displayArea = rememberScreenDisplayArea()
    val displayedRoute = if (robotUiState == RobotUiState.ExecutingAutoCommand) NavRoutes.AUTO_CONTROL else route

    // If we switch into a two-column layout, Settings becomes a side panel (not a route).
    LaunchedEffect(displayArea, route) {
        if (displayArea == ScreenDisplayArea.TWO_COLUMNS && route == NavRoutes.SETTINGS) {
            route = NavRoutes.MANUAL_CONTROL
        }
    }

    when (displayArea) {
        ScreenDisplayArea.SINGLE_COLUMN ->
            WorkcellScreenSingleColumn(
                route = displayedRoute,
                onRouteChange = { route = it },
                snackbarHostState = snackbarHostState,
                onEmergencyStop = viewModel::emergencyStop,
                robotUiState = robotUiState,
            )

        ScreenDisplayArea.TWO_COLUMNS ->
            WorkcellScreenTwoColumns(
                route = displayedRoute,
                onRouteChange = { route = it },
                snackbarHostState = snackbarHostState,
                onEmergencyStop = viewModel::emergencyStop,
                robotUiState = robotUiState,
            )
    }
}

@Composable
fun WorkcellScreenSingleColumn(
    route: NavRoutes,
    onRouteChange: (NavRoutes) -> Unit,
    snackbarHostState: SnackbarHostState,
    onEmergencyStop: () -> Unit,
    robotUiState: RobotUiState = RobotUiState.Disconnected,
) {
    Scaffold(
        topBar = { WorkcellTopBar(robotUiState) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (robotUiState == RobotUiState.ExecutingAutoCommand) {
                WorkcellEmergencyStop(onEmergencyStop, snackbarHostState)
            }
        },
        floatingActionButtonPosition = FabPosition.End,
        bottomBar = {
            WorkcellScreenBottomBar(
                route = route,
                onRouteChange = onRouteChange,
                items = navItemsFor(ScreenDisplayArea.SINGLE_COLUMN),
                robotUiState = robotUiState,
            )
        },
    ) { inner ->
        Box(
            Modifier
                .padding(inner)
                .padding(Dimens.paddingMedium)
                .fillMaxSize(),
        ) {
            AppNavHost(route = route)
        }
    }
}

@Composable
private fun WorkcellScreenBottomBar(
    route: NavRoutes,
    onRouteChange: (NavRoutes) -> Unit,
    items: List<NavItem>,
    robotUiState: RobotUiState,
) {
    NavigationBar {
        items.forEach { item ->
            val selected = route == item.route
            NavigationBarItem(
                selected = selected,
                enabled = robotUiState != RobotUiState.ExecutingAutoCommand || item.route == NavRoutes.AUTO_CONTROL,
                onClick = { onRouteChange(item.route) },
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
fun WorkcellScreenTwoColumns(
    route: NavRoutes,
    onRouteChange: (NavRoutes) -> Unit,
    snackbarHostState: SnackbarHostState,
    onEmergencyStop: () -> Unit,
    robotUiState: RobotUiState = RobotUiState.Disconnected,
) {
    Scaffold(
        topBar = { WorkcellTopBar(robotUiState) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (robotUiState == RobotUiState.ExecutingAutoCommand) {
                WorkcellEmergencyStop(onEmergencyStop, snackbarHostState)
            }
        },
        floatingActionButtonPosition = FabPosition.End,
    ) { inner ->
        WorkcellScreenTwoColumnsContent(inner, route, onRouteChange, robotUiState)
    }
}

@Composable
private fun WorkcellTopBar(robotUiState: RobotUiState) {
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Column(Modifier.windowInsetsPadding(insets)) {
        ConsoleHeader(robotUiState)
        HorizontalDivider()
    }
}

@Composable
private fun WorkcellScreenTwoColumnsContent(
    inner: PaddingValues,
    route: NavRoutes,
    onRouteChange: (NavRoutes) -> Unit,
    robotUiState: RobotUiState,
) {
    Row(
        modifier =
            Modifier
                .padding(inner)
                .fillMaxSize(),
    ) {
        // Left: Workcell rail + settings panel
        Row(
            modifier =
                Modifier
                    .weight(TWO_COLUMNS_SETTINGS_WEIGHT)
                    .fillMaxHeight(),
        ) {
            NavigationRail(
                header = {
                    Column(Modifier.padding(Dimens.paddingMedium)) {
                        Text(
                            stringResource(R.string.workcell_rail_header),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                },
            ) {
                NavigationRailContent(
                    route = route,
                    onRouteChange = onRouteChange,
                    items = navItemsFor(ScreenDisplayArea.TWO_COLUMNS),
                    robotUiState = robotUiState,
                )
            }

            VerticalDivider()

            Box(
                modifier =
                    Modifier
                        .padding(Dimens.paddingMedium)
                        .fillMaxSize(),
            ) {
                SettingsScreen(enabled = robotUiState != RobotUiState.ExecutingAutoCommand)
            }
        }

        VerticalDivider()

        // Right: main content
        Box(
            modifier =
                Modifier
                    .weight(TWO_COLUMNS_MAIN_CONTENT_WEIGHT)
                    .fillMaxHeight()
                    .padding(Dimens.paddingMedium),
        ) {
            AppNavHost(route = route)
        }
    }
}

@Composable
private fun WorkcellEmergencyStop(
    onEmergencyStop: () -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val snackbarMessage = stringResource(R.string.emergency_stop_unavailable_snackbar)
    EmergencyStopFab(
        label = stringResource(R.string.emergency_stop_button_label).uppercase(Locale.getDefault()),
        contentDescription = stringResource(R.string.emergency_stop_button_content_description),
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onEmergencyStop()
            scope.launch { snackbarHostState.showSnackbar(snackbarMessage) }
        },
    )
}

@Composable
private fun NavigationRailContent(
    route: NavRoutes,
    onRouteChange: (NavRoutes) -> Unit,
    items: List<NavItem>,
    robotUiState: RobotUiState,
) {
    items.forEach { item ->
        val selected = route == item.route
        NavigationRailItem(
            selected = selected,
            enabled = robotUiState != RobotUiState.ExecutingAutoCommand || item.route == NavRoutes.AUTO_CONTROL,
            onClick = { onRouteChange(item.route) },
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
