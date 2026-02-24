package sg.maksim.robot.workcell.util

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

private val globalCoroutineExceptionHandler =
    CoroutineExceptionHandler { _, throwable ->
        AppLog.e(message = "Coroutine exception", tr = throwable)
    }

fun ViewModel.safeLaunch(
    context: CoroutineContext = EmptyCoroutineContext,
    block: suspend CoroutineScope.() -> Unit,
) {
    viewModelScope.launch(context + globalCoroutineExceptionHandler) {
        block()
    }
}
