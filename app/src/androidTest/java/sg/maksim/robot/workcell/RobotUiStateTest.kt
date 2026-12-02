package sg.maksim.robot.workcell

import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import sg.maksim.robot.workcell.data.AppRepositoryImpl
import sg.maksim.robot.workcell.data.ConnectionPreferences
import sg.maksim.robot.workcell.data.DashboardPreferences
import sg.maksim.robot.workcell.data.RobotApiException
import sg.maksim.robot.workcell.data.RobotCommandRejectedException
import sg.maksim.robot.workcell.data.RobotControlRepositoryImpl
import sg.maksim.robot.workcell.data.RobotJointDataSource
import sg.maksim.robot.workcell.data.RobotModeDataSourceImpl
import sg.maksim.robot.workcell.domain.model.AutoMilestone
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.AutoRunStatus
import sg.maksim.robot.workcell.domain.model.DashboardSettings
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.validation.DefaultConnectionSettingsValidator
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.ui.view.RobotOperations
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import sg.maksim.robot.workcell.util.EventContract
import sg.maksim.robot.workcell.util.MobileEventRecorder
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.milliseconds

class RobotUiStateTest {
    private val store = ViewModelStore()
    private val source = SuspendedJointDataSource()

    @Test
    fun screenAndButtonActionsRecordMobileEvents() {
        val events = mutableListOf<Pair<String, Map<String, String?>>>()
        val model = createModel { name, params -> events += name to params }

        onMain {
            model.onScreenStarted(NavRoutes.MANUAL_CONTROL)
            model.onNavigationPressed(NavRoutes.AUTO_CONTROL)
            model.onScreenStopped(NavRoutes.MANUAL_CONTROL)
            model.onScreenStarted(NavRoutes.AUTO_CONTROL)
            model.onNavigationPressed(NavRoutes.MANUAL_CONTROL)
            model.onNavigationPressed(NavRoutes.SETTINGS)
            model.onConnectPressed()
        }

        assertEquals(
            listOf(
                EventContract.EVENT_SCREEN_START to mapOf("screen" to "Manual"),
                EventContract.EVENT_AUTO_PRESSED to emptyMap(),
                EventContract.EVENT_SCREEN_STOP to mapOf("screen" to "Manual"),
                EventContract.EVENT_SCREEN_START to mapOf("screen" to "Auto"),
                EventContract.EVENT_MANUAL_PRESSED to emptyMap(),
                EventContract.EVENT_SETTINGS_PRESSED to emptyMap(),
                EventContract.EVENT_CONNECT_PRESSED to emptyMap(),
            ),
            events,
        )
    }

    @Test
    fun disconnectedManualCommandsAreIgnoredButManualRetryEnablesThem() =
        runBlocking<Unit> {
            val model = createModel()
            awaitState(model, RobotUiState.Connecting)
            source.awaitRequest()
            source.result.completeExceptionally(IOException("offline"))
            awaitState(model, RobotUiState.Disconnected)

            onMain {
                model.setJointAngles(mapOf(JOINT_ID to 0f))
                model.stepJoint(JOINT_ID, JointDirection.INCREASE)
                model.setEndEffectorPosition(POSITION)
            }
            assertEquals(listOf("connect"), source.requests.toList())
            assertEquals(RobotUiState.Disconnected, model.ui.value.robot.robotUiState)

            source.prepareNextRequest()
            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            source.awaitRequest()
            source.result.complete(ROBOT_STATE)
            awaitState(model, RobotUiState.Connected)

            source.prepareNextRequest()
            onMain { model.setJointAngles(mapOf(JOINT_ID to 0f)) }
            source.awaitRequest()
            assertEquals(listOf("connect", "connect", "command"), source.requests.toList())
            source.result.complete(ROBOT_STATE)
            awaitSettled(model)
        }

    @Test
    fun autoExecutionBlocksOtherOperationsUntilCompletion() =
        runBlocking<Unit> {
            val operations = RobotOperations(this, checkConnection = { error("Unexpected heartbeat") })
            operations.run(RobotUiState.Connecting) {}
            withTimeout(TIMEOUT_MILLIS.milliseconds) { operations.state.first { it == RobotUiState.Connected } }

            val completion = CompletableDeferred<Unit>()
            val requests = mutableListOf<String>()
            operations.run(RobotUiState.ExecutingAutoCommand) { completion.await() }
            operations.run(RobotUiState.ExecutingManualCommand) { requests += "manual" }
            operations.run(RobotUiState.Connecting) { requests += "connect" }
            assertEquals(RobotUiState.ExecutingAutoCommand, operations.state.value)
            assertEquals(emptyList<String>(), requests)

            completion.complete(Unit)
            withTimeout(TIMEOUT_MILLIS.milliseconds) { operations.state.first { it == RobotUiState.Connected } }
            operations.run(RobotUiState.ExecutingManualCommand) { requests += "manual" }
            withTimeout(TIMEOUT_MILLIS.milliseconds) { operations.state.first { it == RobotUiState.Connected } }
            assertEquals(listOf("manual"), requests)
        }

    @Test
    fun heldJointWaitsForReadbackAndFinishesTheInFlightStepOnRelease() =
        runBlocking<Unit> {
            val model = createModel()
            source.awaitRequest()
            source.result.complete(ROBOT_STATE)
            awaitState(model, RobotUiState.Connected)

            var held = true
            source.prepareNextRequest()
            onMain { model.holdJointStep(JOINT_ID, JointDirection.INCREASE) { held } }
            source.awaitRequest()
            awaitState(model, RobotUiState.ExecutingManualCommand)
            onMain { model.stepJoint(JOINT_ID, JointDirection.DECREASE) }
            assertEquals(listOf("connect", "step"), source.requests.toList())

            val firstStep = source.result
            source.prepareNextRequest()
            firstStep.complete(ROBOT_STATE)
            source.awaitRequest()
            assertEquals(listOf("connect", "step", "step"), source.requests.toList())

            onMain { held = false }
            assertFalse(source.result.isCompleted)
            source.result.complete(ROBOT_STATE)
            awaitState(model, RobotUiState.Connected)
            assertEquals(listOf("connect", "step", "step"), source.requests.toList())
            assertEquals(3L, model.ui.value.robot.readings.readbackRevision)
        }

    @Test
    fun heldJointStopsOnLimitEvenWhileStillPressed() =
        runBlocking<Unit> {
            val model = createModel()
            source.awaitRequest()
            source.result.complete(ROBOT_STATE)
            awaitState(model, RobotUiState.Connected)

            source.prepareNextRequest()
            onMain { model.holdJointStep(JOINT_ID, JointDirection.INCREASE) { true } }
            source.awaitRequest()
            awaitState(model, RobotUiState.ExecutingManualCommand)
            source.result.completeExceptionally(RobotCommandRejectedException("Joint angle limit reached"))

            assertEquals("Joint angle limit reached", awaitMessage(model))
            awaitState(model, RobotUiState.Connected)
            assertEquals(listOf("connect", "step"), source.requests.toList())
        }

    @Test
    fun autoResetCommandsHomeAndClearsTheStoppedRunAfterReadback() =
        runBlocking<Unit> {
            val model = stopAutoRun()
            onMain { model.resetAuto() }
            source.awaitRequest()
            awaitState(model, RobotUiState.ExecutingAutoCommand)

            onMain { model.resetAuto() }
            assertEquals(STOPPED_RUN, model.autoRun.value)
            assertEquals(listOf("connect", "connect", "command"), source.requests.toList())
            assertEquals(HOME_ANGLES, source.requestedAngles)

            val homeReadback = ROBOT_STATE.copy(jointAnglesDegrees = HOME_ANGLES)
            source.result.complete(homeReadback)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
            assertEquals(null, model.autoRun.value)
            assertEquals(homeReadback.copy(readbackRevision = 3), model.ui.value.robot.readings)
        }

    @Test
    fun rejectedAutoResetKeepsTheStoppedRunAvailableForRetry() =
        runBlocking<Unit> {
            val model = stopAutoRun()
            onMain { model.resetAuto() }
            source.awaitRequest()
            awaitState(model, RobotUiState.ExecutingAutoCommand)
            source.result.completeExceptionally(RobotCommandRejectedException("Controller rejected Home"))

            assertEquals("Controller rejected Home", awaitMessage(model))
            assertEquals(RobotUiState.Connected, awaitSettled(model))
            assertEquals(STOPPED_RUN, model.autoRun.value)

            source.prepareNextRequest()
            onMain { model.resetAuto() }
            source.awaitRequest()
            assertEquals(HOME_ANGLES, source.requestedAngles)
        }

    @After
    fun clearViewModels() {
        onMain { store.clear() }
    }

    @Test
    fun connectingAndCommandExecutionExcludeOverlappingRequests() =
        runBlocking {
            val model = createModel()
            assertEquals(RobotUiState.Connecting, awaitState(model, RobotUiState.Connecting))
            source.awaitRequest()
            onMain {
                model.setConnectionSettings(CONFIGURED_CONNECTION)
                model.setJointAngles(mapOf(JOINT_ID to 0f))
            }
            assertEquals(listOf("connect"), source.requests)
            source.result.complete(ROBOT_STATE)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
            assertEquals(READINGS, model.ui.value.robot.readings.jointAnglesDegrees)
            assertEquals(RobotConnectionSettings.DEFAULT, model.ui.value.app.connectionSettings)

            source.prepareNextRequest()
            onMain { model.setJointAngles(mapOf(JOINT_ID to 0f)) }
            assertEquals(RobotUiState.ExecutingManualCommand, awaitState(model, RobotUiState.ExecutingManualCommand))
            source.awaitRequest()
            onMain {
                model.setConnectionSettings(RobotConnectionSettings.DEFAULT)
                model.setJointAngles(mapOf(JOINT_ID to 0f))
            }
            assertEquals(listOf("connect", "command"), source.requests)
            source.result.complete(ROBOT_STATE)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun positionCommandExcludesOtherMovementsWhileActive() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.setEndEffectorPosition(EndEffectorPosition(0f, 6f, 18f)) }
            awaitState(model, RobotUiState.ExecutingManualCommand)
            source.awaitRequest()
            onMain {
                model.setJointAngles(mapOf(JOINT_ID to 0f))
                model.setEndEffectorPosition(EndEffectorPosition(1f, 6f, 18f))
            }
            assertEquals(listOf("connect", "position"), source.requests)
            source.result.complete(ROBOT_STATE)
            awaitSettled(model)
        }

    @Test
    fun startupTransportFailureDisconnectsAndRetryReconnects() =
        runBlocking {
            val model = createModel()
            awaitState(model, RobotUiState.Connecting)
            source.awaitRequest()
            source.result.completeExceptionally(IOException("offline"))
            assertEquals(RobotUiState.Disconnected, awaitSettled(model))
            assertEquals(RobotState.EMPTY, model.ui.value.robot.readings)
            assertEquals("offline", awaitMessage(model))

            source.prepareNextRequest()
            onMain { model.setConnectionSettings(CONFIGURED_CONNECTION) }
            assertEquals(RobotUiState.Connecting, awaitState(model, RobotUiState.Connecting))
            source.awaitRequest()
            assertEquals(listOf(RobotConnectionSettings.DEFAULT, CONFIGURED_CONNECTION), source.connectionSettings)
            source.result.complete(ROBOT_STATE)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun failedReconnectReplacesConnectedStateWithDisconnected() =
        runBlocking {
            val model = connectModel()

            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            assertEquals(RobotUiState.Connecting, awaitState(model, RobotUiState.Connecting))
            source.awaitRequest()
            source.result.completeExceptionally(IOException("offline"))
            assertEquals(RobotUiState.Disconnected, awaitSettled(model))
        }

    @Test
    fun cancellationReleasesConnectionStateAndAllowsReconnection() =
        runBlocking {
            val model = createModel()
            source.awaitRequest()
            assertEquals(RobotUiState.Connecting, awaitState(model, RobotUiState.Connecting))
            source.result.cancel()
            val robotUiState = awaitSettled(model)
            assertEquals(RobotUiState.Disconnected, robotUiState)

            source.prepareNextRequest()
            onMain { model.setConnectionSettings(RobotConnectionSettings.DEFAULT) }
            awaitState(model, RobotUiState.Connecting)
            source.awaitRequest()
            source.result.complete(ROBOT_STATE)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun invalidCommandPreservesConnectedStatus() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.setJointAngles(emptyMap()) }
            awaitMessage(model)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun invalidCommandProducesTransientMessage() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.setJointAngles(emptyMap()) }
            assertEquals("At least one joint angle is required", awaitMessage(model))
        }

    @Test
    fun invalidCommandNeverCallsRobot() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.setJointAngles(emptyMap()) }
            awaitMessage(model)
            assertEquals(listOf("connect"), source.requests.toList())
        }

    @Test
    fun serverRejectionKeepsRobotConnected() =
        runBlocking<Unit> {
            val model = connectModel()
            source.prepareNextRequest()
            onMain { model.setJointAngles(mapOf(JOINT_ID to 0f)) }
            source.awaitRequest()
            source.result.completeExceptionally(RobotApiException("Controller is busy"))
            awaitMessage(model)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun serverErrorsProduceTransientMessages() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.setJointAngles(mapOf(JOINT_ID to 0f)) }
            source.awaitRequest()
            source.result.completeExceptionally(RobotApiException("Controller is busy"))
            assertEquals("Controller is busy", awaitMessage(model))
        }

    @Test
    fun transportFailureProducesTransientMessage() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.setJointAngles(mapOf(JOINT_ID to 0f)) }
            source.awaitRequest()
            source.result.completeExceptionally(IOException("offline"))
            assertEquals("offline", awaitMessage(model))
        }

    @Test
    fun dismissingMessageConsumesIt() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.setJointAngles(emptyMap()) }
            awaitMessage(model)
            val id = model.messages.value.first().id
            onMain { model.dismissMessage(id) }
            assertEquals(emptyList<sg.maksim.robot.workcell.ui.view.RobotMessage>(), model.messages.value)
        }

    @Test
    fun repeatedErrorsHaveDifferentIds() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.setJointAngles(emptyMap()) }
            awaitMessage(model)
            awaitSettled(model)
            val firstId = model.messages.value.first().id
            onMain { model.setJointAngles(emptyMap()) }
            withTimeout(TIMEOUT_MILLIS.milliseconds) { model.messages.first { it.size == 2 } }
            assertEquals(false, firstId == model.messages.value.last().id)
        }

    @Test
    fun cancellationPreservesExistingConnection() =
        runBlocking<Unit> {
            val model = connectModel()
            source.prepareNextRequest()
            onMain { model.setJointAngles(mapOf(JOINT_ID to 0f)) }
            source.awaitRequest()
            source.result.cancel()
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun cancellationDoesNotProduceErrorMessage() =
        runBlocking<Unit> {
            val model = connectModel()
            source.prepareNextRequest()
            onMain { model.setJointAngles(mapOf(JOINT_ID to 0f)) }
            source.awaitRequest()
            source.result.cancel()
            awaitSettled(model)
            assertEquals(emptyList<sg.maksim.robot.workcell.ui.view.RobotMessage>(), model.messages.value)
        }

    @Test
    fun connectPublishesReportedEndEffectorPosition() =
        runBlocking<Unit> {
            val model = connectModel()
            assertEquals(POSITION, model.ui.value.robot.readings.endEffectorPosition)
        }

    @Test
    fun startupReadsSavedEndpointAndPublishesAnglesAndPositionTogether() =
        runBlocking<Unit> {
            val model = createModel(initialSettings = CONFIGURED_CONNECTION)
            awaitState(model, RobotUiState.Connecting)
            source.awaitRequest()
            assertEquals(CONFIGURED_CONNECTION, source.connectionSettings.single())
            source.result.complete(ROBOT_STATE)
            awaitState(model, RobotUiState.Connected)
            assertEquals(ROBOT_STATE.copy(readbackRevision = 1), model.ui.value.robot.readings)
            assertEquals(listOf("connect"), source.requests.toList())
        }

    @Test
    fun limitErrorKeepsRobotConnected() =
        runBlocking<Unit> {
            val model = connectModel()
            source.prepareNextRequest()
            onMain { model.stepJoint(JOINT_ID, JointDirection.INCREASE) }
            source.awaitRequest()
            source.result.completeExceptionally(RobotCommandRejectedException("Joint angle limit reached"))
            awaitMessage(model)
            assertEquals(RobotUiState.Connected, awaitSettled(model))
        }

    @Test
    fun limitErrorProducesSnackbarMessage() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.stepJoint(JOINT_ID, JointDirection.INCREASE) }
            source.awaitRequest()
            source.result.completeExceptionally(RobotCommandRejectedException("Joint angle limit reached"))
            assertEquals("Joint angle limit reached", awaitMessage(model))
        }

    @Test
    fun limitErrorPreservesReportedState() =
        runBlocking<Unit> {
            val model = connectModel()
            val previous = model.ui.value.robot.readings
            source.prepareNextRequest()
            onMain { model.stepJoint(JOINT_ID, JointDirection.INCREASE) }
            source.awaitRequest()
            source.result.completeExceptionally(RobotCommandRejectedException("Joint angle limit reached"))
            awaitMessage(model)
            awaitSettled(model)
            assertEquals(previous, model.ui.value.robot.readings)
        }

    @Test
    fun activeStepExcludesOtherMovements() =
        runBlocking<Unit> {
            val model = connectModel()
            onMain { model.stepJoint(JOINT_ID, JointDirection.INCREASE) }
            source.awaitRequest()
            onMain {
                model.stepJoint(JOINT_ID, JointDirection.DECREASE)
                model.setJointAngles(mapOf(JOINT_ID to 0f))
                model.setEndEffectorPosition(POSITION)
            }
            assertEquals(listOf("connect", "step"), source.requests.toList())
            source.result.complete(ROBOT_STATE)
            awaitSettled(model)
        }

    @Test
    fun connectionSettingsAreSharedAcrossRepositories() =
        runBlocking<Unit> {
            val model = connectModel()
            val settings = CONFIGURED_CONNECTION
            onMain { model.setConnectionSettings(settings) }
            awaitState(model, RobotUiState.Connecting)
            source.awaitRequest()

            assertEquals(listOf(RobotConnectionSettings.DEFAULT, settings), source.connectionSettings)
            source.result.complete(ROBOT_STATE)
            awaitSettled(model)
            assertEquals(settings, model.ui.value.app.connectionSettings)
        }

    private suspend fun connectModel(): WorkcellViewModel {
        val model = createModel()
        awaitState(model, RobotUiState.Connecting)
        source.awaitRequest()
        source.result.complete(ROBOT_STATE)
        awaitSettled(model)
        source.prepareNextRequest()
        return model
    }

    private suspend fun stopAutoRun(): WorkcellViewModel {
        val model = connectModel()
        source.autoRun = STOPPED_RUN
        onMain { model.startAuto() }
        source.awaitRequest()
        awaitState(model, RobotUiState.ExecutingAutoCommand)
        source.result.complete(ROBOT_STATE)
        awaitState(model, RobotUiState.Connected)
        source.prepareNextRequest()
        return model
    }

    private suspend fun awaitMessage(model: WorkcellViewModel): String =
        withTimeout(TIMEOUT_MILLIS.milliseconds) { model.messages.first { it.isNotEmpty() }.first().message }

    private fun createModel(
        initialSettings: RobotConnectionSettings = RobotConnectionSettings.DEFAULT,
        mobileEventRecorder: MobileEventRecorder = MobileEventRecorder { _, _ -> },
    ): WorkcellViewModel {
        lateinit var model: WorkcellViewModel
        onMain {
            val preferences =
                object : ConnectionPreferences {
                    override val connection = MutableStateFlow(initialSettings)

                    override suspend fun setConnection(settings: RobotConnectionSettings) {
                        connection.value = settings
                    }
                }
            val dashboardPreferences =
                object : DashboardPreferences {
                    override val dashboard = MutableStateFlow(DashboardSettings.DEFAULT)

                    override suspend fun setDashboard(settings: DashboardSettings) {
                        dashboard.value = settings
                    }
                }
            val modeDataSource = RobotModeDataSourceImpl()
            model =
                WorkcellViewModel(
                    AppRepositoryImpl(modeDataSource, preferences, dashboardPreferences),
                    RobotControlRepositoryImpl(preferences, source),
                    DefaultConnectionSettingsValidator(),
                    mobileEventRecorder,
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
        val connectionSettings = CopyOnWriteArrayList<RobotConnectionSettings>()
        var autoRun: AutoRun? = null
        var requestedAngles: Map<String, Float>? = null
        var result = CompletableDeferred<RobotState>()
        private var started = CompletableDeferred<Unit>()

        override suspend fun startAuto(settings: RobotConnectionSettings): AutoRun = autoRun ?: error("Unexpected Auto start")

        override suspend fun readAuto(settings: RobotConnectionSettings): AutoRun = error("Unexpected Auto status request")

        override suspend fun stopAuto(
            settings: RobotConnectionSettings,
            runId: String,
        ) = error("Unexpected Auto stop")

        override suspend fun readRobotState(settings: RobotConnectionSettings): RobotState {
            connectionSettings += settings
            return respond("connect")
        }

        override suspend fun stepJoint(
            settings: RobotConnectionSettings,
            jointId: String,
            direction: JointDirection,
        ): RobotState = respond("step")

        override suspend fun setJointAngles(
            settings: RobotConnectionSettings,
            angles: Map<String, Float>,
        ): RobotState {
            requestedAngles = angles
            return respond("command")
        }

        override suspend fun setEndEffectorPosition(
            settings: RobotConnectionSettings,
            position: EndEffectorPosition,
        ): RobotState = respond("position")

        fun prepareNextRequest() {
            result = CompletableDeferred()
            started = CompletableDeferred()
        }

        suspend fun awaitRequest() {
            withTimeout(TIMEOUT_MILLIS.milliseconds) { started.await() }
        }

        private suspend fun respond(request: String): RobotState {
            requests += request
            started.complete(Unit)
            return result.await()
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5000L
        const val JOINT_ID = "J6"
        val CONFIGURED_CONNECTION = RobotConnectionSettings("10.0.0.8", 8123)
        val READINGS = mapOf(JOINT_ID to 0f)
        val POSITION = EndEffectorPosition(0f, 6f, 18f)
        val ROBOT_STATE = RobotState(jointAnglesDegrees = READINGS, endEffectorPosition = POSITION)
        val STOPPED_RUN = AutoRun("run", AutoRunStatus.Stopped, AutoMilestone.PlacedAt3)
        val HOME_ANGLES = mapOf("J1" to 32f, "J3" to -14.76f, "J4" to 86.4f, "J5" to 2.61f, "J6" to -1.8f)
    }
}
