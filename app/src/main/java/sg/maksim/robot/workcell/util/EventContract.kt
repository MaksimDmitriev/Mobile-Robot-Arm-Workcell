package sg.maksim.robot.workcell.util

import androidx.annotation.StringDef

internal object EventContract {
    const val EVENT_APP_START = "APP_START"
    const val EVENT_SCREEN_START = "SCREEN_START"
    const val EVENT_SCREEN_STOP = "SCREEN_STOP"
    const val EVENT_MANUAL_PRESSED = "MANUAL_PRESSED"
    const val EVENT_AUTO_PRESSED = "AUTO_PRESSED"
    const val EVENT_SETTINGS_PRESSED = "SETTINGS_PRESSED"
    const val EVENT_CONNECT_PRESSED = "CONNECT_PRESSED"
    const val EVENT_REQUEST = "REQUEST"
    const val EVENT_RESPONSE = "RESPONSE"

    const val PARAM_REQUEST_ID = "request_id"
    const val PARAM_ENDPOINT = "endpoint"
    const val PARAM_BODY = "body"
    const val PARAM_STATUS = "status"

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
        EVENT_REQUEST,
        EVENT_RESPONSE,
    )
    @Retention(AnnotationRetention.SOURCE)
    annotation class EventName

    @StringDef(SCREEN_MANUAL, SCREEN_AUTO, SCREEN_SETTINGS)
    @Retention(AnnotationRetention.SOURCE)
    annotation class ScreenName
}
