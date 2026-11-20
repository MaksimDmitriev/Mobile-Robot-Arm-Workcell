package sg.maksim.robot.workcell.data

/** Sends the crash reports saved on the device to the web dashboard. */
interface CrashReportUploader {
    /**
     * Sends every saved report and deletes the ones the server accepted.
     * Failures are returned in [CrashUploadResult.error], never thrown, so the next app start can try again.
     */
    suspend fun uploadPending(): CrashUploadResult
}

data class CrashUploadResult(
    /** Reports the server stored. */
    val saved: Int,
    /** Reports the server already had, for example from an earlier attempt. */
    val skipped: Int,
    /** Reports still on the device because sending stopped early. */
    val remaining: Int,
    /** Why sending stopped, or null when every report was sent. */
    val error: String?,
)
