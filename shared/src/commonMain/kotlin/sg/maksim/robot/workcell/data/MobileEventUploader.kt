package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import sg.maksim.robot.workcell.domain.model.MobileEvent

private const val EVENTS_ENDPOINT = "/api/events"

class MobileEventUploader internal constructor(
    private val serverUrl: suspend () -> String,
    private val client: HttpClient,
) : AutoCloseable {
    constructor(serverUrl: suspend () -> String) : this(serverUrl, createPlatformHttpClient())

    suspend fun upload(event: MobileEvent): Boolean {
        val url = serverUrl().trimEnd('/') + EVENTS_ENDPOINT
        val response =
            client.post(url) {
                contentType(ContentType.Application.Json)
                setBody(robotJson.encodeToString(listOf(event)))
            }
        return response.status.isSuccess()
    }

    override fun close() {
        client.close()
    }
}
