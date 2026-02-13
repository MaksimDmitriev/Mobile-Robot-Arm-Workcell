package sg.maksim.robot.workcell

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmokeInstrumentedTest {
    @Test
    fun appContext_usesExpectedPackageName() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext

        assertEquals("sg.maksim.robot.workcell", appContext.packageName)
    }
}
