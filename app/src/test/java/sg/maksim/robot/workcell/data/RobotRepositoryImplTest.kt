package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import java.io.IOException

@Suppress("MagicNumber")
class RobotRepositoryImplTest {
    private val jointDataSource = mock(RobotJointDataSource::class.java)

    @Test
    fun `observeRobotState emits empty state by default`() =
        runBlocking {
            val repo = RobotRepositoryImpl(FakeRobotModeDataSource(), FakeConnectionPreferences(), jointDataSource)

            val robotState = repo.observeRobotState().first()

            assertEquals(RobotState.EMPTY, robotState)
        }

    @Test
    fun `setMode delegates to mode data source`() =
        runBlocking {
            val modeDataSource = FakeRobotModeDataSource(initial = OperationMode.MANUAL)
            val repo = RobotRepositoryImpl(modeDataSource, FakeConnectionPreferences(), jointDataSource)

            repo.setMode(OperationMode.AUTO)
            assertEquals(OperationMode.AUTO, modeDataSource.mode.first())
        }

    @Test
    fun `emergencyStop sets manual mode`() =
        runBlocking {
            val modeDataSource = FakeRobotModeDataSource(initial = OperationMode.AUTO)
            val repo = RobotRepositoryImpl(modeDataSource, FakeConnectionPreferences(), jointDataSource)

            repo.emergencyStop()
            assertEquals(OperationMode.MANUAL, modeDataSource.mode.first())
        }

    @Test
    fun `setConnectionSettings delegates to connection preferences`() =
        runBlocking {
            val connectionPreferences = FakeConnectionPreferences()
            val repo = RobotRepositoryImpl(FakeRobotModeDataSource(), connectionPreferences, jointDataSource)
            val updated = RobotConnectionSettings(ipAddress = "10.0.0.2", port = 31000)

            repo.setConnectionSettings(updated)

            assertEquals(updated, connectionPreferences.connection.first())
        }

    @Test
    fun `setJointAngle sends configured joint and refreshes readings`() =
        runBlocking {
            val settings = RobotConnectionSettings(ipAddress = "10.0.0.8", port = 8000)
            val repo =
                RobotRepositoryImpl(
                    FakeRobotModeDataSource(),
                    FakeConnectionPreferences(settings),
                    jointDataSource,
                )
            val angles = mapOf("J6" to 12.51f, "J1" to 90f)
            `when`(jointDataSource.setJointAngle(settings, "J6", 12.5f)).thenReturn(angles)

            repo.setJointAngle("J6", 12.5f)

            verify(jointDataSource).setJointAngle(settings, "J6", 12.5f)
            assertEquals(angles, repo.observeRobotState().first().jointAnglesDegrees)
        }

    @Test
    fun `invalid targets never reach robot`() {
        val repo = RobotRepositoryImpl(FakeRobotModeDataSource(), FakeConnectionPreferences(), jointDataSource)
        for (degrees in listOf(-90.01f, 90.01f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.setJointAngle("J6", degrees) } }
        }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repo.setJointAngle("J2", 0f) } }
        verifyNoInteractions(jointDataSource)
    }

    @Test
    fun `failed command clears stale readings and propagates error`() {
        val settings = RobotConnectionSettings.DEFAULT
        val repo = RobotRepositoryImpl(FakeRobotModeDataSource(), FakeConnectionPreferences(), jointDataSource)
        runBlocking {
            `when`(jointDataSource.setJointAngle(settings, "J6", 0f)).thenReturn(mapOf("J6" to 0f))
            repo.setJointAngle("J6", 0f)
            `when`(jointDataSource.setJointAngle(settings, "J6", 1f)).thenAnswer { throw IOException("offline") }
        }
        assertThrows(IOException::class.java) { runBlocking { repo.setJointAngle("J6", 1f) } }
        runBlocking { assertEquals(RobotState.EMPTY, repo.observeRobotState().first()) }
    }

    @Test
    fun `connect reads robot state without moving joints`() =
        runBlocking {
            val settings = RobotConnectionSettings("10.0.0.8", 8000)
            val repo =
                RobotRepositoryImpl(
                    FakeRobotModeDataSource(),
                    FakeConnectionPreferences(settings),
                    jointDataSource,
                )
            val angles = mapOf("J6" to 12.5f)
            `when`(jointDataSource.readJointAngles(settings)).thenReturn(angles)

            repo.connect()

            verify(jointDataSource).readJointAngles(settings)
            assertEquals(angles, repo.observeRobotState().first().jointAnglesDegrees)
        }

    @Test
    fun `failed reconnect clears previous readings`() {
        val repo = RobotRepositoryImpl(FakeRobotModeDataSource(), FakeConnectionPreferences(), jointDataSource)
        runBlocking {
            `when`(jointDataSource.readJointAngles(RobotConnectionSettings.DEFAULT)).thenReturn(mapOf("J6" to 0f))
            repo.connect()
            `when`(jointDataSource.readJointAngles(RobotConnectionSettings.DEFAULT))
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
            val repo = RobotRepositoryImpl(FakeRobotModeDataSource(), FakeConnectionPreferences(), jointDataSource)
            `when`(jointDataSource.setEndEffectorPosition(settings, target)).thenReturn(mapOf("J6" to 12.5f))
            repo.setEndEffectorPosition(target)
            assertEquals(mapOf("J6" to 12.5f), repo.observeRobotState().first().jointAnglesDegrees)
        }

    private class FakeRobotModeDataSource(
        initial: OperationMode = OperationMode.AUTO,
    ) : RobotModeDataSource {
        private val state = MutableStateFlow(initial)

        override val mode: Flow<OperationMode> = state

        override suspend fun setMode(mode: OperationMode) {
            state.value = mode
        }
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
