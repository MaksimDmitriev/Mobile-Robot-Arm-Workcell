package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import sg.maksim.robot.workcell.domain.model.CrashReport

/** The web dashboard accepts at most this many crashes per request. */
const val MAX_CRASHES_PER_REQUEST = 10

private const val CRASHES_PATH = "/api/crashes"

/**
 * Posts saved reports to `<serverUrl>/api/crashes` as JSON arrays of up to [MAX_CRASHES_PER_REQUEST],
 * one request after another. A batch's files are deleted only after the server accepts it.
 * Sending stops at the first failure and the rest stay saved. Owns its HTTP client.
 */
class CrashReportUploaderImpl internal constructor(
    private val store: CrashReportStore,
    private val serverUrl: String,
    private val client: HttpClient,
) : CrashReportUploader,
    AutoCloseable {
    constructor(store: CrashReportStore, serverUrl: String) : this(store, serverUrl, createPlatformHttpClient())

    // An upload at app start and one from the Report button never run at the same time.
    private val mutex = Mutex()

    override suspend fun uploadPending(): CrashUploadResult =
        mutex.withLock {
            val batches = store.loadAll().chunked(MAX_CRASHES_PER_REQUEST)
            var saved = 0
            var skipped = 0
            for ((index, batch) in batches.withIndex()) {
                when (val outcome = send(batch)) {
                    is BatchOutcome.Accepted -> {
                        saved += outcome.saved
                        skipped += outcome.skipped
                    }
                    is BatchOutcome.Failed -> {
                        val remaining = batches.drop(index).sumOf { it.size }
                        return@withLock CrashUploadResult(saved, skipped, remaining, outcome.error)
                    }
                }
            }
            CrashUploadResult(saved, skipped, remaining = 0, error = null)
        }

    override fun close() {
        client.close()
    }

    private suspend fun send(batch: List<CrashReport>): BatchOutcome {
        val (status, body) =
            try {
                val response =
                    client.post(serverUrl.trimEnd('/') + CRASHES_PATH) {
                        contentType(ContentType.Application.Json)
                        setBody(robotJson.encodeToString(ListSerializer(CrashReport.serializer()), batch))
                    }
                response.status to response.bodyAsText()
            } catch (exception: IOException) {
                return BatchOutcome.Failed(exception.message ?: exception.toString())
            }
        return if (status.isSuccess()) {
            store.delete(batch)
            // The server answers {"saved":n,"skipped":m}. The batch is already stored,
            // so an unexpected body only affects the counts.
            val counts =
                runCatching { robotJson.decodeFromString<CrashUploadResponse>(body) }
                    .getOrElse { CrashUploadResponse(saved = batch.size, skipped = 0) }
            BatchOutcome.Accepted(counts.saved, counts.skipped)
        } else {
            BatchOutcome.Failed("HTTP ${status.value}: $body")
        }
    }
}

private sealed interface BatchOutcome {
    data class Accepted(
        val saved: Int,
        val skipped: Int,
    ) : BatchOutcome

    data class Failed(
        val error: String,
    ) : BatchOutcome
}

@Serializable
private data class CrashUploadResponse(
    val saved: Int,
    val skipped: Int,
)
