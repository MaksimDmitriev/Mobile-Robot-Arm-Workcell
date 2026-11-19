package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.CrashPlatform
import sg.maksim.robot.workcell.domain.model.CrashReport

class CrashReportRepositoryImplTest {
    @Test
    fun `observePendingCrashReports delegates to data source`() =
        runBlocking {
            val expectedReports = listOf(sampleReport())
            val dataSource = FakeCrashReportDataSource(initial = expectedReports)
            val repository = CrashReportRepositoryImpl(crashReportDataSource = dataSource)

            val reports = repository.observePendingCrashReports().first()

            assertEquals(expectedReports, reports)
        }

    @Test
    fun `reportPendingCrashReports delegates to data source`() =
        runBlocking {
            val dataSource =
                FakeCrashReportDataSource(
                    initial = listOf(sampleReport()),
                )
            val repository = CrashReportRepositoryImpl(crashReportDataSource = dataSource)

            repository.reportPendingCrashReports()

            assertTrue(dataSource.wasReportCalled)
        }

    private fun sampleReport() =
        CrashReport(
            clientReportId = "3f6c0d2e-8b1a-4c5d-9e7f-0a1b2c3d4e5f",
            platform = CrashPlatform.ANDROID,
            appId = "sg.maksim.robot.workcell",
            appVersion = "1.0",
            buildType = "debug",
            deviceModel = "Google Pixel 8",
            osVersion = "Android 16 (SDK 36)",
            thread = "main (state=RUNNABLE, daemon=false)",
            stackTrace = "stacktrace",
            occurredAt = "2026-11-19T01:10:14.123Z",
        )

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
