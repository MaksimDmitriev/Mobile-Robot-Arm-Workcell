package sg.maksim.robot.workcell.domain.repository

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.CrashReport

interface CrashReportRepository {
    fun observePendingCrashReports(): Flow<List<CrashReport>>

    suspend fun reportPendingCrashReports()
}
