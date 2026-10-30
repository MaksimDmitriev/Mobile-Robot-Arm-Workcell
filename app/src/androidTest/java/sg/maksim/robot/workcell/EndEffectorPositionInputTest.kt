package sg.maksim.robot.workcell

import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.main.screens.END_EFFECTOR_X_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.END_EFFECTOR_Y_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.END_EFFECTOR_Z_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.EndEffectorPositionCard
import sg.maksim.robot.workcell.ui.view.main.screens.SEND_END_EFFECTOR_POSITION_TAG

class EndEffectorPositionInputTest {
    @get:Rule val composeRule = createComposeRule()
    private val submissions = mutableListOf<EndEffectorPosition>()
    private val reportedPosition = mutableStateOf(EndEffectorPosition.EMPTY)
    private val revision = mutableLongStateOf(0)

    @Test
    fun typingDoesNotMoveTheRobot() {
        showCard()
        enterCoordinates()
        composeRule.runOnIdle { assertTrue(submissions.isEmpty()) }
    }

    @Test
    fun sendSubmitsAllThreeSignedCoordinatesTogether() {
        showCard()
        enterCoordinates()
        composeRule.onNodeWithTag(SEND_END_EFFECTOR_POSITION_TAG).performClick()
        composeRule.runOnIdle { assertEquals(listOf(EndEffectorPosition(-5.5f, 0f, 18.25f)), submissions) }
    }

    @Test
    fun incompleteCoordinatesDisableSend() {
        showCard()
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).performTextReplacement("1")
        composeRule.onNodeWithTag(END_EFFECTOR_Y_TAG).performTextReplacement("")
        composeRule.onNodeWithTag(SEND_END_EFFECTOR_POSITION_TAG).assertIsNotEnabled()
    }

    @Test
    fun nonFiniteCoordinatesDisableSend() {
        showCard()
        enterCoordinates()
        composeRule.onNodeWithTag(END_EFFECTOR_Z_TAG).performTextReplacement("Infinity")
        composeRule.onNodeWithTag(SEND_END_EFFECTOR_POSITION_TAG).assertIsNotEnabled()
    }

    @Test
    fun activeCommandDisablesSend() {
        showCard(enabled = false)
        composeRule.onNodeWithTag(SEND_END_EFFECTOR_POSITION_TAG).assertIsNotEnabled()
    }

    @Test
    fun xLabelShowsCentimetres() {
        showCard()
        composeRule.onNodeWithText("X (cm)").assertExists()
    }

    @Test
    fun yLabelShowsCentimetres() {
        showCard()
        composeRule.onNodeWithText("Y (cm)").assertExists()
    }

    @Test
    fun zLabelShowsCentimetres() {
        showCard()
        composeRule.onNodeWithText("Z (cm)").assertExists()
    }

    @Test
    fun initialReadbackPopulatesCoordinates() {
        reportedPosition.value = EndEffectorPosition(-5.5f, 0f, 18.25f)
        showCard()
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).assertTextContains("-5.5")
    }

    @Test
    fun successfulReadbackRefreshesAllCoordinates() {
        showCard()
        enterCoordinates()
        composeRule.runOnIdle {
            reportedPosition.value = EndEffectorPosition(1f, 6f, 18f)
            revision.longValue++
        }
        composeRule.waitForIdle()
        val fields =
            listOf(END_EFFECTOR_X_TAG, END_EFFECTOR_Y_TAG, END_EFFECTOR_Z_TAG).map { tag ->
                composeRule.onNodeWithTag(tag).fetchSemanticsNode()
                    .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text
            }
        assertEquals(listOf("1.0", "6.0", "18.0"), fields)
    }

    @Test
    fun identicalReadbackReplacesPositionDraft() {
        reportedPosition.value = EndEffectorPosition(0f, 6f, 18f)
        showCard()
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).performTextReplacement("12.5")
        composeRule.runOnIdle { revision.longValue++ }
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).assertTextContains("0.0")
    }

    @Test
    fun failedReadbackPreservesPositionDraft() {
        reportedPosition.value = EndEffectorPosition(0f, 6f, 18f)
        revision.longValue = 1
        showCard()
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).performTextReplacement("12.5")
        composeRule.runOnIdle {
            reportedPosition.value = EndEffectorPosition.EMPTY
            revision.longValue = 0
        }
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).assertTextContains("12.5")
    }

    private fun showCard(enabled: Boolean = true) {
        composeRule.setContent {
            WorkcellTheme {
                EndEffectorPositionCard(enabled, submissions::add, reportedPosition.value, revision.longValue)
            }
        }
    }

    private fun enterCoordinates() {
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).performTextReplacement("-5.5")
        composeRule.onNodeWithTag(END_EFFECTOR_Y_TAG).performTextReplacement("0")
        composeRule.onNodeWithTag(END_EFFECTOR_Z_TAG).performTextReplacement("18.25")
    }
}
