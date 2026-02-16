package sg.maksim.robot.workcell

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import sg.maksim.robot.workcell.ui.view.main.RoboPilotActivity
import sg.maksim.robot.workcell.ui.view.main.screens.AUTO_CONTROL_SCREEN_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.MANUAL_CONTROL_SCREEN_TAG

@RunWith(AndroidJUnit4::class)
class SmokeInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<RoboPilotActivity>()

    @Test
    fun auto_mode_persists_after_rotation() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val autoLabel = appContext.getString(R.string.operation_mode_auto_label)

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()

        composeRule.onNodeWithText(autoLabel, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(AUTO_CONTROL_SCREEN_TAG).assertIsDisplayed()

        val nextOrientation =
            if (composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) {
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }

        composeRule.activity.requestedOrientation = nextOrientation
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(AUTO_CONTROL_SCREEN_TAG).assertIsDisplayed()
    }
}
