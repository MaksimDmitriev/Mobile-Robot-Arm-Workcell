package sg.maksim.robot.workcell

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.theme.RoboPilotTheme
import sg.maksim.robot.workcell.ui.view.main.screens.ControlContent

@OptIn(ExperimentalTestApi::class)
@Suppress("MagicNumber")
class JointAngleInputTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun typingDoesNotSendAndDoneSubmitsDecimalOnce() {
        val submissions = showControls()
        val field = composeRule.onNodeWithTag("joint_degrees_J6")
        field.performTextReplacement("-12.5")
        composeRule.runOnIdle { assertTrue(submissions.isEmpty()) }
        field.performImeAction()
        composeRule.runOnIdle { assertEquals(listOf("J6" to -12.5f), submissions) }
    }

    @Test
    fun hardwareEnterSubmitsExactlyOnce() {
        val submissions = showControls()
        val field = composeRule.onNodeWithTag("joint_degrees_J5")
        field.performTextReplacement("90")
        field.performKeyInput { pressKey(Key.Enter) }
        composeRule.runOnIdle { assertEquals(listOf("J5" to 90f), submissions) }
    }

    @Test
    fun invalidAndIncompleteValuesCannotBeSubmitted() {
        val submissions = showControls()
        val field = composeRule.onNodeWithTag("joint_degrees_J6")
        field.performTextReplacement("-")
        field.performImeAction()
        field.performTextReplacement("90.01")
        field.assertTextContains("-")
        field.performImeAction()
        composeRule.runOnIdle { assertTrue(submissions.isEmpty()) }
    }

    private fun showControls(): MutableList<Pair<String, Float>> {
        val submissions = mutableListOf<Pair<String, Float>>()
        composeRule.setContent {
            RoboPilotTheme {
                ControlContent(
                    desiredMode = OperationMode.MANUAL,
                    selectedMode = OperationMode.MANUAL,
                    onSetMode = {},
                    onSetJointAngle = { joint, angle -> submissions += joint to angle },
                )
            }
        }
        return submissions
    }
}
