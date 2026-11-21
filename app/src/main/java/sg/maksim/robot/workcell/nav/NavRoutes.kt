package sg.maksim.robot.workcell.nav

import sg.maksim.robot.workcell.util.EventContract

enum class NavRoutes(
    @param:EventContract.ScreenName
    @get:EventContract.ScreenName
    val screenName: String,
) {
    MANUAL_CONTROL(EventContract.SCREEN_MANUAL),
    AUTO_CONTROL(EventContract.SCREEN_AUTO),
    SETTINGS(EventContract.SCREEN_SETTINGS),
}
