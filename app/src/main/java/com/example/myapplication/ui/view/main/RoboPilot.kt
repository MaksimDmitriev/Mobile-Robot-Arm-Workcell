// ui/view/main/RoboPilot.kt
package com.example.myapplication.ui.view.main

import android.annotation.SuppressLint
import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.myapplication.nav.AppNavHost
import com.example.myapplication.nav.NavRoutes
import com.example.myapplication.ui.view.RoboPilotViewModel
import kotlinx.coroutines.launch

@SuppressLint("ContextCastToActivity")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun RoboPilot() {
    val vm: RoboPilotViewModel = hiltViewModel()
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
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) { Text("E-STOP") }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = route == NavRoutes.STATUS,
                        onClick = { route = NavRoutes.STATUS },
                        icon = { Icon(Icons.Default.Info, null) },
                        label = { Text("Status") }
                    )
                    NavigationBarItem(
                        selected = route == NavRoutes.CONTROL,
                        onClick = { route = NavRoutes.CONTROL },
                        icon = { Icon(Icons.Default.SportsEsports, null) },
                        label = { Text("Control") }
                    )
                    NavigationBarItem(
                        selected = route == NavRoutes.TASKS,
                        onClick = { route = NavRoutes.TASKS },
                        icon = { Icon(Icons.Default.Checklist, null) },
                        label = { Text("Tasks") }
                    )
                    NavigationBarItem(
                        selected = route == NavRoutes.CAMERA,
                        onClick = { route = NavRoutes.CAMERA },
                        icon = { Icon(Icons.Default.PhotoCamera, null) },
                        label = { Text("Camera") }
                    )
                }
            }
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
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) { Text("E-STOP") }
                    }
                }
            ) {
                NavigationRailItem(
                    selected = route == NavRoutes.STATUS,
                    onClick = { route = NavRoutes.STATUS },
                    icon = { Icon(Icons.Default.Info, null) },
                    label = { Text("Status") }
                )
                NavigationRailItem(
                    selected = route == NavRoutes.CONTROL,
                    onClick = { route = NavRoutes.CONTROL },
                    icon = { Icon(Icons.Default.SportsEsports, null) },
                    label = { Text("Control") }
                )
                NavigationRailItem(
                    selected = route == NavRoutes.TASKS,
                    onClick = { route = NavRoutes.TASKS },
                    icon = { Icon(Icons.Default.Checklist, null) },
                    label = { Text("Tasks") }
                )
                NavigationRailItem(
                    selected = route == NavRoutes.CAMERA,
                    onClick = { route = NavRoutes.CAMERA },
                    icon = { Icon(Icons.Default.PhotoCamera, null) },
                    label = { Text("Camera") }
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
