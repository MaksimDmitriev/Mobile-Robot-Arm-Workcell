package sg.maksim.robot.workcell.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import sg.maksim.robot.workcell.domain.model.AutoMilestone
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.AutoRunStatus
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.JointJogAction
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import java.io.IOException

@Suppress("MagicNumber")
class RobotControlRepositoryImplTest {
    private val jointDataSource = mock(RobotJointDataSource::class.java)

    private val reportedPosition = EndEffectorPosition(-5.5f, 0f, 18.25f)

    private fun readings(angles: Map<String, Float>) =
        RobotState(
            jointAnglesDegrees = angles,
            endEffectorPosition = reportedPosition,
        )

    @Test
    fun `observeRobotState emits empty state by default`() =
        runBlocking {
            val repo = newRepository()

            val robotState = repo.observeRobotState().first()

            assertEquals(RobotState.EMPTY, robotState)
        }

    @Test
    fun `connection check verifies ownership without claiming again or changing published readings`() =
        runBlocking {
            val settings = RobotConnectionSettings(ipAddress = "10.0.0.8", port = 8000)
            val repo = RobotControlRepositoryImpl(FakeConnectionPreferences(settings), jointDataSource)
            `when`(jointDataSource.readRobotState(settings))
                .thenReturn(readings(mapOf("J6" to 12.5f)))
            `when`(jointDataSource.hasControl(settings)).thenReturn(true, false)
            repo.connect()
            val connectedReadings = repo.observeRobotState().first()

            repo.checkConnection()

            val failure = runCatching { repo.checkConnection() }.exceptionOrNull()
            assertEquals(RobotControlLostException::class.java, failure?.javaClass)
            verify(jointDataSource).claimControl(settings)
            verify(jointDataSource).readRobotState(settings)
            assertEquals(connectedReadings, repo.observeRobotState().first())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `jog renews while held then stops and reads the final state`() =
        runTest {
            val settings = RobotConnectionSettings.DEFAULT
            val readback = readings(mapOf("J6" to 22.5f))
            `when`(jointDataSource.readRobotState(settings)).thenReturn(readback)
            val repo = newRepository()
            val release = CompletableDeferred<Unit>()
            val job = launch { repo.jogJoint("J6", JointDirection.INCREASE, release) }

            advanceTimeBy(550)
            assertEquals(RobotState.EMPTY, repo.observeRobotState().first())
            release.complete(Unit)
            runCurrent()
            job.join()

            val calls = mockingDetails(jointDataSource).invocations.toList()
            val jogCalls = calls.filter { it.method.name == "updateJointJog" }
            assertEquals(
                listOf(JointJogAction.START, JointJogAction.KEEPALIVE, JointJogAction.KEEPALIVE, JointJogAction.STOP),
                jogCalls.map { it.arguments[3] },
            )
            assertEquals(1, jogCalls.map { it.arguments[2] }.distinct().size)
            assertEquals("readRobotState", calls.last().method.name)
            assertEquals(readback.copy(readbackRevision = 1), repo.observeRobotState().first())
        }

    @Test
    fun `auto polls to completion then publishes a fresh readback`() =
        runBlocking {
            val settings = RobotConnectionSettings.DEFAULT
            val started = AutoRun("123", AutoRunStatus.Running)
            val completed = started.copy(status = AutoRunStatus.Completed, milestone = AutoMilestone.PlacedAt4)
            val readback = readings(mapOf("J6" to -1.8f))
            `when`(jointDataSource.startAuto(settings)).thenReturn(started)
            `when`(jointDataSource.readAuto(settings)).thenReturn(completed)
            `when`(jointDataSource.readRobotState(settings)).thenReturn(readback)
            val repo = newRepository()
            val statuses = mutableListOf<AutoRun>()

            repo.runAuto { statuses.add(it) }

            assertEquals(listOf(started, completed), statuses)
            assertEquals(readback.copy(readbackRevision = 1), repo.observeRobotState().first())
        }

    @Test
    fun `failed auto publishes the failed step and surfaces the server error`() =
        runBlocking<Unit> {
            val settings = RobotConnectionSettings.DEFAULT
            val started = AutoRun("123", AutoRunStatus.Running)
            val failed = started.copy(status = AutoRunStatus.Failed, error = "Step 3 failed")
            `when`(jointDataSource.startAuto(settings)).thenReturn(started)
            `when`(jointDataSource.readAuto(settings)).thenReturn(failed)
            val repo = newRepository()
            val statuses = mutableListOf<AutoRun>()

            val result = runCatching { repo.runAuto { statuses.add(it) } }

            assertEquals(listOf(started, failed), statuses)
            assertEquals(failed.error, result.exceptionOrNull()?.message)
            verify(jointDataSource, never()).readRobotState(settings)
        }

    @Test
    fun `setJointAngles sends configured joints and refreshes readings`() =
        runBlocking {
            val settings = RobotConnectionSettings(ipAddress = "10.0.0.8", port = 8000)
            val repo =
                RobotControlRepositoryImpl(
                    FakeConnectionPreferences(settings),
                    jointDataSource,
                )
            val angles = mapOf("J6" to 12.51f, "J1" to 90f)
            `when`(jointDataSource.setJointAngles(settings, mapOf("J6" to 12.5f)))
                .thenReturn(readings(angles))

            repo.setJointAngles(mapOf("J6" to 12.5f))

            verify(jointDataSource).setJointAngles(settings, mapOf("J6" to 12.5f))
            assertEquals(angles, repo.observeRobotState().first().jointAnglesDegrees)
        }

    @Test
    fun `invalid targets never reach robot`() {
        val repo = newRepository()
        for (degrees in listOf(-90.01f, 90.01f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { repo.setJointAngles(mapOf("J6" to degrees)) }
            }
        }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.setJointAngles(mapOf("J2" to 0f)) } }
        verifyNoInteractions(jointDataSource)
    }

    @Test
    fun `failed command clears stale readings and propagates error`() {
        val settings = RobotConnectionSettings.DEFAULT
        val repo = newRepository()
        runBlocking {
            `when`(jointDataSource.setJointAngles(settings, mapOf("J6" to 0f)))
                .thenReturn(readings(mapOf("J6" to 0f)))
            repo.setJointAngles(mapOf("J6" to 0f))
            `when`(jointDataSource.setJointAngles(settings, mapOf("J6" to 1f)))
                .thenAnswer { throw IOException("offline") }
        }
        assertThrows(IOException::class.java) { runBlocking { repo.setJointAngles(mapOf("J6" to 1f)) } }
        runBlocking { assertEquals(RobotState.EMPTY, repo.observeRobotState().first()) }
    }

    @Test
    fun `connect reads robot state without moving joints`() =
        runBlocking {
            val settings = RobotConnectionSettings("10.0.0.8", 8000)
            val repo =
                RobotControlRepositoryImpl(
                    FakeConnectionPreferences(settings),
                    jointDataSource,
                )
            val angles = mapOf("J6" to 12.5f)
            `when`(jointDataSource.readRobotState(settings))
                .thenReturn(readings(angles))

            repo.connect()

            verify(jointDataSource).readRobotState(settings)
            assertEquals(angles, repo.observeRobotState().first().jointAnglesDegrees)
        }

    @Test
    fun `failed reconnect clears previous readings`() {
        val repo = newRepository()
        runBlocking {
            `when`(jointDataSource.readRobotState(RobotConnectionSettings.DEFAULT))
                .thenReturn(readings(mapOf("J6" to 0f)))
            repo.connect()
            `when`(jointDataSource.readRobotState(RobotConnectionSettings.DEFAULT))
                .thenAnswer { throw IOException("Connection refused") }
        }
        assertThrows(IOException::class.java) { runBlocking { repo.connect() } }
        runBlocking { assertEquals(RobotState.EMPTY, repo.observeRobotState().first()) }
    }

    @Test
    fun `position command updates actual joint readings`() =
        runBlocking {
            val settings = RobotConnectionSettings.DEFAULT
            val target = EndEffectorPosition(-5.5f, 0f, 18.25f)
            val repo = newRepository()
            `when`(jointDataSource.setEndEffectorPosition(settings, target))
                .thenReturn(readings(mapOf("J6" to 12.5f)))
            repo.setEndEffectorPosition(target)
            assertEquals(mapOf("J6" to 12.5f), repo.observeRobotState().first().jointAnglesDegrees)
        }

    @Test
    fun `identical successful reads advance revision`() =
        runBlocking {
            val repo = newRepository()
            `when`(jointDataSource.readRobotState(RobotConnectionSettings.DEFAULT))
                .thenReturn(readings(mapOf("J6" to 0f)))
            repo.connect()
            repo.connect()
            assertEquals(2L, repo.observeRobotState().first().readbackRevision)
        }

    @Test
    fun `command readback advances revision`() =
        runBlocking {
            val repo = newRepository()
            val angles = mapOf("J6" to 0f)
            `when`(jointDataSource.readRobotState(RobotConnectionSettings.DEFAULT))
                .thenReturn(readings(angles))
            `when`(jointDataSource.setJointAngles(RobotConnectionSettings.DEFAULT, angles))
                .thenReturn(readings(angles))
            repo.connect()
            repo.setJointAngles(angles)
            assertEquals(2L, repo.observeRobotState().first().readbackRevision)
        }

    @Test
    fun `failed reads do not consume a successful revision`() =
        runBlocking {
            val repo = newRepository()
            `when`(jointDataSource.readRobotState(RobotConnectionSettings.DEFAULT))
                .thenReturn(readings(mapOf("J6" to 0f)))
                .thenThrow(IOException("offline"))
                .thenReturn(readings(mapOf("J6" to 0f)))
            repo.connect()
            runCatching { repo.connect() }
            repo.connect()
            assertEquals(2L, repo.observeRobotState().first().readbackRevision)
        }

    @Test
    fun `connect reads reported end effector position`() =
        runBlocking {
            val repo = newRepository()
            `when`(jointDataSource.readRobotState(RobotConnectionSettings.DEFAULT))
                .thenReturn(readings(mapOf("J6" to 0f)))
            repo.connect()
            assertEquals(reportedPosition, repo.observeRobotState().first().endEffectorPosition)
        }

    @Test
    fun `joint command refreshes end effector position`() =
        runBlocking {
            val repo = newRepository()
            val angles = mapOf("J6" to 0f)
            `when`(jointDataSource.setJointAngles(RobotConnectionSettings.DEFAULT, angles))
                .thenReturn(readings(angles))
            repo.setJointAngles(angles)
            assertEquals(reportedPosition, repo.observeRobotState().first().endEffectorPosition)
        }

    @Test
    fun `position command publishes measured position instead of requested target`() =
        runBlocking {
            val repo = newRepository()
            val target = EndEffectorPosition(1f, 2f, 3f)
            `when`(jointDataSource.setEndEffectorPosition(RobotConnectionSettings.DEFAULT, target))
                .thenReturn(readings(mapOf("J6" to 0f)))
            repo.setEndEffectorPosition(target)
            assertEquals(reportedPosition, repo.observeRobotState().first().endEffectorPosition)
        }

    @Test
    fun `failed combined read does not publish partial state`() =
        runBlocking {
            val repo = newRepository()
            `when`(jointDataSource.readRobotState(RobotConnectionSettings.DEFAULT))
                .thenThrow(RobotApiException("FK unavailable"))
            runCatching { repo.connect() }
            assertEquals(RobotState.EMPTY, repo.observeRobotState().first())
        }

    @Test
    fun `step publishes complete readback with a new revision`() =
        runBlocking {
            val repo = newRepository()
            val state = readings(mapOf("J6" to 4.5f))
            `when`(jointDataSource.stepJoint(RobotConnectionSettings.DEFAULT, "J6", JointDirection.INCREASE))
                .thenReturn(state)
            repo.stepJoint("J6", JointDirection.INCREASE)
            assertEquals(state.copy(readbackRevision = 1), repo.observeRobotState().first())
        }

    @Test
    fun `step passes configured host joint and direction`() =
        runBlocking<Unit> {
            val settings = RobotConnectionSettings("10.0.0.8", 8000)
            val repo =
                RobotControlRepositoryImpl(
                    FakeConnectionPreferences(settings),
                    jointDataSource,
                )
            `when`(jointDataSource.stepJoint(settings, "J3", JointDirection.DECREASE))
                .thenReturn(readings(mapOf("J3" to 0f)))
            repo.stepJoint("J3", JointDirection.DECREASE)
            verify(jointDataSource).stepJoint(settings, "J3", JointDirection.DECREASE)
        }

    @Test
    fun `rejected step preserves all readings and revision`() =
        runBlocking {
            val repo = connectedRepository()
            val previous = repo.observeRobotState().first()
            `when`(jointDataSource.stepJoint(RobotConnectionSettings.DEFAULT, "J6", JointDirection.INCREASE))
                .thenThrow(RobotCommandRejectedException("Joint angle limit reached"))

            runCatching { repo.stepJoint("J6", JointDirection.INCREASE) }

            assertEquals(previous, repo.observeRobotState().first())
        }

    @Test
    fun `rejected angle command preserves all readings and revision`() =
        runBlocking {
            val repo = connectedRepository()
            val previous = repo.observeRobotState().first()
            val angles = mapOf("J6" to 0f)
            `when`(jointDataSource.setJointAngles(RobotConnectionSettings.DEFAULT, angles))
                .thenThrow(RobotCommandRejectedException("Invalid angle command"))

            runCatching { repo.setJointAngles(angles) }

            assertEquals(previous, repo.observeRobotState().first())
        }

    @Test
    fun `rejected position command preserves all readings and revision and propagates error`() =
        runBlocking {
            val repo = connectedRepository()
            val previous = repo.observeRobotState().first()
            val target = EndEffectorPosition(1000f, 0f, 0f)
            val error = RobotCommandRejectedException("End effector coordinate is unreachable")
            `when`(jointDataSource.setEndEffectorPosition(RobotConnectionSettings.DEFAULT, target))
                .thenThrow(error)

            val result = runCatching { repo.setEndEffectorPosition(target) }

            assertSame(error, result.exceptionOrNull())
            assertEquals(previous, repo.observeRobotState().first())
        }

    @Test
    fun `failed position command clears readings and propagates error`() =
        runBlocking {
            val repo = connectedRepository()
            val target = EndEffectorPosition(1f, 2f, 3f)
            val error = IOException("Connection lost")
            `when`(jointDataSource.setEndEffectorPosition(RobotConnectionSettings.DEFAULT, target))
                .thenThrow(error)

            val result = runCatching { repo.setEndEffectorPosition(target) }

            assertSame(error, result.exceptionOrNull())
            assertEquals(RobotState.EMPTY, repo.observeRobotState().first())
        }

    @Test
    fun `rejected step still propagates its error`() =
        runBlocking {
            val repo = connectedRepository()
            val error = RobotCommandRejectedException("Joint angle limit reached")
            `when`(jointDataSource.stepJoint(RobotConnectionSettings.DEFAULT, "J6", JointDirection.INCREASE))
                .thenThrow(error)

            val result = runCatching { repo.stepJoint("J6", JointDirection.INCREASE) }

            assertEquals(error, result.exceptionOrNull())
        }

    @Test
    fun `uncertain movement outcome still clears readings`() =
        runBlocking {
            val repo = connectedRepository()
            `when`(jointDataSource.stepJoint(RobotConnectionSettings.DEFAULT, "J6", JointDirection.INCREASE))
                .thenThrow(RobotApiException("Controller request timed out; movement may have been sent"))

            runCatching { repo.stepJoint("J6", JointDirection.INCREASE) }

            assertEquals(RobotState.EMPTY, repo.observeRobotState().first())
        }

    private fun newRepository() =
        RobotControlRepositoryImpl(
            FakeConnectionPreferences(),
            jointDataSource,
        )

    private suspend fun connectedRepository(): RobotControlRepositoryImpl {
        val repo = newRepository()
        val angles = mapOf("J1" to 0f, "J3" to 12.5f, "J4" to -45f, "J5" to 30f, "J6" to 90f)
        `when`(jointDataSource.readRobotState(RobotConnectionSettings.DEFAULT)).thenReturn(readings(angles))
        repo.connect()
        return repo
    }

    private class FakeConnectionPreferences(
        initial: RobotConnectionSettings = RobotConnectionSettings.DEFAULT,
    ) : ConnectionPreferences {
        private val state = MutableStateFlow(initial)

        override val connection: Flow<RobotConnectionSettings> = state

        override suspend fun setConnection(settings: RobotConnectionSettings) {
            state.value = settings
        }
    }
}
