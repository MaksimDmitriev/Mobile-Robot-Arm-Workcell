package sg.maksim.robot.workcell.data

import sg.maksim.robot.workcell.domain.model.CrashReport

/** Keeps crash reports on the device until they are sent. */
interface CrashReportStore {
    /** Saves [report] after [CrashReport.normalized]. */
    fun save(report: CrashReport)

    /** Returns the saved reports, newest first. */
    fun loadAll(): List<CrashReport>

    /** Deletes [reports], matched by [CrashReport.clientReportId]. */
    fun delete(reports: List<CrashReport>)

    companion object {
        /** Name of the folder, inside the app's private files folder, that holds the reports. */
        const val DIRECTORY_NAME = "crash_reports"
    }
}
