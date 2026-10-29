package sg.maksim.robot.workcell

import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.data.ConnectionPreferences
import sg.maksim.robot.workcell.data.RobotJointDataSource
import sg.maksim.robot.workcell.data.RobotModeDataSourceImpl
import sg.maksim.robot.workcell.data.RobotRepositoryImpl
import sg.maksim.robot.workcell.domain.model.CrashReport
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.validation.DefaultConnectionSettingsValidator
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.milliseconds

class RobotUiStateTest {
    private val store = ViewModelStore()
    private val source = SuspendedJointDataSource()

    @After
    fun clearViewModels() {
        onMain { store.clear() }
    }

    @Test
    fun connectingAndCommandExecutionExcludeOverlappingRequests() =
        runBlocking {
            val model = createModel()
            assertEquals(RobotUiState.Disconnected, model.ui.value.robot.robotUiState)
            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            assertEquals(RobotUiState.Connecting, awaitState(model, RobotUiState.Connecting))
            source.awaitRequest()
            onMain { model.setJointAngle(JOINT_ID, 0f) }
            assertEquals(listOf("connect"), source.requests)
            source.result.complete(READINGS)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
            assertEquals(READINGS, model.ui.value.robot.jointAnglesDegrees)
            assertEquals(RobotConnectionSettings.DEFAULT, model.ui.value.app.connectionSettings)

            source.prepareNextRequest()
            onMain { model.setJointAngle(JOINT_ID, 0f) }
            assertEquals(RobotUiState.ExecutingCommand, awaitState(model, RobotUiState.ExecutingCommand))
            source.awaitRequest()
            onMain {
                model.setConnectionSettings(RobotConnectionSettings.DEFAULT)
                model.setJointAngle(JOINT_ID, 0f)
            }
            assertEquals(listOf("connect", "command"), source.requests)
            source.result.complete(READINGS)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun positionCommandExcludesOtherMovementsWhileActive() =
        runBlocking<Unit> {
            val model = createModel()
            onMain { model.setEndEffectorPosition(EndEffectorPosition(0f, 6f, 18f)) }
            awaitState(model, RobotUiState.ExecutingCommand)
            source.awaitRequest()
            onMain {
                model.setJointAngle(JOINT_ID, 0f)
                model.setEndEffectorPosition(EndEffectorPosition(1f, 6f, 18f))
            }
            assertEquals(listOf("position"), source.requests)
            source.result.complete(READINGS)
            awaitSettled(model)
        }

    @Test
    fun failureReportsErrorAndRetryClearsPreviousError() =
        runBlocking {
            val model = createModel()
            assertEquals(RobotUiState.Disconnected, model.ui.value.robot.robotUiState)
            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            awaitState(model, RobotUiState.Connecting)
            source.awaitRequest()
            source.result.completeExceptionally(IOException("offline"))
            assertEquals(RobotUiState.Error("offline"), awaitSettled(model))

            source.prepareNextRequest()
            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            assertEquals(RobotUiState.Connecting, awaitState(model, RobotUiState.Connecting))
            source.awaitRequest()
            source.result.complete(READINGS)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun failedReconnectReplacesConnectedStateWithError() =
        runBlocking {
            val model = createModel()
            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            awaitState(model, RobotUiState.Connecting)
            source.awaitRequest()
            source.result.complete(READINGS)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
            assertEquals(READINGS, model.ui.value.robot.jointAnglesDegrees)
            assertEquals(RobotConnectionSettings.DEFAULT, model.ui.value.app.connectionSettings)

            source.prepareNextRequest()
            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            assertEquals(RobotUiState.Connecting, awaitState(model, RobotUiState.Connecting))
            source.awaitRequest()
            source.result.completeExceptionally(IOException("offline"))
            assertEquals(RobotUiState.Error("offline"), awaitSettled(model))
        }

    @Test
    fun cancellationReleasesCommandStateAndAllowsReconnection() =
        runBlocking {
            val model = createModel()
            onMain { model.setJointAngle(JOINT_ID, 0f) }
            awaitState(model, RobotUiState.ExecutingCommand)
            source.awaitRequest()
            assertEquals(RobotUiState.ExecutingCommand, awaitState(model, RobotUiState.ExecutingCommand))
            source.result.cancel()
            val robotUiState = awaitSettled(model)
            assertEquals(RobotUiState.Disconnected, robotUiState)

            source.prepareNextRequest()
            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            awaitState(model, RobotUiState.Connecting)
            source.awaitRequest()
            source.result.complete(READINGS)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    private fun createModel(): WorkcellViewModel {
        lateinit var model: WorkcellViewModel
        onMain {
            val preferences =
                object : ConnectionPreferences {
                    override val connection = MutableStateFlow(RobotConnectionSettings.DEFAULT)

                    override suspend fun setConnection(settings: RobotConnectionSettings) {
                        connection.value = settings
                    }
                }
            val crashes =
                object : CrashReportRepository {
                    override fun observePendingCrashReports(): Flow<List<CrashReport>> = flowOf(emptyList())

                    override suspend fun reportPendingCrashReports() = Unit
                }
            model =
                WorkcellViewModel(
                    RobotRepositoryImpl(RobotModeDataSourceImpl(), preferences, source),
                    crashes,
                    DefaultConnectionSettingsValidator(),
                )
            store.put("robot", model)
        }
        return model
    }

    private suspend fun awaitSettled(model: WorkcellViewModel): RobotUiState =
        withTimeout(TIMEOUT_MILLIS.milliseconds) {
            model.ui.map { it.robot.robotUiState }.first { it !is RobotUiState.Active }
        }

    private suspend fun awaitState(
        model: WorkcellViewModel,
        expected: RobotUiState,
    ): RobotUiState =
        withTimeout(TIMEOUT_MILLIS.milliseconds) {
            model.ui.map { it.robot.robotUiState }.first { it == expected }
        }

    private fun onMain(action: () -> Unit) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(action)
    }

    private class SuspendedJointDataSource : RobotJointDataSource {
        val requests = CopyOnWriteArrayList<String>()
        var result = CompletableDeferred<Map<String, Float>>()
        private var started = CompletableDeferred<Unit>()

        override suspend fun readJointAngles(settings: RobotConnectionSettings): Map<String, Float> = respond("connect")

        override suspend fun setJointAngle(
            settings: RobotConnectionSettings,
            jointId: String,
            degrees: Float,
        ): Map<String, Float> = respond("command")

        override suspend fun setEndEffectorPosition(
            settings: RobotConnectionSettings,
            position: EndEffectorPosition,
        ): Map<String, Float> = respond("position")

        fun prepareNextRequest() {
            result = CompletableDeferred()
            started = CompletableDeferred()
        }

        suspend fun awaitRequest() {
            withTimeout(TIMEOUT_MILLIS.milliseconds) { started.await() }
        }

        private suspend fun respond(request: String): Map<String, Float> {
            requests += request
            started.complete(Unit)
            return result.await()
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5000L
        const val JOINT_ID = "J6"
        val READINGS = mapOf(JOINT_ID to 0f)
    }
}
