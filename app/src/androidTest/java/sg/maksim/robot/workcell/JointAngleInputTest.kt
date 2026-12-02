package sg.maksim.robot.workcell

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.RobotControlUiState
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.main.screens.ManualControlContent
import sg.maksim.robot.workcell.ui.view.main.screens.SEND_ALL_JOINT_ANGLES_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.jointDegreesTestTag
import sg.maksim.robot.workcell.ui.view.main.screens.jointStepTestTag

@OptIn(ExperimentalTestApi::class)
@Suppress("MagicNumber")
class JointAngleInputTest {
    @get:Rule
    val composeRule = createComposeRule()
    private val readings = JointAngle.jointIds.associateWith { 0f }
    private val robot =
        mutableStateOf(
            RobotControlUiState(
                readings = RobotState(jointAnglesDegrees = readings, readbackRevision = 1),
                robotUiState = RobotUiState.Connected,
            ),
        )
    private val submissions = mutableListOf<Map<String, Float>>()
    private val steps = mutableListOf<Pair<String, JointDirection>>()

    @Test
    fun typingDoesNotSend() {
        showControls()
        field("J6").performTextReplacement("-12.5")
        composeRule.runOnIdle { assertEquals(emptyList<Map<String, Float>>(), submissions) }
    }

    @Test
    fun doneSubmitsOnlyItsJoint() {
        showControls()
        field("J6").performTextReplacement("-12.5")
        field("J6").performImeAction()
        composeRule.runOnIdle { assertEquals(listOf(mapOf("J6" to -12.5f)), submissions) }
    }

    @Test
    fun hardwareEnterSubmitsExactlyOnce() {
        showControls()
        field("J5").performTextReplacement("90")
        field("J5").performKeyInput { pressKey(Key.Enter) }
        composeRule.runOnIdle { assertEquals(listOf(mapOf("J5" to 90f)), submissions) }
    }

    @Test
    fun incompleteValueCannotBeSubmitted() {
        showControls()
        field("J6").performTextReplacement("-")
        field("J6").performImeAction()
        composeRule.runOnIdle { assertEquals(emptyList<Map<String, Float>>(), submissions) }
    }

    @Test
    fun sendAllSendsEveryEnteredAngle() {
        showControls()
        field("J6").performTextReplacement("-12.5")
        field("J3").performTextReplacement("23.5")
        composeRule.onNodeWithTag(SEND_ALL_JOINT_ANGLES_TAG).performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(readings + mapOf("J6" to -12.5f, "J3" to 23.5f)), submissions)
        }
    }

    @Test
    fun sendAllRequiresEveryValue() {
        showControls()
        field("J6").performTextReplacement("")
        composeRule.onNodeWithTag(SEND_ALL_JOINT_ANGLES_TAG).assertIsNotEnabled()
    }

    @Test
    fun busyStateDisablesEditing() {
        showControls()
        composeRule.runOnIdle { robot.value = robot.value.copy(robotUiState = RobotUiState.ExecutingManualCommand) }
        field("J6").assertIsNotEnabled()
    }

    @Test
    fun busyStateDisablesSendAll() {
        showControls()
        composeRule.runOnIdle { robot.value = robot.value.copy(robotUiState = RobotUiState.ExecutingManualCommand) }
        composeRule.onNodeWithTag(SEND_ALL_JOINT_ANGLES_TAG).assertIsNotEnabled()
    }

    @Test
    fun identicalReadbackReplacesEveryDraftIncludingUnsentEdits() {
        showControls()
        JointAngle.jointIds.forEach { field(it).performTextReplacement("12.5") }
        composeRule.runOnIdle {
            robot.value = robot.value.copy(readings = robot.value.readings.copy(readbackRevision = 2))
        }
        composeRule.waitForIdle()
        val values =
            JointAngle.jointIds.map { id ->
                field(id).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text
            }
        assertEquals(List(JointAngle.jointIds.size) { "0.0" }, values)
    }

    @Test
    fun changedReadbackReplacesUnsentDraft() {
        showControls()
        field("J5").performTextReplacement("12.5")
        composeRule.runOnIdle {
            robot.value =
                robot.value.copy(
                    readings =
                        robot.value.readings.copy(
                            jointAnglesDegrees = readings + ("J5" to 23.5f),
                            readbackRevision = 2,
                        ),
                )
        }
        field("J5").assertTextContains("23.5")
    }

    @Test
    fun failedReadDoesNotResetDraft() {
        showControls()
        field("J5").performTextReplacement("12.5")
        composeRule.runOnIdle {
            robot.value = RobotControlUiState(robotUiState = RobotUiState.Disconnected)
        }
        field("J5").assertTextContains("12.5")
    }

    @Test
    fun draftsSurviveSavedStateRestoration() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            WorkcellTheme {
                ManualControlContent(
                    robot.value,
                    onSetJointAngles = { submissions += it },
                    onStepJoint = { joint, direction -> steps += joint to direction },
                )
            }
        }
        field("J5").performTextReplacement("12.5")
        restoration.emulateSavedInstanceStateRestore()
        field("J5").assertTextContains("12.5")
    }

    @Test
    fun plusSendsOneIncreaseForItsJoint() {
        showControls()
        composeRule.onNodeWithTag(jointStepTestTag("J6", JointDirection.INCREASE)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(listOf("J6" to JointDirection.INCREASE), steps) }
    }

    @Test
    fun minusSendsOneDecreaseForItsJoint() {
        showControls()
        composeRule.onNodeWithTag(jointStepTestTag("J5", JointDirection.DECREASE)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(listOf("J5" to JointDirection.DECREASE), steps) }
    }

    @Test
    fun activeCommandDisablesStepButtons() {
        showControls()
        composeRule.runOnIdle { robot.value = robot.value.copy(robotUiState = RobotUiState.ExecutingManualCommand) }
        composeRule.onNodeWithTag(jointStepTestTag("J6", JointDirection.INCREASE)).assertIsNotEnabled()
    }

    @Test
    fun longPressStaysActiveDuringTheCommandAndEndsWhenTheOriginalFingerLifts() {
        lateinit var isHeld: () -> Boolean
        showControls { joint, direction, held ->
            assertEquals("J6", joint)
            assertEquals(JointDirection.INCREASE, direction)
            isHeld = held
            robot.value = robot.value.copy(robotUiState = RobotUiState.ExecutingManualCommand)
        }
        val button = composeRule.onNodeWithTag(jointStepTestTag("J6", JointDirection.INCREASE)).performScrollTo()

        button.performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            move()
        }
        composeRule.runOnIdle { assertTrue(isHeld()) }
        composeRule.onNodeWithTag(jointStepTestTag("J6", JointDirection.DECREASE)).assertIsNotEnabled()

        button.performTouchInput {
            down(1, center + center / 2f)
            up(0)
        }
        composeRule.runOnIdle {
            assertFalse(isHeld())
            assertTrue(steps.isEmpty())
        }
        button.assertIsNotEnabled()
        button.performTouchInput { up(1) }
    }

    @Test
    fun stepDoesNotSubmitTypedAngleDraft() {
        showControls()
        field("J6").performTextReplacement("30")
        composeRule.onNodeWithTag(jointStepTestTag("J6", JointDirection.DECREASE)).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(emptyList<Map<String, Float>>(), submissions) }
    }

    private fun field(id: String) = composeRule.onNodeWithTag(jointDegreesTestTag(id)).performScrollTo()

    private fun showControls(onHoldJointStep: ((String, JointDirection, () -> Boolean) -> Unit)? = null) {
        composeRule.setContent {
            WorkcellTheme {
                ManualControlContent(
                    robot.value,
                    onSetJointAngles = { submissions += it },
                    onStepJoint = { joint, direction -> steps += joint to direction },
                    onHoldJointStep = onHoldJointStep,
                )
            }
        }
    }
}
