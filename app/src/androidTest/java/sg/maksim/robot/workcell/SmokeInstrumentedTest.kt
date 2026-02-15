package sg.maksim.robot.workcell

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import sg.maksim.robot.workcell.ui.view.main.RoboPilotActivity

@RunWith(AndroidJUnit4::class)
class SmokeInstrumentedTest {

    @Test
    fun appContext_usesExpectedPackageName() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext

        assertEquals("sg.maksim.robot.workcell", appContext.packageName)
    }

    @Test
    fun sample_test() {
        ActivityScenario.launch(RoboPilotActivity::class.java).use { scenario ->
            var requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

            scenario.onActivity { activity ->
                val isPortrait =
                    activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
                requestedOrientation =
                    if (isPortrait) {
                        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                activity.requestedOrientation = requestedOrientation
            }

            scenario.onActivity { activity ->
                assertTrue(
                    activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ||
                        activity.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
                )
                assertEquals(requestedOrientation, activity.requestedOrientation)
            }
        }
    }
}
