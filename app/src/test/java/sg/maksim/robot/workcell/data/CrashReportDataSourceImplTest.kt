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

            val dataSource = CrashReportDataSourceImpl(store = store, uploader = FakeCrashReportUploader(store))

            val reportIds = dataSource.observePendingCrashReports().first().map { it.clientReportId }

            assertEquals(listOf("newer", "older"), reportIds)
        }

    @Test
    fun `reportPendingCrashReports with no reports keeps pending list empty and logs nothing`() =
        runBlocking(Dispatchers.IO) {
            val store = FakeCrashReportStore()
            val dataSource = CrashReportDataSourceImpl(store = store, uploader = FakeCrashReportUploader(store))

            // Static mocks are thread-local, so run on the same dispatcher as reporting.
            mockStatic(Log::class.java).use { log ->
                dataSource.reportPendingCrashReports()

                log.verifyNoInteractions()
            }

            assertTrue(dataSource.observePendingCrashReports().first().isEmpty())
        }

    @Test
    fun `reportPendingCrashReports uploads pending reports and clears pending reports`() =
        runBlocking(Dispatchers.IO) {
            val store = FakeCrashReportStore()
            store.save(report(id = "first"))
            store.save(report(id = "second"))
            val dataSource = CrashReportDataSourceImpl(store = store, uploader = FakeCrashReportUploader(store))
            assertEquals(2, dataSource.observePendingCrashReports().first().size)

            mockStatic(Log::class.java).use { log ->
                dataSource.reportPendingCrashReports()

                log.verify { Log.i("CrashReportDataSource", "Crash upload finished: saved 2, skipped 0.") }
                log.verifyNoMoreInteractions()
            }

            assertTrue(store.loadAll().isEmpty())
            assertTrue(dataSource.observePendingCrashReports().first().isEmpty())
        }

    @Test
    fun `reportPendingCrashReports keeps reports when the upload fails and shows reports saved since loading`() =
        runBlocking(Dispatchers.IO) {
            val store = FakeCrashReportStore()
            store.save(report(id = "pending"))
            val uploader = FakeCrashReportUploader(store, error = "Failed to connect to /10.0.2.2:3001")
            val dataSource = CrashReportDataSourceImpl(store = store, uploader = uploader)
            store.save(report(id = "new"))

            mockStatic(Log::class.java).use { log ->
                dataSource.reportPendingCrashReports()

                log.verify {
                    Log.w(
                        "CrashReportDataSource",
                        "Crash upload stopped: Failed to connect to /10.0.2.2:3001. Saved 0, skipped 0, " +
                            "2 left for the next app start.",
                    )
                }
                log.verifyNoMoreInteractions()
            }

            val pendingIds = dataSource.observePendingCrashReports().first().map { it.clientReportId }
            assertEquals(listOf("pending", "new"), pendingIds)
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

    /** Sends every report, or none when [error] is set, the way the real uploader reports its result. */
    private class FakeCrashReportUploader(
        private val store: CrashReportStore,
        private val error: String? = null,
    ) : CrashReportUploader {
        override suspend fun uploadPending(): CrashUploadResult {
            val reports = store.loadAll()
            if (error != null) {
                return CrashUploadResult(saved = 0, skipped = 0, remaining = reports.size, error = error)
            }
            store.delete(reports)
            return CrashUploadResult(saved = reports.size, skipped = 0, remaining = 0, error = null)
        }
    }
}
