package sg.maksim.robot.workcell

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.ui.base.LocalViewModelFactory
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.RobotControlUiState
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.main.WorkcellNavigation
import sg.maksim.robot.workcell.ui.view.main.WorkcellScreenSingleColumn
import sg.maksim.robot.workcell.ui.view.main.WorkcellScreenTwoColumns
import sg.maksim.robot.workcell.ui.view.main.components.ROBOT_STATUS_FIELD_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.AutoControlPhase
import sg.maksim.robot.workcell.ui.view.main.screens.AutoControlPreview
import sg.maksim.robot.workcell.ui.view.main.screens.END_EFFECTOR_X_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.ManualControlContent
import sg.maksim.robot.workcell.ui.view.main.screens.jointDegreesTestTag
import sg.maksim.robot.workcell.util.MyApp

class AutoControlTest {
    @get:Rule val composeRule = createComposeRule()
    private val robotUiState = mutableStateOf<RobotUiState>(RobotUiState.Disconnected)
    private val route = mutableStateOf(NavRoutes.AUTO_CONTROL)
    private val previewPhase = mutableStateOf(AutoControlPhase.Ready)
    private var stopRequests = 0

    @Test
    fun singleColumnShowsStopAndLocksNavigationOnlyDuringExecution() {
        showLayout(twoColumns = false)
        composeRule.onNodeWithText("Start").assertIsNotEnabled()
        for (state in listOf(
            RobotUiState.Disconnected,
            RobotUiState.Connected,
            RobotUiState.Connecting,
            RobotUiState.ExecutingManualCommand,
        )) {
            composeRule.runOnIdle { robotUiState.value = state }
            composeRule.onNodeWithContentDescription("Emergency stop").assertDoesNotExist()
            navigation("Manual").assertIsEnabled()
            navigation("Settings").assertIsEnabled()
        }
        composeRule.runOnIdle { robotUiState.value = RobotUiState.ExecutingAutoCommand }
        composeRule.onNodeWithTag(ROBOT_STATUS_FIELD_TAG).assertContentDescriptionEquals("Robot status: In progress")
        composeRule.onNodeWithContentDescription("Emergency stop").assertIsDisplayed()
        navigation("Manual").assertIsNotEnabled().performClick()
        navigation("Settings").assertIsNotEnabled().performClick()
        composeRule.runOnIdle { assertEquals(NavRoutes.AUTO_CONTROL, route.value) }
        composeRule.onNodeWithContentDescription("Emergency stop").performClick()
        composeRule.runOnIdle { assertEquals(1, stopRequests) }
        composeRule.onNodeWithContentDescription("Emergency stop").assertIsDisplayed()

        composeRule.runOnIdle { robotUiState.value = RobotUiState.Connected }
        composeRule.onNodeWithContentDescription("Emergency stop").assertDoesNotExist()
        navigation("Manual").assertIsEnabled().performClick()
        navigation("Settings").assertIsEnabled()
        composeRule.onNodeWithContentDescription("Emergency stop").assertDoesNotExist()
    }

    @Test
    fun twoColumnsKeepSettingsUnavailableUntilExecutionFinishes() {
        showLayout(twoColumns = true)
        composeRule.onNodeWithContentDescription("Emergency stop").assertDoesNotExist()
        composeRule.onNodeWithText("Robot IP Address").assertExists()

        composeRule.runOnIdle { robotUiState.value = RobotUiState.ExecutingAutoCommand }
        composeRule.onNodeWithTag(ROBOT_STATUS_FIELD_TAG).assertContentDescriptionEquals("Robot status: In progress")
        composeRule.onNodeWithContentDescription("Emergency stop").assertIsDisplayed()
        navigation("Manual").assertIsNotEnabled()
        composeRule.onNodeWithText("Robot IP Address").assertDoesNotExist()
        composeRule.onNodeWithText("Settings are unavailable while Auto is active.").assertIsDisplayed()

        composeRule.runOnIdle { robotUiState.value = RobotUiState.Connected }
        composeRule.onNodeWithContentDescription("Emergency stop").assertDoesNotExist()
        navigation("Manual").assertIsEnabled()
        composeRule.onNodeWithText("Robot IP Address").assertExists()
    }

    @Test
    fun manualInputsAreEnabledOnlyWhenConnected() {
        composeRule.setContent {
            WorkcellTheme { ManualControlContent(RobotControlUiState(robotUiState = robotUiState.value)) }
        }
        for (state in listOf(
            RobotUiState.Disconnected,
            RobotUiState.Connecting,
            RobotUiState.ExecutingManualCommand,
            RobotUiState.ExecutingAutoCommand,
        )) {
            composeRule.runOnIdle { robotUiState.value = state }
            composeRule.onNodeWithTag(jointDegreesTestTag("J6")).assertIsNotEnabled()
            composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).assertIsNotEnabled()
        }
        composeRule.runOnIdle { robotUiState.value = RobotUiState.Connected }
        composeRule.onNodeWithTag(jointDegreesTestTag("J6")).assertIsEnabled()
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).assertIsEnabled()
    }

    @Test
    fun singleColumnKeepsHeaderInPlaceWhenOpeningAuto() {
        assertHeaderStaysInPlace(twoColumns = false)
    }

    @Test
    fun twoColumnsKeepHeaderInPlaceWhenOpeningAuto() {
        assertHeaderStaysInPlace(twoColumns = true)
    }

    @Test
    fun onlyActivePreviewsShowStop() {
        showPhasePreviews()
        for (phase in AutoControlPhase.entries) {
            composeRule.runOnIdle { previewPhase.value = phase }
            val stop = composeRule.onNodeWithContentDescription("Emergency stop")
            when (phase) {
                AutoControlPhase.Running, AutoControlPhase.ReturningHome, AutoControlPhase.StopRequested -> stop.assertIsDisplayed()
                else -> stop.assertDoesNotExist()
            }
        }
    }

    @Test
    fun activePhonePreviewsLockManual() {
        showPhasePreviews()
        for (phase in activePhases) {
            composeRule.runOnIdle { previewPhase.value = phase }
            navigation("Manual").assertIsNotEnabled()
        }
    }

    @Test
    fun activePhonePreviewsLockSettings() {
        showPhasePreviews()
        for (phase in activePhases) {
            composeRule.runOnIdle { previewPhase.value = phase }
            navigation("Settings").assertIsNotEnabled()
        }
    }

    @Test
    fun activeTabletPreviewsLockTheSettingsPanel() {
        showPhasePreviews(twoColumns = true)
        for (phase in activePhases) {
            composeRule.runOnIdle { previewPhase.value = phase }
            composeRule.onNodeWithText("Settings are unavailable while Auto is active.").assertIsDisplayed()
        }
    }

    @Test
    fun onlyStoppedPreviewShowsReset() {
        showPhasePreviews()
        for (phase in AutoControlPhase.entries) {
            composeRule.runOnIdle { previewPhase.value = phase }
            val reset = composeRule.onNodeWithText("Reset")
            if (phase == AutoControlPhase.Stopped) reset.performScrollTo().assertIsDisplayed() else reset.assertDoesNotExist()
        }
    }

    @Test
    fun stopRequestedAndStoppedKeepTheSecondCubeAtItsSource() {
        showPhasePreviews()
        for (phase in listOf(AutoControlPhase.StopRequested, AutoControlPhase.Stopped)) {
            composeRule.runOnIdle { previewPhase.value = phase }
            composeRule.onNodeWithContentDescription("Station 2: Occupied").assertIsDisplayed()
        }
    }

    private fun navigation(label: String) = composeRule.onNode(isSelectable() and hasText(label))

    private fun assertHeaderStaysInPlace(twoColumns: Boolean) {
        route.value = NavRoutes.MANUAL_CONTROL
        showLayout(twoColumns)
        val manualHeader = headerBounds()
        navigation("Auto").performClick()
        assertEquals(NavRoutes.AUTO_CONTROL to manualHeader, route.value to headerBounds())
    }

    private fun headerBounds() =
        listOf(
            composeRule.onNodeWithText("Robotic Arm Operator Console").fetchSemanticsNode().boundsInRoot,
            composeRule.onNodeWithContentDescription("Robot link: Not connected").fetchSemanticsNode().boundsInRoot,
        )

    private fun showPhasePreviews(twoColumns: Boolean = false) {
        composeRule.setContent {
            AutoControlPreview(previewPhase.value, twoColumns = twoColumns)
        }
    }

    private fun showLayout(twoColumns: Boolean) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MyApp
        val factory = app.appComponent.viewModelFactory()
        val snackbarHost = SnackbarHostState()
        composeRule.setContent {
            CompositionLocalProvider(LocalViewModelFactory provides factory) {
                WorkcellTheme {
                    val navigation = WorkcellNavigation(route.value, robotUiState.value) { route.value = it }
                    if (twoColumns) {
                        WorkcellScreenTwoColumns(navigation, snackbarHost, { stopRequests++ })
                    } else {
                        WorkcellScreenSingleColumn(navigation, snackbarHost, { stopRequests++ })
                    }
                }
            }
        }
    }

    private companion object {
        val activePhases =
            listOf(AutoControlPhase.Running, AutoControlPhase.ReturningHome, AutoControlPhase.StopRequested)
    }
}
