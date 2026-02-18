package sg.maksim.robot.workcell.data.source

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.CrashReport

interface CrashReportDataSource {
    fun observePendingCrashReports(): Flow<List<CrashReport>>

    suspend fun reportPendingCrashReports()
}
