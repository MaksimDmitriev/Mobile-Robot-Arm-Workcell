package sg.maksim.robot.workcell

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.main.screens.AutoArm
import sg.maksim.robot.workcell.ui.view.main.screens.AutoControlPhase
import sg.maksim.robot.workcell.ui.view.main.screens.AutoMapSize

class AutoArmAnimationTest {
    @get:Rule
    val composeRule =
        createComposeRule(
            effectContext =
                object : MotionDurationScale {
                    override val scaleFactor = 1f
                },
        )

    @Test
    fun armMovesDuringApproachAndReturnsToItsLastConfirmedPoseOnStop() {
        val phase = mutableStateOf(AutoControlPhase.Ready)
        val armTag = "auto-arm"
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            WorkcellTheme {
                val mapSize = AutoMapSize.Regular
                AutoArm(phase.value, null, mapSize, Modifier.size(mapSize.armSize).testTag(armTag))
            }
        }
        val arm = composeRule.onNodeWithTag(armTag)
        val home = arm.captureToImage().asAndroidBitmap()

        composeRule.runOnIdle { phase.value = AutoControlPhase.Running }
        composeRule.mainClock.advanceTimeBy(1_000)
        val approaching = arm.captureToImage().asAndroidBitmap()
        assertFalse(home.sameAs(approaching))
        composeRule.mainClock.advanceTimeBy(1_000)
        assertFalse(approaching.sameAs(arm.captureToImage().asAndroidBitmap()))

        composeRule.runOnIdle { phase.value = AutoControlPhase.StopRequested }
        composeRule.mainClock.advanceTimeBy(1000)
        assertTrue(home.sameAs(arm.captureToImage().asAndroidBitmap()))
    }
}
