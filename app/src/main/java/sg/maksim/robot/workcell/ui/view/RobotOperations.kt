package sg.maksim.robot.workcell.ui.view

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.data.RobotApiException
import sg.maksim.robot.workcell.util.CrashReporter.globalCoroutineExceptionHandler
import java.io.IOException

/** Serializes robot requests and owns their connection status and transient errors. */
internal class RobotOperations(private val scope: CoroutineScope) {
    private val robotUiState = MutableStateFlow<RobotUiState>(RobotUiState.Disconnected)
    val state: StateFlow<RobotUiState> = robotUiState.asStateFlow()

    private val errorMessages = RobotMessages()
    val messages: StateFlow<List<RobotMessage>> = errorMessages.messages

    fun dismissMessage(id: Long) {
        errorMessages.dismiss(id)
    }

    fun reportError(exception: IOException) {
        errorMessages.add(exception)
    }

    fun run(
        newState: RobotUiState.Active,
        operation: suspend () -> Unit,
    ) {
        val currentState = robotUiState.value
        val canRun =
            when (currentState) {
                is RobotUiState.Disconnected -> newState is RobotUiState.Connecting
                is RobotUiState.Connected -> true
                else -> false
            }
        if (!canRun || !robotUiState.compareAndSet(currentState, newState)) return
        scope.launch(globalCoroutineExceptionHandler) {
            // A connection attempt needs fresh readback even if the previous endpoint was connected.
            var resultingState = if (newState == RobotUiState.Connecting) RobotUiState.Disconnected else currentState
            try {
                operation()
                resultingState = RobotUiState.Connected
            } catch (exception: IllegalArgumentException) {
                errorMessages.add(exception)
            } catch (exception: RobotApiException) {
                errorMessages.add(exception)
            } catch (exception: IOException) {
                resultingState = RobotUiState.Disconnected
                errorMessages.add(exception)
            } finally {
                robotUiState.value = resultingState
            }
        }
    }
}
