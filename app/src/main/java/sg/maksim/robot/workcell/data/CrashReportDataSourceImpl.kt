package sg.maksim.robot.workcell.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import sg.maksim.robot.workcell.domain.model.CrashReport
import sg.maksim.robot.workcell.util.AppLog
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "CrashReportDataSource"

@Singleton
class CrashReportDataSourceImpl
    @Inject
    constructor(
        private val store: CrashReportStore,
    ) : CrashReportDataSource {
        private val pendingCrashReports = MutableStateFlow<List<CrashReport>>(emptyList())

        init {
            pendingCrashReports.value = store.loadAll()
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
                    AppLog.i(TAG, "Reporting crash report: ${report.clientReportId}")
                }
                store.delete(reports)
                pendingCrashReports.value = store.loadAll()
            }
        }
    }
