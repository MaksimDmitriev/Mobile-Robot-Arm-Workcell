package sg.maksim.robot.workcell.ui.view.main.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import sg.maksim.robot.workcell.ui.view.RobotMessage

@Composable
internal fun RobotSnackbarEffect(
    messages: StateFlow<List<RobotMessage>>,
    snackbarHostState: SnackbarHostState,
    onDismissed: (Long) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val dismissMessage by rememberUpdatedState(onDismissed)
    LaunchedEffect(lifecycleOwner, messages, snackbarHostState) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            messages.map { it.firstOrNull() }.distinctUntilChanged().filterNotNull().collect { error ->
                snackbarHostState.showSnackbar(error.message, withDismissAction = true)
                dismissMessage(error.id)
            }
        }
    }
}
