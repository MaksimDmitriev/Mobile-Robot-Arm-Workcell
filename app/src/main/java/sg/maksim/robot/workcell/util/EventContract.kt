package sg.maksim.robot.workcell.util

import androidx.annotation.StringDef

internal object EventContract {
    const val EVENT_APP_START = "App start"
    const val EVENT_SCREEN_START = "Screen start"
    const val EVENT_SCREEN_STOP = "Screen stop"
    const val EVENT_MANUAL_PRESSED = "Manual pressed"
    const val EVENT_AUTO_PRESSED = "Auto pressed"
    const val EVENT_SETTINGS_PRESSED = "Settings pressed"
    const val EVENT_CONNECT_PRESSED = "Connect pressed"

    const val SCREEN_MANUAL = "Manual"
    const val SCREEN_AUTO = "Auto"
    const val SCREEN_SETTINGS = "Settings"

    @StringDef(
        EVENT_APP_START,
        EVENT_SCREEN_START,
        EVENT_SCREEN_STOP,
        EVENT_MANUAL_PRESSED,
        EVENT_AUTO_PRESSED,
        EVENT_SETTINGS_PRESSED,
        EVENT_CONNECT_PRESSED,
    )
    @Retention(AnnotationRetention.SOURCE)
    annotation class EventName

    @StringDef(SCREEN_MANUAL, SCREEN_AUTO, SCREEN_SETTINGS)
    @Retention(AnnotationRetention.SOURCE)
    annotation class ScreenName
}
