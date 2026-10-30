package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class EndEffectorReadbackTest {
    private val settings = RobotConnectionSettings("10.0.0.8", 8123)
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val positionJson =
        """
        {"joints":{"J1":-90,"J3":0,"J4":12.5,"J5":90,"J6":-0.5},
        "end_effector_position":{"x":-5.5,"y":0,"z":18.25}}
        """.trimIndent()

    @Test
    fun readsReportedCoordinatesIncludingSignedValuesAndZero() =
        runTest {
            source(MockEngine { respond(positionJson, headers = jsonHeaders) }).use {
                assertEquals(EndEffectorPosition(-5.5f, 0f, 18.25f), it.readRobotState(settings).endEffectorPosition)
            }
        }

    @Test
    fun usesConfiguredGetEndpoint() =
        runTest {
            var request = ""
            val engine =
                MockEngine {
                    request = "${it.method.value} ${it.url}"
                    respond(positionJson, headers = jsonHeaders)
                }
            source(engine).use { it.readRobotState(settings) }
            assertEquals("GET http://10.0.0.8:8123/state", request)
        }

    @Test
    fun missingCoordinateIsAResponseError() =
        runTest {
            source(MockEngine { respond(positionJson.replace(",\"z\":18.25", ""), headers = jsonHeaders) }).use {
                assertFailsWith<RobotApiException> { it.readRobotState(settings) }
            }
        }

    @Test
    fun missingPositionRejectsTheEntireState() =
        runTest {
            source(MockEngine { respond("""{"joints":{"J1":0,"J3":0,"J4":0,"J5":0,"J6":0}}""", headers = jsonHeaders) }).use {
                assertFailsWith<RobotApiException> { it.readRobotState(settings) }
            }
        }

    @Test
    fun flatLegacyStateIsRejected() =
        runTest {
            source(MockEngine { respond("""{"J1":0,"J3":0,"J4":0,"J5":0,"J6":0}""", headers = jsonHeaders) }).use {
                assertFailsWith<RobotApiException> { it.readRobotState(settings) }
            }
        }

    @Test
    fun completeStateUsesOnlyOneRequest() =
        runTest {
            val paths = mutableListOf<String>()
            val engine =
                MockEngine {
                    paths += it.url.encodedPath
                    respond(positionJson, headers = jsonHeaders)
                }
            source(engine).use { it.readRobotState(settings) }
            assertEquals(listOf("/state"), paths)
        }

    @Test
    fun nonFiniteCoordinateIsAResponseError() =
        runTest {
            source(MockEngine { respond(positionJson.replace("18.25", "1e100"), headers = jsonHeaders) }).use {
                assertFailsWith<RobotApiException> { it.readRobotState(settings) }
            }
        }

    @Test
    fun malformedJsonIsAResponseError() =
        runTest {
            source(MockEngine { respond("not json", headers = jsonHeaders) }).use {
                assertFailsWith<RobotApiException> { it.readRobotState(settings) }
            }
        }

    @Test
    fun robotRejectionPreservesMessage() =
        runTest {
            val engine =
                MockEngine {
                    respond("""{"error":"Could not calculate end effector position"}""", HttpStatusCode.ServiceUnavailable, jsonHeaders)
                }
            source(engine).use {
                val error = runCatching { it.readRobotState(settings) }.exceptionOrNull()
                assertEquals("Could not calculate end effector position", error?.message)
            }
        }

    @Test
    fun robotRejectionIsDistinguishedFromTransportFailure() =
        runTest {
            val engine = MockEngine { respond("""{"error":"unreachable"}""", HttpStatusCode.UnprocessableEntity, jsonHeaders) }
            source(engine).use {
                assertFailsWith<RobotApiException> { it.setJointAngles(settings, mapOf("J1" to 0f)) }
            }
        }

    @Test
    fun readbackTransportFailureKeepsTransportErrorTypeAndCause() =
        runTest {
            val cause = IOException("offline")
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/joints/angles") {
                        respond("", HttpStatusCode.NoContent)
                    } else {
                        throw cause
                    }
                }
            source(engine).use {
                val error = assertFailsWith<IOException> { it.setJointAngles(settings, mapOf("J1" to 0f)) }
                assertIs<RobotReadbackFailure>(error)
                assertEquals(false, error is RobotApiException)
                assertIs<IOException>(error.cause)
                assertEquals("offline", error.cause?.message)
            }
        }

    @Test
    fun readbackResponseFailureKeepsResponseErrorType() =
        runTest {
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/joints/angles") {
                        respond("", HttpStatusCode.NoContent)
                    } else {
                        respond("""{"error":"controller unavailable"}""", HttpStatusCode.ServiceUnavailable, jsonHeaders)
                    }
                }
            source(engine).use {
                val error = assertFailsWith<RobotApiException> { it.setJointAngles(settings, mapOf("J1" to 0f)) }
                assertIs<RobotReadbackFailure>(error)
                assertEquals("controller unavailable", error.cause?.message)
            }
        }

    @Test
    fun transportFailureIsNotClassifiedAsResponseError() =
        runTest {
            val engine = MockEngine { throw IOException("offline") }
            source(engine).use {
                val error = runCatching { it.readRobotState(settings) }.exceptionOrNull()
                assertEquals(IOException::class, error?.let { it::class })
            }
        }

    private fun source(engine: MockEngine) = RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() })
}
