package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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
                assertEquals(RobotApiException::class, error?.let { exception -> exception::class })
            }
        }

    @Test
    fun claimSendsBearerTokenAndReportsBusy() =
        runTest {
            val token = "a".repeat(64)
            val engine =
                MockEngine { request ->
                    assertEquals(HttpMethod.Post, request.method)
                    assertEquals("/control/claim", request.url.encodedPath)
                    assertEquals("Bearer $token", request.headers[HttpHeaders.Authorization])
                    respond("""{"error":"Robot is busy"}""", HttpStatusCode.Conflict, headers)
                }
            RobotJointDataSourceImpl(
                client = HttpClient(engine) { configureRobotClient() },
                pairingToken = { token },
            ).use {
                val failure = assertFailsWith<RobotCommandRejectedException> { it.claimControl(settings) }
                assertEquals("Robot is busy", failure.message)
            }
        }

    @Test
    fun forbiddenMovementReportsControlLost() =
        runTest {
            val engine = MockEngine { respond("""{"error":"Control lost"}""", HttpStatusCode.Forbidden, headers) }
            source(engine).use {
                assertFailsWith<RobotControlLostException> { it.setJointAngles(settings, mapOf("J6" to 0f)) }
            }
        }

    @Test
    fun forbiddenHeartbeatReportsControlLost() =
        runTest {
            val engine =
                MockEngine { request ->
                    assertEquals(HttpMethod.Get, request.method)
                    assertEquals("/control", request.url.encodedPath)
                    respond("""{"error":"Control lost"}""", HttpStatusCode.Forbidden, headers)
                }
            source(engine).use {
                assertFailsWith<RobotControlLostException> { it.hasControl(settings) }
            }
        }

    @Test
    fun forbiddenReadbackAfterAcknowledgmentReportsControlLost() =
        runTest {
            val engine =
                MockEngine { request ->
                    if (request.method == HttpMethod.Post) {
                        respond("", HttpStatusCode.NoContent)
                    } else {
                        assertEquals("/state", request.url.encodedPath)
                        respond("""{"error":"Control lost"}""", HttpStatusCode.Forbidden, headers)
                    }
                }
            source(engine).use {
                assertFailsWith<RobotControlLostException> { it.setJointAngles(settings, mapOf("J6" to 0f)) }
            }
        }

    private fun source(engine: MockEngine) = RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() })
}
