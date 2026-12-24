package sg.maksim.robot.workcell

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.data.AppRepositoryImpl
import sg.maksim.robot.workcell.data.ConnectionPreferences
import sg.maksim.robot.workcell.data.DashboardPreferences
import sg.maksim.robot.workcell.data.RobotControlRepositoryImpl
import sg.maksim.robot.workcell.data.RobotModeDataSourceImpl
import sg.maksim.robot.workcell.data.RobotPairingStore
import sg.maksim.robot.workcell.domain.model.DashboardSettings
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.validation.DefaultConnectionSettingsValidator
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen
import sg.maksim.robot.workcell.util.MobileEventRecorder

/** Holds robot replies until each busy-state assertion has run. */
class SettingsConnectTest {
    @get:Rule val composeRule = createComposeRule()
    private val robot = TestRobotServer()
    private val store = ViewModelStore()
    private lateinit var model: WorkcellViewModel

    @Before
    fun showSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val connectionPreferences =
            object : ConnectionPreferences {
                override val connection = MutableStateFlow(robot.settings)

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
        composeRule.runOnUiThread {
            model =
                WorkcellViewModel(
                    AppRepositoryImpl(RobotModeDataSourceImpl(), connectionPreferences, dashboardPreferences),
                    RobotControlRepositoryImpl(connectionPreferences, robot.source),
                    DefaultConnectionSettingsValidator(),
                    MobileEventRecorder { _, _ -> },
                    RobotPairingStore(context),
                )
            store.put("robot", model)
        }
        composeRule.setContent {
            WorkcellTheme { SettingsScreen(viewModel = model) }
        }
        robot.awaitRequest("POST", "/control/claim")
        robot.reply("""{"error":"Robot is unavailable at startup"}""", UNAVAILABLE)
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            model.ui.value.app.connectionSettings == robot.settings &&
                model.ui.value.robot.robotUiState == RobotUiState.Disconnected
        }
    }

    @After
    fun closeRobot() {
        try {
            composeRule.runOnUiThread { store.clear() }
        } finally {
            robot.close()
        }
    }

    @Test
    fun connectIsDisabledWhileConnecting() {
        connectButton().assertIsEnabled().performClick()

        robot.awaitRequest("POST", "/control/claim")
        connectButton().assertIsNotEnabled()
        robot.acknowledge()
        robot.awaitRequest("GET", "/state")
        connectButton().assertIsNotEnabled()

        robot.reply()
        awaitConnected()
        connectButton().assertIsEnabled()
    }

    @Test
    fun httpErrorKeepsCommandsUnavailableUntilRetrySucceeds() {
        connectButton().performClick()
        robot.awaitRequest("POST", "/control/claim")
        robot.reply("""{"error":"Controller is busy"}""", UNAVAILABLE)

        assertFailedConnectionAndRetry("Controller is busy")
    }

    @Test
    fun invalidStateOnReconnectKeepsCommandsUnavailableUntilRetrySucceeds() {
        connectSuccessfully()

        connectButton().performClick()
        acknowledgeClaim()
        robot.awaitRequest("GET", "/state")
        robot.reply("""{"joints":{},"end_effector_position":{"x":0,"y":6,"z":18}}""")

        assertFailedConnectionAndRetry("Robot returned invalid joint readings for J1.")
    }

    @Test
    fun connectIsDisabledWhileManualCommandRuns() {
        connectSuccessfully()

        composeRule.runOnIdle { model.stepJoint("J6", JointDirection.INCREASE) }
        robot.awaitRequest("POST", "/joints/J6/step")
        connectButton().assertIsNotEnabled()

        robot.acknowledge()
        robot.awaitRequest("GET", "/state")
        connectButton().assertIsNotEnabled()

        robot.reply()
        awaitConnected()
        connectButton().assertIsEnabled()
    }

    private fun connectButton() = composeRule.onNode(hasText("Connect") and hasClickAction())

    private fun acknowledgeClaim() {
        robot.awaitRequest("POST", "/control/claim")
        robot.acknowledge()
    }

    private fun connectSuccessfully() {
        connectButton().assertIsEnabled().performClick()
        acknowledgeClaim()
        robot.awaitRequest("GET", "/state")
        robot.reply()
        awaitConnected()
    }

    private fun awaitConnected() {
        composeRule.waitUntil(TIMEOUT_MILLIS) { model.ui.value.robot.robotUiState == RobotUiState.Connected }
    }

    private fun assertFailedConnectionAndRetry(message: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            model.ui.value.robot.robotUiState !is RobotUiState.Active && model.messages.value.any { it.message == message }
        }
        assertEquals(RobotUiState.Disconnected, model.ui.value.robot.robotUiState)
        assertEquals(RobotState.EMPTY, model.ui.value.robot.readings)

        connectSuccessfully()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 15_000L
        const val UNAVAILABLE = 503
    }
}
