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
import sg.maksim.robot.workcell.nav.ScreenDisplayArea
import sg.maksim.robot.workcell.nav.resolveScreenDisplayArea
import sg.maksim.robot.workcell.ui.view.main.RoboPilotActivity
import sg.maksim.robot.workcell.ui.view.main.screens.AUTO_CONTROL_SCREEN_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.MANUAL_CONTROL_SCREEN_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.SETTINGS_SCREEN_TAG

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

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(AUTO_CONTROL_SCREEN_TAG).assertIsDisplayed()
    }

    @Test
    fun switch_from_settings_to_manual_when_changing_from_two_to_single_column() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val settingsLabel = appContext.getString(R.string.nav_settings)

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        composeRule.waitForIdle()
        val portraitArea = currentDisplayArea()

        composeRule.onNodeWithText(settingsLabel, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        }
        composeRule.waitForIdle()
        val landscapeArea = currentDisplayArea()
        val manualScreenIsComposed =
            portraitArea == ScreenDisplayArea.SINGLE_COLUMN &&
                landscapeArea == ScreenDisplayArea.TWO_COLUMNS

        if (manualScreenIsComposed) {
            composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()
        } else {
            composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
        }
    }

    private fun currentDisplayArea(): ScreenDisplayArea {
        val config = composeRule.activity.resources.configuration
        return resolveScreenDisplayArea(
            widthDp = config.screenWidthDp,
            heightDp = config.screenHeightDp,
        )
    }
}
