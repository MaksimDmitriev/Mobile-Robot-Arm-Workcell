package sg.maksim.robot.workcell

import androidx.compose.ui.test.assertIsNotEnabled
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

    private fun showCard(enabled: Boolean = true) {
        composeRule.setContent { WorkcellTheme { EndEffectorPositionCard(enabled, submissions::add) } }
    }

    private fun enterCoordinates() {
        composeRule.onNodeWithTag(END_EFFECTOR_X_TAG).performTextReplacement("-5.5")
        composeRule.onNodeWithTag(END_EFFECTOR_Y_TAG).performTextReplacement("0")
        composeRule.onNodeWithTag(END_EFFECTOR_Z_TAG).performTextReplacement("18.25")
    }
}
