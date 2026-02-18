package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sg.maksim.robot.workcell.data.source.CrashReportDataSource
import sg.maksim.robot.workcell.domain.model.CrashReport

class CrashReportRepositoryImplTest {
    @Test
    fun observePendingCrashReports_delegatesToDataSource() =
        runBlocking {
            val expectedReports = listOf(CrashReport(id = "crash_1.txt", content = "stacktrace"))
            val dataSource = FakeCrashReportDataSource(initial = expectedReports)
            val repository = CrashReportRepositoryImpl(crashReportDataSource = dataSource)

            val reports = repository.observePendingCrashReports().first()

            assertEquals(expectedReports, reports)
        }

    @Test
    fun reportPendingCrashReports_delegatesToDataSource() =
        runBlocking {
            val dataSource =
                FakeCrashReportDataSource(
                    initial = listOf(CrashReport(id = "crash_1.txt", content = "stacktrace")),
                )
            val repository = CrashReportRepositoryImpl(crashReportDataSource = dataSource)

            repository.reportPendingCrashReports()

            assertTrue(dataSource.wasReportCalled)
        }

    private class FakeCrashReportDataSource(
        initial: List<CrashReport>,
    ) : CrashReportDataSource {
        private val state = MutableStateFlow(initial)

        var wasReportCalled: Boolean = false
            private set

        override fun observePendingCrashReports(): Flow<List<CrashReport>> = state

        override suspend fun reportPendingCrashReports() {
            wasReportCalled = true
            state.value = emptyList()
        }
    }
}
