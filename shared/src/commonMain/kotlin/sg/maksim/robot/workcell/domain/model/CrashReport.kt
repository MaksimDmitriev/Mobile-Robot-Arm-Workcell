package sg.maksim.robot.workcell.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One crash in the JSON format the web dashboard accepts (`POST /api/crashes`).
 * The field names match the dashboard's `crashes` table.
 */
@Serializable
data class CrashReport(
    /** A UUID created when the crash happens. The server skips a report it already has. */
    val clientReportId: String,
    val platform: CrashPlatform,
    val appId: String,
    val appVersion: String,
    /** The build type, for example `debug` or `release`. */
    val buildType: String,
    val deviceModel: String,
    val osVersion: String,
    val thread: String,
    val stackTrace: String,
    /** ISO 8601 in UTC with milliseconds, for example `2026-11-19T01:10:14.123Z`. */
    val occurredAt: String,
) {
    /**
     * Replaces blank text with [NO_DATA] and cuts the stack trace to the server's limit.
     * The server rejects a whole batch if one report breaks a limit.
     */
    fun normalized(): CrashReport =
        copy(
            appId = appId.orNoData(),
            appVersion = appVersion.orNoData(),
            deviceModel = deviceModel.orNoData(),
            osVersion = osVersion.orNoData(),
            thread = thread.orNoData(),
            stackTrace = stackTrace.orNoData().take(MAX_STACK_TRACE_LENGTH),
        )

    companion object {
        const val NO_DATA = "No data"

        // Keep this equal to the limit in the dashboard's crashes table.
        const val MAX_STACK_TRACE_LENGTH = 5_000

        private fun String.orNoData(): String = ifBlank { NO_DATA }
    }
}

@Serializable
enum class CrashPlatform {
    @SerialName("Android")
    ANDROID,

    @SerialName("iOS")
    IOS,
}
