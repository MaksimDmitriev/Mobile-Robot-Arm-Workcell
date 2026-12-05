package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RobotJointDataSourceImplTest {
    private val settings = RobotConnectionSettings("10.0.0.8", 8123)
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val stateJson =
        """
        {"joints":{"J1":-90,"J3":0,"J4":12.5,"J5":90,"J6":-0.5},
        "end_effector_position":{"x":-5.5,"y":0,"z":18.25}}
        """.trimIndent()

    @Test
    fun readsJointAnglesFromCombinedState() =
        runTest {
            source(MockEngine { respond(stateJson, headers = jsonHeaders) }).use {
                assertEquals(
                    mapOf("J1" to -90f, "J3" to 0f, "J4" to 12.5f, "J5" to 90f, "J6" to -0.5f),
                    it.readRobotState(settings).jointAnglesDegrees,
                )
            }
        }

    @Test
    fun readsConfiguredEndpoint() =
        runTest {
            var path = ""
            val engine =
                MockEngine {
                    path = "${it.method.value} ${it.url}"
                    respond(stateJson, headers = jsonHeaders)
                }
            source(engine).use { it.readRobotState(settings) }
            assertEquals("GET https://10.0.0.8:8123/state", path)
        }

    @Test
    fun singleJointUsesMapBodyAndNewEndpoint() =
        runTest {
            val requests = mutableListOf<Pair<String, String>>()
            val engine =
                MockEngine {
                    requests += it.url.encodedPath to it.body.toByteArray().decodeToString()
                    if (it.url.encodedPath == "/state") {
                        respond(stateJson, headers = jsonHeaders)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.setJointAngles(settings, mapOf("J6" to 12.5f)) }
            assertEquals(listOf("/joints/angles" to """{"J6":12.5}""", "/state" to ""), requests)
        }

    @Test
    fun partialBatchSerializesAsFlatMap() =
        runTest {
            var body = ""
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/state") {
                        respond(stateJson, headers = jsonHeaders)
                    } else {
                        body = it.body.toByteArray().decodeToString()
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.setJointAngles(settings, mapOf("J1" to 12.5f, "J3" to 23.5f)) }
            assertEquals("""{"J1":12.5,"J3":23.5}""", body)
        }

    @Test
    fun allFiveJointsCanBeSentTogether() =
        runTest {
            var body = ""
            val angles = JointAngle.jointIds.associateWith { 0f }
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/state") {
                        respond(stateJson, headers = jsonHeaders)
                    } else {
                        body = it.body.toByteArray().decodeToString()
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.setJointAngles(settings, angles) }
            assertEquals(angles, robotJson.decodeFromString<Map<String, Float>>(body))
        }

    @Test
    fun emptyAcknowledgmentReturnsActualReadback() =
        runTest {
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/state") {
                        respond(stateJson, headers = jsonHeaders)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { assertEquals(-0.5f, it.setJointAngles(settings, mapOf("J6" to 12.5f)).jointAnglesDegrees["J6"]) }
        }

    @Test
    fun angleReadbackHasNoExtraDelay() =
        runTest {
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/state") {
                        respond(stateJson, headers = jsonHeaders)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.setJointAngles(settings, mapOf("J6" to 0f)) }
            assertEquals(0L, testScheduler.currentTime)
        }

    @Test
    fun invalidBatchNeverReachesNetwork() =
        runTest {
            var requests = 0
            val engine =
                MockEngine {
                    requests++
                    error("Unexpected request")
                }
            source(engine).use { runCatching { it.setJointAngles(settings, mapOf("J1" to 0f, "J6" to 91f)) } }
            assertEquals(0, requests)
        }

    @Test
    fun emptyBatchIsRejected() =
        runTest {
            source(MockEngine { error("Unexpected request") }).use {
                assertFailsWith<IllegalArgumentException> { it.setJointAngles(settings, emptyMap()) }
            }
        }

    @Test
    fun unknownJointIsRejected() =
        runTest {
            source(MockEngine { error("Unexpected request") }).use {
                assertFailsWith<IllegalArgumentException> { it.setJointAngles(settings, mapOf("J2" to 0f)) }
            }
        }

    @Test
    fun nonFiniteAngleIsRejected() =
        runTest {
            source(MockEngine { error("Unexpected request") }).use {
                assertFailsWith<IllegalArgumentException> { it.setJointAngles(settings, mapOf("J1" to Float.NaN)) }
            }
        }

    @Test
    fun rejectedBatchDoesNotReadBackOrRetry() =
        runTest {
            var requests = 0
            val engine =
                MockEngine {
                    requests++
                    respond("""{"error":"invalid angle"}""", HttpStatusCode.BadRequest, jsonHeaders)
                }
            source(engine).use { runCatching { it.setJointAngles(settings, mapOf("J1" to 0f)) } }
            assertEquals(1, requests)
        }

    @Test
    fun serverErrorMessageIsPreserved() =
        runTest {
            val engine = MockEngine { respond("""{"error":"controller unavailable"}""", HttpStatusCode.ServiceUnavailable, jsonHeaders) }
            source(engine).use {
                val error = runCatching { it.setJointAngles(settings, mapOf("J1" to 0f)) }.exceptionOrNull()
                assertEquals("controller unavailable", error?.message)
            }
        }

    @Test
    fun wrongAcknowledgmentDoesNotReadBack() =
        runTest {
            var requests = 0
            val engine =
                MockEngine {
                    requests++
                    respond("{}", headers = jsonHeaders)
                }
            source(engine).use { runCatching { it.setJointAngles(settings, mapOf("J1" to 0f)) } }
            assertEquals(1, requests)
        }

    @Test
    fun failedReadbackUsesProvidedMessage() =
        runTest {
            val message = "Localized readback failure"
            var calls = 0
            val engine =
                MockEngine {
                    if (++calls == 1) {
                        respond("", HttpStatusCode.NoContent)
                    } else {
                        respond("offline", HttpStatusCode.ServiceUnavailable)
                    }
                }
            RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() }, message).use {
                val error = runCatching { it.setJointAngles(settings, mapOf("J1" to 0f)) }.exceptionOrNull()
                assertEquals(message, error?.message)
            }
        }

    @Test
    fun transportErrorsAreNotRetried() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    throw IOException("offline")
                }
            source(engine).use { runCatching { it.setJointAngles(settings, mapOf("J1" to 0f)) } }
            assertEquals(1, calls)
        }

    @Test
    fun cancellationIsNotWrappedAsRobotError() =
        runTest {
            val engine = MockEngine { throw CancellationException("Screen closed") }
            source(engine).use {
                assertFailsWith<CancellationException> { it.setJointAngles(settings, mapOf("J1" to 0f)) }
            }
        }

    @Test
    fun settingsCanChangeOnExistingClient() =
        runTest {
            val hosts = mutableListOf<String>()
            val engine =
                MockEngine {
                    hosts += it.url.host
                    respond(stateJson, headers = jsonHeaders)
                }
            source(engine).use {
                it.readRobotState(settings)
                it.readRobotState(settings.copy(ipAddress = "10.0.0.9"))
            }
            assertEquals(listOf("10.0.0.8", "10.0.0.9"), hosts)
        }

    @Test fun missingJointIsAnIoError() = invalidState(stateJson.replace("\"J6\":-0.5", "\"J2\":-0.5"))

    @Test fun nestedLegacyStateIsAnIoError() = invalidState("""{"joints":{"J1":{"angle_degrees":0}}}""")

    @Test fun malformedStateIsAnIoError() = invalidState("not json")

    @Test fun nonFiniteStateIsAnIoError() = invalidState(stateJson.replace("12.5", "1e100"))

    @Test
    fun nonJsonErrorsUseStatusCode() =
        runTest {
            source(MockEngine { respond("offline", HttpStatusCode.ServiceUnavailable) }).use {
                val error = runCatching { it.readRobotState(settings) }.exceptionOrNull()
                assertEquals("Robot request failed (HTTP 503)", error?.message)
            }
        }

    @Test
    fun redirectsAreNotFollowed() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, "http://other/state"))
                }
            source(engine).use { runCatching { it.readRobotState(settings) } }
            assertEquals(1, calls)
        }

    @Test
    fun unexpectedContentTypeIsAnIoError() =
        runTest {
            source(MockEngine { respond("<html>offline</html>", headers = headersOf(HttpHeaders.ContentType, "text/html")) }).use {
                assertFailsWith<IOException> { it.readRobotState(settings) }
            }
        }

    private fun invalidState(body: String) =
        runTest {
            source(MockEngine { respond(body, headers = jsonHeaders) }).use {
                assertFailsWith<IOException> { it.readRobotState(settings) }
            }
        }

    private fun source(engine: MockEngine) = RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() })
}
