package sg.maksim.robot.workcell.ui.view

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sg.maksim.robot.workcell.data.RobotApiException
import sg.maksim.robot.workcell.data.RobotControlLostException
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("MagicNumber")
class RobotOperationsTest {
    @Test
    fun `successful check resets failures and two consecutive failures disconnect`() =
        runTest {
            var checks = 0
            val operations =
                operations {
                    when (++checks) {
                        1, 3 -> throw IOException("Robot is unreachable")
                        4 -> throw RobotApiException("Robot returned invalid state")
                        else -> Unit
                    }
                }
            operations.setForeground(true)
            connect(operations)

            advanceTimeBy(5_000)
            assertEquals(0, checks)
            runCurrent()
            assertEquals(1, checks)
            assertEquals(RobotUiState.Connected, operations.state.value)

            tick(10_000)
            assertEquals(3, checks)
            assertEquals(RobotUiState.Connected, operations.state.value)

            tick(5_000)
            assertEquals(RobotUiState.Disconnected, operations.state.value)
            tick(10_000)
            assertEquals(4, checks)
        }

    @Test
    fun `control lost on the first heartbeat disconnects immediately`() =
        runTest {
            val operations = operations { throw RobotControlLostException() }
            operations.setForeground(true)
            connect(operations)
            assertEquals(RobotUiState.Connected, operations.state.value)

            tick(5_000)

            assertEquals(RobotUiState.Disconnected, operations.state.value)
        }

    @Test
    fun `timeouts count as failures and checks start five seconds apart`() =
        runTest {
            val checkTimes = mutableListOf<Long>()
            val operations =
                operations {
                    checkTimes.add(testScheduler.currentTime)
                    awaitCancellation()
                }
            operations.setForeground(true)
            connect(operations)

            tick(11_999)
            assertEquals(listOf(5_000L, 10_000L), checkTimes)
            assertEquals(RobotUiState.Connected, operations.state.value)

            tick(1)
            assertEquals(RobotUiState.Disconnected, operations.state.value)
        }

    @Test
    fun `starting any active operation cancels the check and restarts the interval afterward`() =
        runTest {
            val activeStates =
                listOf(RobotUiState.Connecting, RobotUiState.ExecutingManualCommand, RobotUiState.ExecutingAutoCommand)
            var checks = 0
            var cancellations = 0
            val operations =
                operations {
                    checks++
                    try {
                        awaitCancellation()
                    } finally {
                        cancellations++
                    }
                }
            operations.setForeground(true)
            connect(operations)

            activeStates.forEachIndexed { index, activeState ->
                tick(5_000)
                assertEquals(index + 1, checks)
                val finishOperation = CompletableDeferred<Unit>()
                operations.run(activeState) { finishOperation.await() }

                tick(10_000)
                assertEquals(index + 1, cancellations)
                assertEquals(index + 1, checks)
                assertEquals(activeState, operations.state.value)

                finishOperation.complete(Unit)
                runCurrent()
                assertEquals(RobotUiState.Connected, operations.state.value)
                assertEquals(index + 1, checks)
            }
        }

    @Test
    fun `backgrounding cancels an in-flight check and foregrounding checks immediately`() =
        runTest {
            var checks = 0
            var cancelled = false
            val operations =
                operations {
                    when (++checks) {
                        1, 3 -> throw IOException("Robot is unreachable")
                        2 ->
                            try {
                                awaitCancellation()
                            } finally {
                                cancelled = true
                            }
                        else -> Unit
                    }
                }
            connect(operations)
            tick(10_000)
            assertEquals(0, checks)

            operations.setForeground(true)
            runCurrent()
            assertEquals(1, checks)
            tick(5_000)
            operations.setForeground(false)
            tick(10_000)
            assertTrue(cancelled)
            assertEquals(2, checks)

            operations.setForeground(true)
            runCurrent()
            assertEquals(3, checks)
            assertEquals(RobotUiState.Connected, operations.state.value)
        }

    private fun TestScope.operations(check: suspend () -> Unit) =
        RobotOperations(
            backgroundScope,
            check,
            testScheduler.timeSource,
        )

    private fun TestScope.connect(operations: RobotOperations) {
        operations.run(RobotUiState.Connecting) {}
        runCurrent()
    }

    private fun TestScope.tick(milliseconds: Long) {
        advanceTimeBy(milliseconds)
        runCurrent()
    }
}
