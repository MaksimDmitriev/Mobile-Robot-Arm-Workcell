// ui/view/main/RoboPilot.kt
package sg.maksim.robot.workcell.ui.view.main

import android.annotation.SuppressLint
import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.nav.AppNavHost
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel

@SuppressLint("ContextCastToActivity")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun RoboPilot(vm: RoboPilotViewModel) {
    val ui by vm.ui.collectAsState()

    val activity = LocalContext.current as Activity
    val wsc = calculateWindowSizeClass(activity)
    val isTablet = wsc.widthSizeClass >= WindowWidthSizeClass.Medium

    var route by remember { mutableStateOf(NavRoutes.STATUS) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun toast(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    if (!isTablet) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Robot Arm · Operator Console") },
                    actions = {
                        FilledTonalButton(
                            onClick = { toast("EMERGENCY STOP (dummy)") },
                            colors =
                                ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                        ) { Text("E-STOP") }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = route == NavRoutes.STATUS,
                        onClick = { route = NavRoutes.STATUS },
                        icon = { Icon(Icons.Default.Info, null) },
                        label = { Text("Status") },
                    )
                    NavigationBarItem(
                        selected = route == NavRoutes.CONTROL,
                        onClick = { route = NavRoutes.CONTROL },
                        icon = { Icon(Icons.Default.SportsEsports, null) },
                        label = { Text("Control") },
                    )
                    NavigationBarItem(
                        selected = route == NavRoutes.TASKS,
                        onClick = { route = NavRoutes.TASKS },
                        icon = { Icon(Icons.Default.Checklist, null) },
                        label = { Text("Tasks") },
                    )
                    NavigationBarItem(
                        selected = route == NavRoutes.CAMERA,
                        onClick = { route = NavRoutes.CAMERA },
                        icon = { Icon(Icons.Default.PhotoCamera, null) },
                        label = { Text("Camera") },
                    )
                }
            },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
                AppNavHost(route = route, ui = ui, vm = vm, onToast = ::toast)
            }
        }
    } else {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(
                header = {
                    Column(Modifier.padding(12.dp)) {
                        Text("RoboPilot", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { toast("EMERGENCY STOP (dummy)") },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        ) { Text("E-STOP") }
                    }
                },
            ) {
                NavigationRailItem(
                    selected = route == NavRoutes.STATUS,
                    onClick = { route = NavRoutes.STATUS },
                    icon = { Icon(Icons.Default.Info, null) },
                    label = { Text("Status") },
                )
                NavigationRailItem(
                    selected = route == NavRoutes.CONTROL,
                    onClick = { route = NavRoutes.CONTROL },
                    icon = { Icon(Icons.Default.SportsEsports, null) },
                    label = { Text("Control") },
                )
                NavigationRailItem(
                    selected = route == NavRoutes.TASKS,
                    onClick = { route = NavRoutes.TASKS },
                    icon = { Icon(Icons.Default.Checklist, null) },
                    label = { Text("Tasks") },
                )
                NavigationRailItem(
                    selected = route == NavRoutes.CAMERA,
                    onClick = { route = NavRoutes.CAMERA },
                    icon = { Icon(Icons.Default.PhotoCamera, null) },
                    label = { Text("Camera") },
                )
            }

            VerticalDivider()

            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { inner ->
                Box(Modifier.padding(inner).fillMaxSize()) {
                    AppNavHost(route = route, ui = ui, vm = vm, onToast = ::toast)
                }
            }
        }
    }
}
