package sg.maksim.robot.workcell

import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.util.TypedValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import sg.maksim.robot.workcell.ui.view.main.WorkcellActivity
import androidx.core.splashscreen.R as SplashR

private const val SLATE_50 = 0xFFF8FAFC.toInt()
private const val SLATE_950 = 0xFF0F1419.toInt()

/**
 * Guards the splash wiring (issue #88). A broken link here hides the splash without failing any UI test.
 */
@RunWith(AndroidJUnit4::class)
class SplashScreenThemeTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun launcher_activity_starts_with_the_splash_theme() {
        val info = context.packageManager.getActivityInfo(ComponentName(context, WorkcellActivity::class.java), 0)

        assertEquals(R.style.Theme_MyApplication_Starting, info.themeResource)
    }

    @Test
    fun splash_theme_uses_the_slots_mark_and_hands_off_to_the_app_theme() {
        val theme = context.resources.newTheme().apply { applyStyle(R.style.Theme_MyApplication_Starting, true) }

        assertEquals(R.drawable.ic_splash_mark, theme.reference(SplashR.attr.windowSplashScreenAnimatedIcon))
        assertEquals(R.color.splash_background, theme.reference(SplashR.attr.windowSplashScreenBackground))
        assertEquals(R.style.Theme_MyApplication, theme.reference(SplashR.attr.postSplashScreenTheme))
    }

    @Test
    fun splash_background_follows_light_and_dark_theme() {
        assertEquals(SLATE_50, context.withNightMode(Configuration.UI_MODE_NIGHT_NO).getColor(R.color.splash_background))
        assertEquals(SLATE_950, context.withNightMode(Configuration.UI_MODE_NIGHT_YES).getColor(R.color.splash_background))
    }

    private fun android.content.res.Resources.Theme.reference(attr: Int): Int {
        val value = TypedValue()
        check(resolveAttribute(attr, value, false)) { "Attribute ${context.resources.getResourceName(attr)} not set" }
        return value.data
    }

    private fun Context.withNightMode(nightMode: Int): Context {
        val config = Configuration(resources.configuration)
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
        return createConfigurationContext(config)
    }
}
