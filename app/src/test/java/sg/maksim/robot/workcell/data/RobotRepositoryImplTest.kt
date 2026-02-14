package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sg.maksim.robot.workcell.data.preferences.ConnectionPreferences
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState

class RobotRepositoryImplTest {
    @Test
    fun observeRobotState_emitsEmptyStateByDefault() =
        runBlocking {
            val repo = RobotRepositoryImpl(FakeConnectionPreferences())

            val robotState = repo.observeRobotState().first()

            assertEquals(RobotState.EMPTY, robotState)
        }

    @Test
    fun observeTaskPresets_emitsEmptyListByDefault() =
        runBlocking {
            val repo = RobotRepositoryImpl(FakeConnectionPreferences())

            val presets = repo.observeTaskPresets().first()

            assertTrue(presets.isEmpty())
        }

    @Test
    fun observeMode_emitsManualByDefaultFromRobotState() =
        runBlocking {
            val repo = RobotRepositoryImpl(FakeConnectionPreferences())

            assertEquals(OperationMode.MANUAL, repo.observeMode().first())
        }

    @Test
    fun setMode_isBestEffortWithoutThrowing() =
        runBlocking {
            val repo = RobotRepositoryImpl(FakeConnectionPreferences())

            repo.setMode(OperationMode.AUTO)
            assertEquals(OperationMode.MANUAL, repo.observeMode().first())
        }

    @Test
    fun setConnectionSettings_delegatesToConnectionPreferences() =
        runBlocking {
            val connectionPreferences = FakeConnectionPreferences()
            val repo = RobotRepositoryImpl(connectionPreferences)
            val updated = RobotConnectionSettings(ipAddress = "10.0.0.2", port = 31000)

            repo.setConnectionSettings(updated)

            assertEquals(updated, connectionPreferences.connection.first())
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
