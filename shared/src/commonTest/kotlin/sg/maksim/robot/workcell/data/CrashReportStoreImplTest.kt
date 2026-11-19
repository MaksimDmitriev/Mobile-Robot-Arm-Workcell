package sg.maksim.robot.workcell.data

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readString
import kotlinx.io.writeString
import sg.maksim.robot.workcell.domain.model.CrashPlatform
import sg.maksim.robot.workcell.domain.model.CrashReport
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrashReportStoreImplTest {
    private val directory = Path(SystemTemporaryDirectory, "crash_store_test_${Random.nextLong().toULong()}")
    private val store = CrashReportStoreImpl(directory.toString())

    @AfterTest
    fun deleteDirectory() {
        if (SystemFileSystem.exists(directory)) {
            SystemFileSystem.list(directory).forEach { SystemFileSystem.delete(it) }
            SystemFileSystem.delete(directory)
        }
    }

    @Test
    fun `save writes one JSON file named with the time and the report id`() {
        store.save(report(id = "3f6c0d2e-8b1a-4c5d-9e7f-0a1b2c3d4e5f"))

        assertEquals(
            listOf("crash_2026-11-19_01-10-14-123_3f6c0d2e-8b1a-4c5d-9e7f-0a1b2c3d4e5f.json"),
            fileNames(),
        )
        val text = SystemFileSystem.source(SystemFileSystem.list(directory).single()).buffered().use { it.readString() }
        assertTrue(text.contains("\"clientReportId\":\"3f6c0d2e-8b1a-4c5d-9e7f-0a1b2c3d4e5f\""))
        assertTrue(text.contains("\"platform\":\"Android\""))
        assertTrue(text.contains("\"occurredAt\":\"2026-11-19T01:10:14.123Z\""))
    }

    @Test
    fun `reports from the same millisecond are kept in separate files`() {
        store.save(report(id = "first"))
        store.save(report(id = "second"))

        assertEquals(2, fileNames().size)
        assertEquals(setOf("first", "second"), store.loadAll().map { it.clientReportId }.toSet())
    }

    @Test
    fun `loadAll returns saved reports newest first`() {
        store.save(report(id = "older", occurredAt = "2026-11-19T01:10:14.123Z"))
        store.save(report(id = "newer", occurredAt = "2026-11-19T01:10:15.001Z"))

        assertEquals(listOf("newer", "older"), store.loadAll().map { it.clientReportId })
    }

    @Test
    fun `loadAll is empty when nothing was saved`() {
        assertTrue(store.loadAll().isEmpty())
    }

    @Test
    fun `loadAll skips other files and files that are not valid JSON`() {
        store.save(report(id = "valid"))
        writeFile("crash_old.txt", "=== Crash Report ===")
        writeFile("crash_broken.json", "{\"clientReportId\":")

        assertEquals(listOf("valid"), store.loadAll().map { it.clientReportId })
    }

    @Test
    fun `save replaces blank text with No data and cuts the stack trace to the server limit`() {
        store.save(report(id = "long", deviceModel = " ", stackTrace = "x".repeat(6_000)))

        val saved = store.loadAll().single()
        assertEquals(CrashReport.NO_DATA, saved.deviceModel)
        assertEquals(CrashReport.MAX_STACK_TRACE_LENGTH, saved.stackTrace.length)
    }

    @Test
    fun `delete removes only the given reports`() {
        store.save(report(id = "keep"))
        store.save(report(id = "delete"))

        store.delete(listOf(report(id = "delete")))

        assertEquals(listOf("keep"), store.loadAll().map { it.clientReportId })
    }

    private fun fileNames(): List<String> = SystemFileSystem.list(directory).map { it.name }.sorted()

    private fun writeFile(
        name: String,
        text: String,
    ) {
        SystemFileSystem.sink(Path(directory, name)).buffered().use { it.writeString(text) }
    }

    private fun report(
        id: String,
        occurredAt: String = "2026-11-19T01:10:14.123Z",
        deviceModel: String = "Google Pixel 8",
        stackTrace: String = "java.lang.IllegalStateException: Test crash",
    ) = CrashReport(
        clientReportId = id,
        platform = CrashPlatform.ANDROID,
        appId = "sg.maksim.robot.workcell",
        appVersion = "1.0",
        buildType = "debug",
        deviceModel = deviceModel,
        osVersion = "Android 16 (SDK 36)",
        thread = "main (state=RUNNABLE, daemon=false)",
        stackTrace = stackTrace,
        occurredAt = occurredAt,
    )
}
