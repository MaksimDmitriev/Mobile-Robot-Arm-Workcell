package sg.maksim.robot.workcell

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.data.RobotReadbackFailure
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.RobotMessage
import sg.maksim.robot.workcell.ui.view.RobotMessages
import sg.maksim.robot.workcell.ui.view.main.components.RobotSnackbarEffect
import java.io.IOException

class RobotSnackbarTest {
    @get:Rule val composeRule = createComposeRule()
    private val messages = MutableStateFlow<List<RobotMessage>>(emptyList())
    private val host = SnackbarHostState()
    private val dismissedIds = mutableListOf<Long>()

    @Test
    fun localValidationErrorAppearsInSnackbar() {
        showHost()
        composeRule.runOnIdle { messages.value = listOf(RobotMessage(1, "At least one joint angle is required")) }
        composeRule.onNodeWithText("At least one joint angle is required").assertIsDisplayed()
    }

    @Test
    fun serverErrorAppearsInSnackbar() {
        showHost()
        composeRule.runOnIdle { messages.value = listOf(RobotMessage(1, "Controller is busy")) }
        composeRule.onNodeWithText("Controller is busy").assertIsDisplayed()
    }

    @Test
    fun readbackFailureUsesLocalizedResource() {
        val expected = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.robot_readback_failed)
        val errors = RobotMessages()
        errors.add(object : IOException("Diagnostic text"), RobotReadbackFailure {})
        showHost()
        composeRule.runOnIdle {
            messages.value = errors.messages.value
        }
        composeRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun dismissingSnackbarConsumesMessage() {
        showHost()
        composeRule.runOnIdle { messages.value = listOf(RobotMessage(1, "Controller is busy")) }
        composeRule.onNodeWithContentDescription("Dismiss").performClick()
        composeRule.runOnIdle { assertEquals(listOf(1L), dismissedIds) }
    }

    @Test
    fun repeatedMessageIsShownAgainAfterDismissal() {
        showHost()
        composeRule.runOnIdle { messages.value = listOf(RobotMessage(1, "Controller is busy")) }
        composeRule.onNodeWithContentDescription("Dismiss").performClick()
        composeRule.runOnIdle { messages.value = listOf(RobotMessage(2, "Controller is busy")) }
        composeRule.onNodeWithText("Controller is busy").assertIsDisplayed()
    }

    @Test
    fun jointLimitErrorAppearsInSnackbar() {
        showHost()
        composeRule.runOnIdle { messages.value = listOf(RobotMessage(1, "Joint angle limit reached")) }
        composeRule.onNodeWithText("Joint angle limit reached").assertIsDisplayed()
    }

    private fun showHost() {
        composeRule.setContent {
            WorkcellTheme {
                RobotSnackbarEffect(messages, host) { id ->
                    dismissedIds += id
                    messages.value = messages.value.filterNot { it.id == id }
                }
                SnackbarHost(host)
            }
        }
    }
}
