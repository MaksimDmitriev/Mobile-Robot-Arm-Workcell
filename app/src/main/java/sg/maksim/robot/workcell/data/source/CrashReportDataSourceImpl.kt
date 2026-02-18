package sg.maksim.robot.workcell.data.source

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import sg.maksim.robot.workcell.domain.model.CrashReport
import sg.maksim.robot.workcell.util.AppLog
import sg.maksim.robot.workcell.util.CRASH_REPORTS_DIR_NAME
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "CrashReportDataSource"

@Singleton
class CrashReportDataSourceImpl
    @Inject
    constructor(
        private val context: Context,
    ) : CrashReportDataSource {
        private val pendingCrashReports = MutableStateFlow<List<CrashReport>>(emptyList())

        init {
            pendingCrashReports.value = loadCrashReports()
        }

        override fun observePendingCrashReports(): Flow<List<CrashReport>> = pendingCrashReports.asStateFlow()

        override suspend fun reportPendingCrashReports() {
            withContext(Dispatchers.IO) {
                val reports = pendingCrashReports.value
                if (reports.isEmpty()) {
                    return@withContext
                }

                reports.forEach { report ->
                    // Placeholder for real backend submission.
                    AppLog.i(TAG, "Reporting crash report: ${report.id}")
                }
                deleteReportedFiles(reports)
                pendingCrashReports.value = loadCrashReports()
            }
        }

        private fun crashReportsDir(): File = File(context.filesDir, CRASH_REPORTS_DIR_NAME)

        private fun loadCrashReports(): List<CrashReport> {
            val files = crashReportsDir().listFiles()?.filter { it.isFile } ?: return emptyList()
            return files
                .sortedByDescending { it.lastModified() }
                .mapNotNull { file ->
                    runCatching {
                        CrashReport(
                            id = file.name,
                            content = file.readText(),
                        )
                    }.getOrNull()
                }
        }

        private fun deleteReportedFiles(reports: List<CrashReport>) {
            val reportIds = reports.asSequence().map { it.id }.toSet()
            crashReportsDir()
                .listFiles()
                ?.asSequence()
                ?.filter { it.isFile && reportIds.contains(it.name) }
                ?.forEach { it.delete() }
        }
    }
