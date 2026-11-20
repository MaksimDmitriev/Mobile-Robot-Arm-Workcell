package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.builtins.ListSerializer
import sg.maksim.robot.workcell.domain.model.CrashPlatform
import sg.maksim.robot.workcell.domain.model.CrashReport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrashReportUploaderImplTest {
    private val store = InMemoryCrashReportStore()
    private val requests = mutableListOf<HttpRequestData>()
    private val sentBatches = mutableListOf<List<String>>()
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun `sends reports in batches of ten and deletes every sent report`() =
        runTest {
            saveReports(count = 25)

            val result = upload { respondSaved() }

            assertEquals(listOf(10, 10, 5), sentBatches.map { it.size })
            assertEquals(CrashUploadResult(saved = 25, skipped = 0, remaining = 0, error = null), result)
            assertTrue(store.loadAll().isEmpty())
        }

    @Test
    fun `posts a JSON array to the crashes endpoint`() =
        runTest {
            saveReports(count = 1)

            upload { respondSaved() }

            val request = requests.single()
            assertEquals("POST http://10.0.2.2:3001/api/crashes", "${request.method.value} ${request.url}")
            assertEquals("application/json", request.body.contentType?.withoutParameters().toString())
            assertEquals(listOf("report-0"), sentBatches.single())
        }

    @Test
    fun `counts reports the server already had`() =
        runTest {
            saveReports(count = 3)

            val result = upload { respond("""{"saved":1,"skipped":2}""", headers = jsonHeaders) }

            assertEquals(CrashUploadResult(saved = 1, skipped = 2, remaining = 0, error = null), result)
        }

    @Test
    fun `stops at a rejected batch and keeps it and every later report`() =
        runTest {
            saveReports(count = 25)

            val result =
                upload {
                    if (sentBatches.size == 1) {
                        respondSaved()
                    } else {
                        respond("""{"message":["crashes[0].platform must be Android or iOS."]}""", HttpStatusCode.BadRequest)
                    }
                }

            assertEquals(2, sentBatches.size)
            assertEquals(10, result.saved)
            assertEquals(15, result.remaining)
            assertTrue(result.error!!.startsWith("HTTP 400: "))
            assertEquals(15, store.loadAll().size)
        }

    @Test
    fun `keeps every report when the server cannot be reached`() =
        runTest {
            saveReports(count = 12)

            val result = upload { throw IOException("Failed to connect to /10.0.2.2:3001") }

            assertEquals(1, requests.size)
            assertEquals(
                CrashUploadResult(saved = 0, skipped = 0, remaining = 12, error = "Failed to connect to /10.0.2.2:3001"),
                result,
            )
            assertEquals(12, store.loadAll().size)
        }

    @Test
    fun `sends nothing when there are no reports`() =
        runTest {
            val result = upload { respondSaved() }

            assertTrue(requests.isEmpty())
            assertEquals(CrashUploadResult(saved = 0, skipped = 0, remaining = 0, error = null), result)
        }

    private suspend fun upload(respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): CrashUploadResult {
        val engine =
            MockEngine { request ->
                requests += request
                val body = request.body.toByteArray().decodeToString()
                sentBatches += robotJson.decodeFromString(ListSerializer(CrashReport.serializer()), body).map { it.clientReportId }
                respond(request)
            }
        return CrashReportUploaderImpl(
            store,
            { "http://10.0.2.2:3001/" },
            HttpClient(engine) { configureRobotClient() },
        ).use { it.uploadPending() }
    }

    private fun MockRequestHandleScope.respondSaved(): HttpResponseData =
        respond("""{"saved":${sentBatches.last().size},"skipped":0}""", HttpStatusCode.Created, jsonHeaders)

    private fun saveReports(count: Int) {
        repeat(count) { index -> store.save(report(id = "report-$index")) }
    }

    private fun report(id: String) =
        CrashReport(
            clientReportId = id,
            platform = CrashPlatform.ANDROID,
            appId = "sg.maksim.robot.workcell",
            appVersion = "1.0",
            buildType = "debug",
            deviceModel = "Google Pixel 9",
            osVersion = "Android 16 (SDK 36)",
            thread = "main (state=RUNNABLE, daemon=false)",
            stackTrace = "java.lang.IllegalStateException: Test crash",
            occurredAt = "2026-11-19T01:10:14.123Z",
        )

    /** Keeps reports in memory, in the order they were saved. */
    private class InMemoryCrashReportStore : CrashReportStore {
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
