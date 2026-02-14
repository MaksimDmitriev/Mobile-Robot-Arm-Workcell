package sg.maksim.robot.workcell.ui.view.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.nav.AppNavHost
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.nav.ScreenDisplayArea
import sg.maksim.robot.workcell.nav.rememberScreenDisplayArea
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel
import sg.maksim.robot.workcell.ui.view.main.components.EmergencyStopFab
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsContent
import java.util.Locale

private const val TWO_COLUMNS_MAIN_CONTENT_WEIGHT = 0.54f
private const val TWO_COLUMNS_SETTINGS_WEIGHT = 0.46f

@Composable
fun RoboPilot() {
    val snackbarHostState = remember { mutableStateOf(SnackbarHostState()) }
    val route = rememberSaveable { mutableStateOf(NavRoutes.MANUAL_CONTROL) }
    val displayArea = rememberScreenDisplayArea()

    // If we switch into a two-column layout, Settings becomes a side panel (not a route).
    LaunchedEffect(displayArea) {
        if (displayArea == ScreenDisplayArea.TWO_COLUMNS && route.value == NavRoutes.SETTINGS) {
            route.value = NavRoutes.MANUAL_CONTROL
        }
    }

    when (displayArea) {
        ScreenDisplayArea.SINGLE_COLUMN ->
            RoboPilotScreenSingleColumn(
                route = route,
                snackbarHostState = snackbarHostState,
            )

        ScreenDisplayArea.TWO_COLUMNS ->
            RoboPilotScreenTwoColumns(
                route = route,
                snackbarHostState = snackbarHostState,
            )
    }
}

@Composable
fun RoboPilotScreenSingleColumn(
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
            RoboPilotScreenBottomBar(
                route = route,
                items = navItemsFor(ScreenDisplayArea.SINGLE_COLUMN),
            )
        },
    ) { inner ->
        Box(
            Modifier
                .padding(inner)
                .padding(Dimens.paddingMedium)
                .fillMaxSize(),
        ) {
            AppNavHost(route = route.value)
        }
    }
}

@Composable
private fun RoboPilotScreenBottomBar(
    route: MutableState<NavRoutes>,
    items: List<NavItem>,
) {
    NavigationBar {
        items.forEach { item ->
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
fun RoboPilotScreenTwoColumns(
    route: MutableState<NavRoutes>,
    snackbarHostState: MutableState<SnackbarHostState>,
) {
    val viewModel: RoboPilotViewModel = daggerViewModel()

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
        RoboPilotScreenTwoColumnsContent(inner, route)
    }
}

@Composable
private fun RoboPilotScreenTwoColumnsContent(
    inner: PaddingValues,
    route: MutableState<NavRoutes>,
) {
    Row(
        modifier =
            Modifier
                .padding(inner)
                .fillMaxSize(),
    ) {
        // Left: RoboPilot rail + settings panel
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
                            stringResource(R.string.robo_pilot_rail_header),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                },
            ) {
                NavigationRailContent(
                    route = route,
                    items = navItemsFor(ScreenDisplayArea.TWO_COLUMNS),
                )
            }

            VerticalDivider()

            Box(
                modifier =
                    Modifier
                        .padding(Dimens.paddingMedium)
                        .fillMaxSize(),
            ) {
                SettingsContent()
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
            AppNavHost(route = route.value)
        }
    }
}

@Composable
private fun getStopLabel(): String = stringResource(R.string.emergency_stop_button_label).uppercase(Locale.getDefault())

@Composable
private fun NavigationRailContent(
    route: MutableState<NavRoutes>,
    items: List<NavItem>,
) {
    items.forEach { item ->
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
