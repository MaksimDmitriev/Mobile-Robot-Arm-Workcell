package sg.maksim.robot.workcell.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mockStatic
import sg.maksim.robot.workcell.domain.model.CrashPlatform
import sg.maksim.robot.workcell.domain.model.CrashReport

class CrashReportDataSourceImplTest {
    @Test
    fun `observePendingCrashReports emits the reports from the store`() =
        runBlocking {
            val store = FakeCrashReportStore()
            store.save(report(id = "newer"))
            store.save(report(id = "older"))

            val dataSource = CrashReportDataSourceImpl(store = store)

            val reportIds = dataSource.observePendingCrashReports().first().map { it.clientReportId }

            assertEquals(listOf("newer", "older"), reportIds)
        }

    @Test
    fun `reportPendingCrashReports with no reports keeps pending list empty`() =
        runBlocking {
            val dataSource = CrashReportDataSourceImpl(store = FakeCrashReportStore())

            dataSource.reportPendingCrashReports()

            assertTrue(dataSource.observePendingCrashReports().first().isEmpty())
        }

    @Test
    fun `reportPendingCrashReports reports every pending report and clears pending reports`() =
        runBlocking(Dispatchers.IO) {
            val store = FakeCrashReportStore()
            store.save(report(id = "first"))
            store.save(report(id = "second"))
            val dataSource = CrashReportDataSourceImpl(store = store)
            assertEquals(2, dataSource.observePendingCrashReports().first().size)

            // Static mocks are thread-local, so run on the same dispatcher as reporting.
            mockStatic(Log::class.java).use { log ->
                dataSource.reportPendingCrashReports()

                log.verify { Log.i("CrashReportDataSource", "Reporting crash report: first") }
                log.verify { Log.i("CrashReportDataSource", "Reporting crash report: second") }
                log.verifyNoMoreInteractions()
            }

            assertTrue(store.loadAll().isEmpty())
            assertTrue(dataSource.observePendingCrashReports().first().isEmpty())
        }

    @Test
    fun `reportPendingCrashReports preserves and loads reports saved after pending reports were loaded`() =
        runBlocking(Dispatchers.IO) {
            val store = FakeCrashReportStore()
            store.save(report(id = "pending"))
            val dataSource = CrashReportDataSourceImpl(store = store)
            val newReport = report(id = "new")
            store.save(newReport)

            // Static mocks are thread-local, so run on the same dispatcher as reporting.
            mockStatic(Log::class.java).use { log ->
                dataSource.reportPendingCrashReports()

                log.verify { Log.i("CrashReportDataSource", "Reporting crash report: pending") }
                log.verifyNoMoreInteractions()
            }

            assertEquals(listOf(newReport), store.loadAll())
            assertEquals(listOf(newReport), dataSource.observePendingCrashReports().first())
        }

    private fun report(id: String) =
        CrashReport(
            clientReportId = id,
            platform = CrashPlatform.ANDROID,
            appId = "sg.maksim.robot.workcell",
            appVersion = "1.0",
            buildType = "debug",
            deviceModel = "Google Pixel 8",
            osVersion = "Android 16 (SDK 36)",
            thread = "main (state=RUNNABLE, daemon=false)",
            stackTrace = "java.lang.IllegalStateException: Test crash",
            occurredAt = "2026-11-19T01:10:14.123Z",
        )

    /** Keeps reports in memory, in the order they were saved. */
    private class FakeCrashReportStore : CrashReportStore {
        private val reports = mutableListOf<CrashReport>()

        override fun save(report: CrashReport) {
            reports += report
        }

        override fun loadAll(): List<CrashReport> = reports.toList()

        override fun delete(reports: List<CrashReport>) {
            val ids = reports.map { it.clientReportId }.toSet()
            this.reports.removeAll { it.clientReportId in ids }
        }
    }
}
