package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalCoroutinesApi::class)
class EndEffectorHttpTest {
    private val settings = RobotConnectionSettings("10.0.0.8", 8123)
    private val position = EndEffectorPosition(-5.5f, 0f, 18.25f)
    private val headers = headersOf(HttpHeaders.ContentType, "application/json")
    private val state =
        """
        {"joints":{"J1":-3.0,"J3":-3.0,"J4":-3.0,"J5":-3.0,"J6":-3.0},
        "end_effector_position":{"x":-5.4,"y":0,"z":18.2}}
        """.trimIndent()

    @Test
    fun submitsFlatCoordinateBody() =
        runTest {
            var body = ""
            val engine =
                MockEngine { request ->
                    if (request.url.encodedPath == "/state") {
                        respond(state, headers = headers)
                    } else {
                        body = request.body.toByteArray().decodeToString()
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.setEndEffectorPosition(settings, position) }
            assertEquals("""{"x":-5.5,"y":0.0,"z":18.25}""", body)
        }

    @Test
    fun sendsToConfiguredPositionEndpointThenReadsState() =
        runTest {
            val requests = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    requests += "${request.method.value} ${request.url}"
                    if (request.url.encodedPath == "/state") {
                        respond(state, headers = headers)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.setEndEffectorPosition(settings, position) }
            assertEquals(listOf("POST http://10.0.0.8:8123/end-effector/position", "GET http://10.0.0.8:8123/state"), requests)
        }

    @Test
    fun returnsActualJointReadback() =
        runTest {
            val engine =
                MockEngine { request ->
                    if (request.url.encodedPath == "/state") {
                        respond(state, headers = headers)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { assertEquals(-3f, it.setEndEffectorPosition(settings, position).jointAnglesDegrees["J6"]) }
        }

    @Test
    fun returnsReportedPositionInsteadOfRequestedTarget() =
        runTest {
            val engine =
                MockEngine { request ->
                    if (request.url.encodedPath == "/state") {
                        respond(state, headers = headers)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use {
                assertEquals(EndEffectorPosition(-5.4f, 0f, 18.2f), it.setEndEffectorPosition(settings, position).endEffectorPosition)
            }
        }

    @Test
    fun readsStateImmediatelyAfterAcknowledgment() =
        runTest {
            var acknowledgedAt = 0L
            var readAt = 0L
            val engine =
                MockEngine { request ->
                    if (request.url.encodedPath == "/state") {
                        readAt = testScheduler.currentTime
                        respond(state, headers = headers)
                    } else {
                        delay(200)
                        acknowledgedAt = testScheduler.currentTime
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.setEndEffectorPosition(settings, position) }
            assertEquals(0L, readAt - acknowledgedAt)
        }

    @Test
    fun transportFailureAfterAcknowledgmentReportsReadbackFailure() =
        runTest {
            val message = "Localized readback failure"
            val engine =
                MockEngine { request ->
                    if (request.url.encodedPath == "/state") {
                        throw IOException("Software caused connection abort")
                    }
                    respond("", HttpStatusCode.NoContent)
                }
            RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() }, message).use {
                val error = assertFailsWith<IOException> { it.setEndEffectorPosition(settings, position) }
                assertEquals(message, error.message)
            }
        }

    @Test
    fun unreachableTargetIsNotRetriedOrReadBack() =
        runTest {
            var requests = 0
            val engine =
                MockEngine {
                    requests++
                    respond("""{"error":"unreachable"}""", HttpStatusCode.UnprocessableEntity, headers)
                }
            source(engine).use { runCatching { it.setEndEffectorPosition(settings, position) } }
            assertEquals(1, requests)
        }

    @Test
    fun unreachableTargetIsACommandRejection() =
        runTest {
            val engine =
                MockEngine {
                    respond("""{"error":"unreachable"}""", HttpStatusCode.UnprocessableEntity, headers)
                }
            source(engine).use {
                assertFailsWith<RobotCommandRejectedException> { it.setEndEffectorPosition(settings, position) }
            }
        }

    @Test
    fun cancellationPreventsReadback() =
        runTest {
            var requests = 0
            val received = CompletableDeferred<Unit>()
            val engine =
                MockEngine {
                    requests++
                    received.complete(Unit)
                    respond("", HttpStatusCode.NoContent)
                }
            source(engine).use {
                val command = launch { it.setEndEffectorPosition(settings, position) }
                received.await()
                runCurrent()
                command.cancelAndJoin()
            }
            assertEquals(1, requests)
        }

    @Test
    fun rejectsNon204AcknowledgmentWithoutReadback() =
        runTest {
            var requests = 0
            val engine =
                MockEngine {
                    requests++
                    respond("{}", headers = headers)
                }
            source(engine).use { runCatching { it.setEndEffectorPosition(settings, position) } }
            assertEquals(1, requests)
        }

    private fun source(engine: MockEngine): RobotJointDataSourceImpl =
        RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() })
}
