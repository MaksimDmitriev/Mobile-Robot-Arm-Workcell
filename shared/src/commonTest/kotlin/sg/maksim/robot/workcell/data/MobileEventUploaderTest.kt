package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import sg.maksim.robot.workcell.domain.model.MobileEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MobileEventUploaderTest {
    @Test
    fun `posts event arrays with string parameters null values or an empty object`() =
        runTest {
            var dashboard = "http://10.0.2.2:3001/"
            val urls = mutableListOf<String>()
            val bodies = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    assertEquals(HttpMethod.Post, request.method)
                    assertEquals("application/json", request.body.contentType?.withoutParameters().toString())
                    urls += request.url.toString()
                    bodies += request.body.toByteArray().decodeToString()
                    respond("""{"saved":1,"skipped":0}""", HttpStatusCode.Created)
                }
            MobileEventUploader({ dashboard }, HttpClient(engine)).use {
                assertTrue(it.upload(event.copy(event = "APP_START", params = emptyMap())))
                dashboard = "http://192.168.1.4:3001"
                assertTrue(it.upload(event))
                assertTrue(it.upload(event.copy(event = "REQUEST", params = mapOf("body" to null))))
            }

            assertEquals(
                listOf("http://10.0.2.2:3001/api/events", "http://192.168.1.4:3001/api/events", "http://192.168.1.4:3001/api/events"),
                urls,
            )
            assertEquals(
                listOf(
                    """[{"clientEventId":"$EVENT_ID","occurredAt":"$OCCURRED_AT","event":"APP_START","params":{}}]""",
                    """[{"clientEventId":"$EVENT_ID","occurredAt":"$OCCURRED_AT","event":"SCREEN_START","params":{"screen":"Manual"}}]""",
                    """[{"clientEventId":"$EVENT_ID","occurredAt":"$OCCURRED_AT","event":"REQUEST","params":{"body":null}}]""",
                ).map(robotJson::parseToJsonElement),
                bodies.map(robotJson::parseToJsonElement),
            )
        }

    @Test
    fun `reports a rejected event as unsuccessful`() =
        runTest {
            val engine = MockEngine { respond("Invalid payload", HttpStatusCode.BadRequest) }
            MobileEventUploader({ "http://10.0.2.2:3001" }, HttpClient(engine)).use {
                assertFalse(it.upload(event))
            }
        }

    private val event = MobileEvent(EVENT_ID, OCCURRED_AT, "SCREEN_START", mapOf("screen" to "Manual"))

    private companion object {
        const val EVENT_ID = "c93f94a4-3a7c-4d20-8d0f-8f3d1ed88c01"
        const val OCCURRED_AT = "2026-11-21T01:00:00.123Z"
    }
}
