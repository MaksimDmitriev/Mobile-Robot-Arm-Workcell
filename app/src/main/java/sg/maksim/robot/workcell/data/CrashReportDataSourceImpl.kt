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
        private val uploader: CrashReportUploader,
    ) : CrashReportDataSource {
        private val pendingCrashReports = MutableStateFlow<List<CrashReport>>(emptyList())

        init {
            pendingCrashReports.value = store.loadAll()
        }

        override fun observePendingCrashReports(): Flow<List<CrashReport>> = pendingCrashReports.asStateFlow()

        override suspend fun reportPendingCrashReports() {
            withContext(Dispatchers.IO) {
                val result = uploader.uploadPending()
                if (result.error != null) {
                    AppLog.i(
                        TAG,
                        "Crash upload stopped: ${result.error}. Saved ${result.saved}, " +
                            "skipped ${result.skipped}, ${result.remaining} left for the next app start.",
                    )
                } else if (result.saved + result.skipped > 0) {
                    AppLog.i(TAG, "Crash upload finished: saved ${result.saved}, skipped ${result.skipped}.")
                }
                pendingCrashReports.value = store.loadAll()
            }
        }
    }
