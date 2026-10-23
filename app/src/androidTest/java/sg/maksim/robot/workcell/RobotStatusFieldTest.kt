package sg.maksim.robot.workcell

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.RobotControlUiState
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.main.components.ROBOT_STATUS_FIELD_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.AUTO_CONTROL_SCREEN_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.ControlContent

class RobotStatusFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun jointCardsStayInPlaceAcrossAllStatusesAndLongErrors() {
        val state = mutableStateOf(RobotControlUiState())
        composeRule.setContent {
            WorkcellTheme {
                ControlContent(OperationMode.MANUAL, OperationMode.MANUAL, {}, state.value)
            }
        }
        val statusBounds = composeRule.onNodeWithTag(ROBOT_STATUS_FIELD_TAG).fetchSemanticsNode().boundsInRoot
        val jointTop = composeRule.onNodeWithTag("joint_degrees_J6").fetchSemanticsNode().boundsInRoot.top
        val error = "Connection failed. ".repeat(ERROR_REPEATS)
        val states =
            listOf(
                RobotControlUiState() to "Not connected",
                RobotControlUiState(robotUiState = RobotUiState.Connecting) to "Connecting…",
                RobotControlUiState(robotUiState = RobotUiState.Connected) to "Connected",
                RobotControlUiState(robotUiState = RobotUiState.ExecutingCommand) to "In progress…",
                RobotControlUiState(robotUiState = RobotUiState.Error(error)) to error,
                RobotControlUiState(robotUiState = RobotUiState.Connected) to "Connected",
            )
        for ((next, title) in states) {
            composeRule.runOnIdle { state.value = next }
            composeRule.onNodeWithText(title).assertIsDisplayed()
            assertEquals(statusBounds, composeRule.onNodeWithTag(ROBOT_STATUS_FIELD_TAG).fetchSemanticsNode().boundsInRoot)
            assertEquals(jointTop, composeRule.onNodeWithTag("joint_degrees_J6").fetchSemanticsNode().boundsInRoot.top)
        }
    }

    @Test
    fun statusRemainsInSamePositionWhenSwitchingToAutomaticMode() {
        val mode = mutableStateOf(OperationMode.MANUAL)
        composeRule.setContent {
            WorkcellTheme {
                ControlContent(mode.value, mode.value, {}, RobotControlUiState(robotUiState = RobotUiState.Connected))
            }
        }
        val manualBounds = composeRule.onNodeWithTag(ROBOT_STATUS_FIELD_TAG).fetchSemanticsNode().boundsInRoot
        composeRule.runOnIdle { mode.value = OperationMode.AUTO }
        composeRule.onNodeWithTag(AUTO_CONTROL_SCREEN_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Connected").assertIsDisplayed()
        assertEquals(manualBounds, composeRule.onNodeWithTag(ROBOT_STATUS_FIELD_TAG).fetchSemanticsNode().boundsInRoot)
    }

    private companion object {
        const val ERROR_REPEATS = 20
    }
}
