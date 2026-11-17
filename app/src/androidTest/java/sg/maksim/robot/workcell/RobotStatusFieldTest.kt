package sg.maksim.robot.workcell

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.RobotControlUiState
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.main.components.ConsoleHeader
import sg.maksim.robot.workcell.ui.view.main.components.ROBOT_STATUS_FIELD_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.AUTO_CONTROL_SCREEN_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.ControlContent
import sg.maksim.robot.workcell.ui.view.main.screens.SEND_END_EFFECTOR_POSITION_TAG
import java.io.File

class RobotStatusFieldTest {
    @get:Rule
    val composeRule =
        createComposeRule(
            // Gradle disables device animations; exercise the halo with a deterministic Compose clock.
            effectContext =
                object : MotionDurationScale {
                    override val scaleFactor = 1f
                },
        )
    private val state = mutableStateOf<RobotUiState>(RobotUiState.Disconnected)
    private val mode = mutableStateOf(OperationMode.MANUAL)
    private val darkTheme = mutableStateOf(false)
    private val fontScale = mutableStateOf(1f)
    private val width = mutableStateOf(360.dp)

    @Test
    fun connectionAttemptSuccessExecutionAndFailureKeepHeaderAndControlsInPlace() {
        showConsole()
        val bounds = status().fetchSemanticsNode().boundsInRoot
        val jointTop = composeRule.onNodeWithTag("joint_degrees_J6").fetchSemanticsNode().boundsInRoot.top
        val states =
            listOf(
                RobotUiState.Disconnected to "Robot link: Not connected",
                RobotUiState.Connecting to "Robot link: Connecting",
                RobotUiState.Connected to "Robot link: Connected",
                RobotUiState.ExecutingManualCommand to "Robot status: In progress",
                RobotUiState.ExecutingAutoCommand to "Robot status: In progress",
                RobotUiState.Disconnected to "Robot link: Not connected",
            )
        for ((next, description) in states) {
            composeRule.runOnIdle { state.value = next }
            status().assertIsDisplayed().assertContentDescriptionEquals(description)
            status().assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            // One spoken description, with no duplicate child Text announcement.
            status().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            val nextBounds = status().fetchSemanticsNode().boundsInRoot
            assertEquals(bounds.top, nextBounds.top)
            assertEquals(bounds.right, nextBounds.right)
            assertEquals(bounds.bottom, nextBounds.bottom)
            assertEquals(jointTop, composeRule.onNodeWithTag("joint_degrees_J6").fetchSemanticsNode().boundsInRoot.top)
        }
    }

    @Test
    fun statusStaysPinnedWhileScrollingAndSwitchingModes() {
        state.value = RobotUiState.Connected
        showConsole()
        val bounds = status().fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag(SEND_END_EFFECTOR_POSITION_TAG).performScrollTo().assertIsDisplayed()
        status().assertIsDisplayed()
        assertEquals(bounds, status().fetchSemanticsNode().boundsInRoot)
        saveConsole("scrolled")
        composeRule.runOnIdle { mode.value = OperationMode.AUTO }
        composeRule.onNodeWithTag(AUTO_CONTROL_SCREEN_TAG).assertIsDisplayed()
        status().assertContentDescriptionEquals("Robot link: Connected")
        composeRule.onNodeWithText("Start").performScrollTo()
        assertEquals(bounds, status().fetchSemanticsNode().boundsInRoot)
    }

    @Test
    fun busyStatesAnimateAndIdleStatesAreStatic() {
        showConsole()
        status().assertIsDisplayed()
        // Compose cancels infinite animations if they start while the test clock auto-advances.
        composeRule.mainClock.autoAdvance = false
        val busyStates = listOf(RobotUiState.Connecting, RobotUiState.ExecutingManualCommand, RobotUiState.ExecutingAutoCommand)
        for (busy in busyStates) {
            composeRule.runOnIdle { state.value = busy }
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.mainClock.advanceTimeByFrame()
            val before = status().captureToImage().asAndroidBitmap()
            composeRule.mainClock.advanceTimeBy(750)
            val during = status().captureToImage().asAndroidBitmap()
            assertFalse("The halo should animate during $busy", before.sameAs(during))
            if (busy == RobotUiState.Connecting) saveConsole("connecting-halo")
        }

        for (next in listOf(RobotUiState.Connected, RobotUiState.Disconnected)) {
            composeRule.runOnIdle { state.value = next }
            composeRule.mainClock.advanceTimeByFrame()
            val settled = status().captureToImage().asAndroidBitmap()
            composeRule.mainClock.advanceTimeBy(1500)
            assertTrue("Settled link states must be static", settled.sameAs(status().captureToImage().asAndroidBitmap()))
        }
    }

    @Test
    fun allLinkStatesRenderInBothThemes() {
        showConsole()
        for (dark in listOf(false, true)) {
            for (next in listOf(RobotUiState.Disconnected, RobotUiState.Connecting, RobotUiState.Connected)) {
                composeRule.runOnIdle {
                    darkTheme.value = dark
                    state.value = next
                }
                status().assertIsDisplayed()
                saveConsole("${if (dark) "dark" else "light"}-${next.javaClass.simpleName}")
            }
        }
    }

    @Test
    fun narrowHeaderKeepsFullTitleAndStatusAtLargeFontScales() {
        width.value = 320.dp
        showConsole()
        for (scale in listOf(1f, 1.5f, 2f)) {
            for (next in listOf(RobotUiState.Disconnected, RobotUiState.Connecting, RobotUiState.Connected)) {
                composeRule.runOnIdle {
                    fontScale.value = scale
                    state.value = next
                }
                val layouts = mutableListOf<TextLayoutResult>()
                val title = composeRule.onNodeWithText("Robotic Arm Operator Console")
                title.assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                assertFalse("Console title must not be truncated", layouts.single().hasVisualOverflow)
                status().assertIsDisplayed()
                val pillBounds = status().fetchSemanticsNode().boundsInRoot
                val titleBounds = title.fetchSemanticsNode().boundsInRoot
                val headerBounds = composeRule.onNodeWithTag(HEADER_TAG).fetchSemanticsNode().boundsInRoot
                assertFalse("Header labels must not overlap", titleBounds.overlaps(pillBounds))
                assertTrue(headerBounds.contains(pillBounds.topLeft))
                assertTrue(pillBounds.right <= headerBounds.right)
                assertTrue(pillBounds.bottom <= headerBounds.bottom)
                saveConsole("narrow-$scale-${next.javaClass.simpleName}")
            }
        }
    }

    private fun status() = composeRule.onNodeWithTag(ROBOT_STATUS_FIELD_TAG)

    private fun showConsole() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale.value)) {
                WorkcellTheme(darkTheme = darkTheme.value) {
                    Column(
                        Modifier.width(width.value).fillMaxHeight()
                            .background(MaterialTheme.colorScheme.background).testTag(CONSOLE_TAG),
                    ) {
                        ConsoleHeader(state.value, Modifier.testTag(HEADER_TAG))
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            ControlContent(mode.value, mode.value, {}, RobotControlUiState(robotUiState = state.value))
                        }
                    }
                }
            }
        }
    }

    private fun saveConsole(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureLinkStatus") != "true") return
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.getExternalFilesDir(null), "link-status").apply { mkdirs() }
        File(directory, "$name.png").outputStream().use {
            composeRule.onNodeWithTag(CONSOLE_TAG).captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private companion object {
        const val HEADER_TAG = "console_header"
        const val CONSOLE_TAG = "console"
    }
}
