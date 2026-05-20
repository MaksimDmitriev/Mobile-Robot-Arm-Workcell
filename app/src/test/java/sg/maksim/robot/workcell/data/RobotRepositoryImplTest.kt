package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotJoint
import sg.maksim.robot.workcell.domain.model.RobotState

private const val POSITIVE_STEP_DEGREES = 10
private const val NEGATIVE_STEP_DEGREES = -10

class RobotRepositoryImplTest {
    @Test
    fun `observeRobotState emits empty state by default`() =
        runBlocking {
            val repo =
                RobotRepositoryImpl(
                    FakeRobotModeDataSource(),
                    FakeConnectionPreferences(),
                    FakeRobotCommandDataSource(),
                )

            val robotState = repo.observeRobotState().first()

            assertEquals(RobotState.EMPTY, robotState)
        }

    @Test
    fun `observeTaskPresets emits empty list by default`() =
        runBlocking {
            val repo =
                RobotRepositoryImpl(
                    FakeRobotModeDataSource(),
                    FakeConnectionPreferences(),
                    FakeRobotCommandDataSource(),
                )

            val presets = repo.observeTaskPresets().first()

            assertTrue(presets.isEmpty())
        }

    @Test
    fun `setMode delegates to mode data source`() =
        runBlocking {
            val modeDataSource = FakeRobotModeDataSource(initial = OperationMode.MANUAL)
            val repo =
                RobotRepositoryImpl(
                    modeDataSource,
                    FakeConnectionPreferences(),
                    FakeRobotCommandDataSource(),
                )

            repo.setMode(OperationMode.AUTO)
            assertEquals(OperationMode.AUTO, modeDataSource.mode.first())
        }

    @Test
    fun `emergencyStop sets manual mode`() =
        runBlocking {
            val modeDataSource = FakeRobotModeDataSource(initial = OperationMode.AUTO)
            val repo =
                RobotRepositoryImpl(
                    modeDataSource,
                    FakeConnectionPreferences(),
                    FakeRobotCommandDataSource(),
                )

            repo.emergencyStop()
            assertEquals(OperationMode.MANUAL, modeDataSource.mode.first())
        }

    @Test
    fun `setConnectionSettings delegates to connection preferences`() =
        runBlocking {
            val connectionPreferences = FakeConnectionPreferences()
            val repo =
                RobotRepositoryImpl(
                    FakeRobotModeDataSource(),
                    connectionPreferences,
                    FakeRobotCommandDataSource(),
                )
            val updated = RobotConnectionSettings(ipAddress = "10.0.0.2", port = 31000)

            repo.setConnectionSettings(updated)

            assertEquals(updated, connectionPreferences.connection.first())
        }

    @Test
    fun `stepJoint formats positive manual command`() =
        runBlocking {
            val commandDataSource = FakeRobotCommandDataSource()
            val repo =
                RobotRepositoryImpl(
                    FakeRobotModeDataSource(),
                    FakeConnectionPreferences(
                        initial = RobotConnectionSettings(ipAddress = "192.168.0.10", port = 5000),
                    ),
                    commandDataSource,
                )

            repo.stepJoint(RobotJoint.BASE, POSITIVE_STEP_DEGREES)

            assertEquals(
                CommandRequest(host = "192.168.0.10", port = 5000, command = "BASE:+10"),
                commandDataSource.lastRequest,
            )
        }

    @Test
    fun `stepJoint formats negative manual command`() =
        runBlocking {
            val commandDataSource = FakeRobotCommandDataSource()
            val repo =
                RobotRepositoryImpl(
                    FakeRobotModeDataSource(),
                    FakeConnectionPreferences(
                        initial = RobotConnectionSettings(ipAddress = "10.0.0.2", port = 29999),
                    ),
                    commandDataSource,
                )

            repo.stepJoint(RobotJoint.SHOULDER, NEGATIVE_STEP_DEGREES)

            assertEquals(
                CommandRequest(host = "10.0.0.2", port = 29999, command = "SHOULDER:-10"),
                commandDataSource.lastRequest,
            )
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

    private class FakeRobotCommandDataSource : RobotCommandDataSource {
        var lastRequest: CommandRequest? = null

        override suspend fun sendRobotCommand(
            host: String,
            port: Int,
            command: String,
        ): String {
            lastRequest = CommandRequest(host = host, port = port, command = command)
            return "Sent: $command"
        }
    }

    private data class CommandRequest(
        val host: String,
        val port: Int,
        val command: String,
    )
}
