package sg.maksim.robot.workcell.data

import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import sg.maksim.robot.workcell.domain.model.CrashReport
import sg.maksim.robot.workcell.util.CRASH_REPORTS_DIR_NAME
import java.io.File
import kotlin.io.path.createTempDirectory

private const val OLD_FILE_LAST_MODIFIED = 1_000L
private const val NEW_FILE_LAST_MODIFIED = 2_000L

class CrashReportDataSourceImplTest {
    @Test
    fun `observePendingCrashReports loads reports sorted by last modified descending`() =
        runBlocking {
            val filesDir = createTempDirectory(prefix = "crash_reports_test_").toFile()
            try {
                val reportsDir = File(filesDir, CRASH_REPORTS_DIR_NAME).apply { mkdirs() }
                val older = File(reportsDir, "older.txt").apply { writeText("older") }
                val newer = File(reportsDir, "newer.txt").apply { writeText("newer") }
                older.setLastModified(OLD_FILE_LAST_MODIFIED)
                newer.setLastModified(NEW_FILE_LAST_MODIFIED)

                val dataSource = CrashReportDataSourceImpl(context = mockedContext(filesDir))

                val reportIds = dataSource.observePendingCrashReports().first().map { it.id }

                assertEquals(listOf("newer.txt", "older.txt"), reportIds)
            } finally {
                filesDir.deleteRecursively()
            }
        }

    @Test
    fun `reportPendingCrashReports with no files keeps pending list empty`() =
        runBlocking {
            val filesDir = createTempDirectory(prefix = "crash_reports_test_").toFile()
            try {
                val dataSource = CrashReportDataSourceImpl(context = mockedContext(filesDir))

                dataSource.reportPendingCrashReports()

                assertTrue(dataSource.observePendingCrashReports().first().isEmpty())
            } finally {
                filesDir.deleteRecursively()
            }
        }

    @Test
    fun `deleteReportedFiles removes only matching report ids`() {
        val filesDir = createTempDirectory(prefix = "crash_reports_test_").toFile()
        try {
            val reportsDir = File(filesDir, CRASH_REPORTS_DIR_NAME).apply { mkdirs() }
            File(reportsDir, "keep.txt").writeText("keep")
            File(reportsDir, "delete.txt").writeText("delete")
            val dataSource = CrashReportDataSourceImpl(context = mockedContext(filesDir))

            invokeDeleteReportedFiles(
                dataSource = dataSource,
                reports = listOf(CrashReport(id = "delete.txt", content = "delete")),
            )

            assertEquals(listOf("keep.txt"), reportsDir.listFiles()?.map { it.name }?.sorted())
        } finally {
            filesDir.deleteRecursively()
        }
    }

    private fun invokeDeleteReportedFiles(
        dataSource: CrashReportDataSourceImpl,
        reports: List<CrashReport>,
    ) {
        val method =
            CrashReportDataSourceImpl::class.java.getDeclaredMethod(
                "deleteReportedFiles",
                List::class.java,
            )
        method.isAccessible = true
        method.invoke(dataSource, reports)
    }

    private fun mockedContext(filesDirectory: File): Context {
        val context = mock(Context::class.java)
        `when`(context.filesDir).thenReturn(filesDirectory)
        return context
    }
}
