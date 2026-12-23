package sg.maksim.robot.workcell.ui.view

import androidx.annotation.MainThread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import sg.maksim.robot.workcell.data.RobotApiException
import sg.maksim.robot.workcell.data.RobotControlLostException
import sg.maksim.robot.workcell.util.CrashReporter.globalCoroutineExceptionHandler
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** Serializes robot requests and owns their connection status and transient errors. */
internal class RobotOperations(
    private val scope: CoroutineScope,
    private val checkConnection: suspend () -> Unit,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private val robotUiState = MutableStateFlow<RobotUiState>(RobotUiState.Disconnected)
    val state: StateFlow<RobotUiState> = robotUiState.asStateFlow()

    private val errorMessages = RobotMessages()
    val messages: StateFlow<List<RobotMessage>> = errorMessages.messages

    private var isForeground = false
    private var heartbeat: Job? = null

    @MainThread
    fun setForeground(foreground: Boolean) {
        if (isForeground == foreground) return
        isForeground = foreground
        if (foreground) {
            startHeartbeat(initialDelay = Duration.ZERO)
        } else {
            stopHeartbeat()
        }
    }

    fun dismissMessage(id: Long) {
        errorMessages.dismiss(id)
    }

    fun reportError(exception: IOException) {
        errorMessages.add(exception)
    }

    @MainThread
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
        stopHeartbeat()
        scope.launch(globalCoroutineExceptionHandler) {
            // A connection attempt needs fresh readback even if the previous endpoint was connected.
            var resultingState = if (newState == RobotUiState.Connecting) RobotUiState.Disconnected else currentState
            try {
                operation()
                resultingState = RobotUiState.Connected
            } catch (exception: IllegalArgumentException) {
                errorMessages.add(exception)
            } catch (exception: RobotControlLostException) {
                resultingState = RobotUiState.Disconnected
                errorMessages.add(exception)
            } catch (exception: RobotApiException) {
                errorMessages.add(exception)
            } catch (exception: IOException) {
                resultingState = RobotUiState.Disconnected
                errorMessages.add(exception)
            } finally {
                robotUiState.value = resultingState
                if (isActive) startHeartbeat(initialDelay = HEARTBEAT_INTERVAL)
            }
        }
    }

    private fun startHeartbeat(initialDelay: Duration) {
        if (!isForeground || robotUiState.value != RobotUiState.Connected) return
        heartbeat =
            scope.launch(globalCoroutineExceptionHandler) {
                var failures = 0
                var nextDelay = initialDelay
                while (failures < HEARTBEAT_FAILURE_LIMIT) {
                    delay(nextDelay)
                    val checkStarted = timeSource.markNow()
                    val reachable =
                        try {
                            probeConnection()
                        } catch (exception: RobotControlLostException) {
                            ensureActive()
                            robotUiState.value = RobotUiState.Disconnected
                            errorMessages.add(exception)
                            return@launch
                        }
                    ensureActive()
                    failures = if (reachable) 0 else failures + 1
                    nextDelay = HEARTBEAT_INTERVAL - checkStarted.elapsedNow()
                }
                robotUiState.value = RobotUiState.Disconnected
            }
    }

    private fun stopHeartbeat() {
        heartbeat?.cancel()
        heartbeat = null
    }

    private suspend fun probeConnection(): Boolean =
        try {
            withTimeoutOrNull(HEARTBEAT_TIMEOUT) { checkConnection() } != null
        } catch (exception: RobotControlLostException) {
            throw exception
        } catch (_: IOException) {
            false
        }
}

private val HEARTBEAT_INTERVAL = 5.seconds
private val HEARTBEAT_TIMEOUT = 2.seconds
private const val HEARTBEAT_FAILURE_LIMIT = 2
