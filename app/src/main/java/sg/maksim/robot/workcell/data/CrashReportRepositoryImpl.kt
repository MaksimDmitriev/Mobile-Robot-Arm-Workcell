package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.data.source.CrashReportDataSource
import sg.maksim.robot.workcell.domain.model.CrashReport
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CrashReportRepositoryImpl
    @Inject
    constructor(
        private val crashReportDataSource: CrashReportDataSource,
    ) : CrashReportRepository {
        override fun observePendingCrashReports(): Flow<List<CrashReport>> {
            return crashReportDataSource.observePendingCrashReports()
        }

        override suspend fun reportPendingCrashReports() {
            crashReportDataSource.reportPendingCrashReports()
        }
    }
