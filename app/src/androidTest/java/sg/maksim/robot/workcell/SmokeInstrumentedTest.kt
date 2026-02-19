package sg.maksim.robot.workcell

import android.content.pm.ActivityInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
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
    fun `auto mode persists after rotation`() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val autoLabel = appContext.getString(R.string.operation_mode_auto_label)

        setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)

        composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()

        clickNavItem(autoLabel)
        composeRule.onNodeWithTag(AUTO_CONTROL_SCREEN_TAG).assertIsDisplayed()

        setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)

        composeRule.onNodeWithTag(AUTO_CONTROL_SCREEN_TAG).assertIsDisplayed()
        assertNavItemSelected(autoLabel)
    }

    @Test
    fun `switches from settings to manual when changing from two columns to single column`() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val settingsLabel = appContext.getString(R.string.nav_settings)
        val manualLabel = appContext.getString(R.string.operation_mode_manual_label)

        setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        val portraitArea = currentDisplayArea()

        setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        val landscapeArea = currentDisplayArea()

        setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        if (portraitArea == ScreenDisplayArea.SINGLE_COLUMN) {
            clickNavItem(settingsLabel)
        }
        when {
            portraitArea == ScreenDisplayArea.SINGLE_COLUMN && landscapeArea == ScreenDisplayArea.SINGLE_COLUMN -> {
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsNotDisplayed()
                setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsNotDisplayed()
                assertNavItemSelected(settingsLabel)
            }

            portraitArea == ScreenDisplayArea.SINGLE_COLUMN && landscapeArea == ScreenDisplayArea.TWO_COLUMNS -> {
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsNotDisplayed()
                assertNavItemSelected(settingsLabel)
                setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()
                assertNavItemSelected(manualLabel)
            }

            portraitArea == ScreenDisplayArea.TWO_COLUMNS && landscapeArea == ScreenDisplayArea.TWO_COLUMNS -> {
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()
                setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()
            }
        }
    }

    private fun clickNavItem(label: String) {
        composeRule.onNodeWithText(label, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
    }

    private fun assertNavItemSelected(label: String) {
        composeRule
            .onNode(
                matcher = isSelectable() and hasAnyDescendant(hasText(label)),
                useUnmergedTree = true,
            ).assertIsSelected()
    }

    private fun setOrientation(orientation: Int) {
        composeRule.activity.requestedOrientation = orientation
        composeRule.waitForIdle()
        composeRule.waitUntil(5_000) {
            composeRule.activity.requestedOrientation == orientation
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
