package sg.maksim.robot.workcell

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.WindowManager
import androidx.compose.ui.test.ComposeTimeoutException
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
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.Timeout
import org.junit.runner.RunWith
import sg.maksim.robot.workcell.nav.ScreenDisplayArea
import sg.maksim.robot.workcell.nav.resolveScreenDisplayArea
import sg.maksim.robot.workcell.ui.view.main.WorkcellActivity
import sg.maksim.robot.workcell.ui.view.main.screens.AUTO_CONTROL_SCREEN_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.MANUAL_CONTROL_SCREEN_TAG
import sg.maksim.robot.workcell.ui.view.main.screens.SETTINGS_SCREEN_TAG
import sg.maksim.robot.workcell.util.AppLog

private const val TAG = "SmokeInstrumentedTest"

@RunWith(AndroidJUnit4::class)
class SmokeInstrumentedTest {
    private val composeRule = createAndroidComposeRule<WorkcellActivity>()

    // Compose 1.10's JUnit rule has no test timeout. Bound lifecycle/frame waits too.
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(Timeout.seconds(60)).around(composeRule)

    @Test
    fun orientation_readiness_does_not_require_window_focus() {
        setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        try {
            composeRule.activityRule.scenario.onActivity { activity ->
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            }
            composeRule.waitUntil("Window focus released", 5_000) {
                var unfocused = false
                composeRule.activityRule.scenario.onActivity { activity ->
                    unfocused = !activity.window.decorView.hasWindowFocus()
                }
                unfocused
            }

            setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
            composeRule.activityRule.scenario.onActivity { activity ->
                assertFalse(activity.window.decorView.hasWindowFocus())
            }
            composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()
        } finally {
            composeRule.activityRule.scenario.onActivity { activity ->
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            }
        }
    }

    @Test
    fun auto_mode_persists_after_rotation() {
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
    fun settings_navigation_adapts_after_rotation() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val settingsLabel = appContext.getString(R.string.nav_settings)
        val manualLabel = appContext.getString(R.string.operation_mode_manual_label)

        val portraitArea = setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)

        val landscapeArea = setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)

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
                setOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsNotDisplayed()
                assertNavItemSelected(manualLabel)
            }

            portraitArea == ScreenDisplayArea.TWO_COLUMNS && landscapeArea == ScreenDisplayArea.TWO_COLUMNS -> {
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()
                setOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
                composeRule.onNodeWithTag(SETTINGS_SCREEN_TAG).assertIsDisplayed()
                composeRule.onNodeWithTag(MANUAL_CONTROL_SCREEN_TAG).assertIsDisplayed()
            }

            else -> error("Unexpected portrait/landscape layouts: $portraitArea / $landscapeArea")
        }
    }

    private fun clickNavItem(label: String) {
        composeRule.onNodeWithText(label, useUnmergedTree = true).performClick()
    }

    private fun assertNavItemSelected(label: String) {
        composeRule
            .onNode(
                matcher = isSelectable() and hasAnyDescendant(hasText(label)),
                useUnmergedTree = true,
            ).assertIsSelected()
    }

    private fun setOrientation(orientation: Int): ScreenDisplayArea {
        val expectedOrientation =
            when (orientation) {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> Configuration.ORIENTATION_PORTRAIT
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> Configuration.ORIENTATION_LANDSCAPE
                else -> error("Unsupported orientation: $orientation")
            }
        var previousActivity: WorkcellActivity? = null
        var recreationExpected = false
        composeRule.activityRule.scenario.onActivity { activity ->
            previousActivity = activity
            recreationExpected = activity.resources.configuration.orientation != expectedOrientation
            activity.requestedOrientation = orientation
        }

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        var displayArea: ScreenDisplayArea? = null
        var lastState = "No activity state observed"
        // Do not synchronize Compose against a root that Android is about to detach.
        // requestedOrientation only acknowledges the request; it does not await recreation.
        try {
            composeRule.waitUntil("Resumed activity and laid-out window in orientation $orientation", 10_000) {
                instrumentation.runOnMainSync {
                    val activities =
                        ActivityLifecycleMonitorRegistry
                            .getInstance()
                            .getActivitiesInStage(Stage.RESUMED)
                            .filterIsInstance<WorkcellActivity>()
                    val activity = activities.singleOrNull()
                    val config = activity?.resources?.configuration
                    val decor = activity?.window?.decorView
                    val recreationComplete = !recreationExpected || activity !== previousActivity
                    val windowInOrientation =
                        decor != null &&
                            if (expectedOrientation == Configuration.ORIENTATION_PORTRAIT) {
                                decor.height > decor.width
                            } else {
                                decor.width > decor.height
                            }
                    val state =
                        "resumed=${activities.size}, recreationExpected=$recreationExpected, " +
                            "recreationComplete=$recreationComplete, changing=${activity?.isChangingConfigurations}, " +
                            "orientation=${config?.orientation}/$expectedOrientation, " +
                            "config=${config?.screenWidthDp}x${config?.screenHeightDp}dp, " +
                            "decor=${decor?.width}x${decor?.height}px, attached=${decor?.isAttachedToWindow}, " +
                            "laidOut=${decor?.isLaidOut}, windowInOrientation=$windowInOrientation, " +
                            "focus=${decor?.hasWindowFocus()}"
                    if (state != lastState) {
                        AppLog.i(TAG, state)
                        lastState = state
                    }
                    // Global input focus is independent of activity lifecycle and layout.
                    // Keep it in diagnostics, but do not block rotation readiness on it.
                    if (activity != null &&
                        recreationComplete &&
                        !activity.isChangingConfigurations &&
                        config?.orientation == expectedOrientation &&
                        decor?.isAttachedToWindow == true &&
                        decor.isLaidOut &&
                        windowInOrientation
                    ) {
                        displayArea = resolveScreenDisplayArea(config.screenWidthDp, config.screenHeightDp)
                    }
                }
                displayArea != null
            }
        } catch (timeout: ComposeTimeoutException) {
            throw AssertionError("Rotation to orientation $orientation timed out. Last state: $lastState", timeout)
        }

        composeRule.waitForIdle()
        val actualArea = checkNotNull(displayArea)
        val argument =
            if (expectedOrientation == Configuration.ORIENTATION_PORTRAIT) {
                "expectedPortraitLayout"
            } else {
                "expectedLandscapeLayout"
            }
        InstrumentationRegistry.getArguments().getString(argument)?.let { expected ->
            assertEquals("Unexpected layout for $argument", expected, actualArea.name)
        }
        return actualArea
    }
}
