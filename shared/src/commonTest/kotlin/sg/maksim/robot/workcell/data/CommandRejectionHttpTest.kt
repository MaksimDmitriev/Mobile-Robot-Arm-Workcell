package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class CommandRejectionHttpTest {
    private val settings = RobotConnectionSettings("10.0.0.8", 8123)
    private val headers = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun invalidAngleBatchIsACommandRejection() =
        runTest {
            val engine = MockEngine { respond("""{"error":"Invalid angles"}""", HttpStatusCode.BadRequest, headers) }
            source(engine).use {
                assertFailsWith<RobotCommandRejectedException> { it.setJointAngles(settings, mapOf("J6" to 0f)) }
            }
        }

    @Test
    fun missingCommandEndpointIsACommandRejection() =
        runTest {
            val engine = MockEngine { respond("""{"error":"Not found"}""", HttpStatusCode.NotFound, headers) }
            source(engine).use {
                assertFailsWith<RobotCommandRejectedException> { it.setJointAngles(settings, mapOf("J6" to 0f)) }
            }
        }

    @Test
    fun controllerTimeoutDoesNotClaimCommandWasRejected() =
        runTest {
            val engine =
                MockEngine {
                    respond("""{"error":"Controller request timed out"}""", HttpStatusCode.ServiceUnavailable, headers)
                }
            source(engine).use {
                val error = runCatching { it.setJointAngles(settings, mapOf("J6" to 0f)) }.exceptionOrNull()
                assertEquals(RobotApiException::class, error?.let { exception -> exception::class })
            }
        }

    @Test
    fun failedReadbackAfterAcknowledgmentDoesNotClaimCommandWasRejected() =
        runTest {
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/state") {
                        respond("""{"error":"Readback unavailable"}""", HttpStatusCode.Conflict, headers)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use {
                val error = runCatching { it.setJointAngles(settings, mapOf("J6" to 0f)) }.exceptionOrNull()
                assertIs<RobotApiException>(error)
                assertEquals(false, error is RobotCommandRejectedException)
            }
        }

    private fun source(engine: MockEngine) = RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() })
}
