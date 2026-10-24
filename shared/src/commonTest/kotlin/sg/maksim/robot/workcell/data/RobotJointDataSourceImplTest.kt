package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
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
import kotlin.test.assertTrue

class RobotJointDataSourceImplTest {
    private val settings = RobotConnectionSettings("10.0.0.8", 8123)
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val stateJson =
        """
        {
          "mode": "MANUAL",
          "joints": {
            "J1": {"angle_degrees": -90, "extra": true},
            "J3": {"angle_degrees": 0},
            "J4": {"angle_degrees": 12.5},
            "J5": {"angle_degrees": 90},
            "J6": {"angle_degrees": -0.5}
          }
        }
        """.trimIndent()

    @Test
    fun readsConfiguredRobotAndIgnoresExtraFields() =
        runTest {
            val engine =
                MockEngine { request ->
                    assertEquals(HttpMethod.Get, request.method)
                    assertEquals("http://10.0.0.8:8123/state", request.url.toString())
                    respond(stateJson, headers = jsonHeaders)
                }
            dataSource(engine).use { source ->
                val angles = source.readJointAngles(settings)
                assertEquals(JointAngle.jointIds, angles.keys)
                assertEquals(-90f, angles["J1"])
                assertEquals(12.5f, angles["J4"])
            }
        }

    @Test
    fun commandSerializesAngleThenReadsBackActualState() =
        runTest {
            var calls = 0
            val engine =
                MockEngine { request ->
                    calls++
                    if (calls == 1) {
                        assertEquals(HttpMethod.Post, request.method)
                        assertEquals("/joints/J6/angle", request.url.encodedPath)
                        assertEquals("application/json", request.body.contentType.toString())
                        assertEquals("""{"angle_degrees":12.5}""", request.body.toByteArray().decodeToString())
                        respond("""{"ok":true}""", headers = jsonHeaders)
                    } else {
                        assertEquals(HttpMethod.Get, request.method)
                        assertEquals("/state", request.url.encodedPath)
                        respond(stateJson, headers = jsonHeaders)
                    }
                }
            dataSource(engine).use { source ->
                assertEquals(-0.5f, source.setJointAngle(settings, "J6", 12.5f)["J6"])
                assertEquals(2, calls)
            }
        }

    @Test
    fun usesUpdatedSettingsOnTheSameClient() =
        runTest {
            val hosts = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    hosts += request.url.host
                    respond(stateJson, headers = jsonHeaders)
                }
            dataSource(engine).use { source ->
                source.readJointAngles(settings)
                source.readJointAngles(settings.copy(ipAddress = "10.0.0.9"))
            }
            assertEquals(listOf("10.0.0.8", "10.0.0.9"), hosts)
        }

    @Test
    fun invalidTargetsNeverReachTheNetwork() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    error("Unexpected request")
                }
            dataSource(engine).use { source ->
                for (degrees in listOf(-90.01f, 90.01f, Float.NaN, Float.POSITIVE_INFINITY)) {
                    assertFailsWith<IllegalArgumentException> { source.setJointAngle(settings, "J6", degrees) }
                }
                assertFailsWith<IllegalArgumentException> { source.setJointAngle(settings, "J2", 0f) }
            }
            assertEquals(0, calls)
        }

    @Test
    fun rejectedCommandsExposeRobotErrorAndDoNotReadBackOrRetry() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    respond("""{"error":"Robot is busy"}""", HttpStatusCode.Conflict, jsonHeaders)
                }
            dataSource(engine).use { source ->
                val error = assertFailsWith<IOException> { source.setJointAngle(settings, "J6", 0f) }
                assertEquals("Robot is busy", error.message)
            }
            assertEquals(1, calls)
        }

    @Test
    fun nonJsonErrorsUseHttpStatus() =
        runTest {
            val engine = MockEngine { respond("offline", HttpStatusCode.ServiceUnavailable) }
            dataSource(engine).use { source ->
                val error = assertFailsWith<IOException> { source.readJointAngles(settings) }
                assertEquals("Robot request failed (HTTP 503)", error.message)
            }
        }

    @Test
    fun redirectsAreRejectedWithoutFollowingThem() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, "http://10.0.0.9/state"))
                }
            dataSource(engine).use { source ->
                val error = assertFailsWith<IOException> { source.readJointAngles(settings) }
                assertEquals("Robot request failed (HTTP 302)", error.message)
            }
            assertEquals(1, calls)
        }

    @Test
    fun malformedAndIncompleteReadingsAreIoErrors() =
        runTest {
            for (body in listOf("not json", "{}", """{"joints":{}}""", stateJson.replace("12.5", "1e100"))) {
                val engine = MockEngine { respond(body, headers = jsonHeaders) }
                dataSource(engine).use { source ->
                    assertFailsWith<IOException> { source.readJointAngles(settings) }
                }
            }
        }

    @Test
    fun unexpectedContentTypeIsAnIoError() =
        runTest {
            val engine = MockEngine { respond("<html>Robot offline</html>", headers = headersOf(HttpHeaders.ContentType, "text/html")) }
            dataSource(engine).use { source ->
                assertFailsWith<IOException> { source.readJointAngles(settings) }
            }
        }

    @Test
    fun invalidCommandAcknowledgementDoesNotTriggerReadback() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    respond("not json", headers = jsonHeaders)
                }
            dataSource(engine).use { source ->
                val error = assertFailsWith<IOException> { source.setJointAngle(settings, "J6", 0f) }
                assertTrue(error.message.orEmpty().contains("Check robot state before retrying"))
            }
            assertEquals(1, calls)
        }

    @Test
    fun successfulCommandWithFailedReadbackReportsUncertainRobotState() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    if (calls == 1) {
                        respond("{}", headers = jsonHeaders)
                    } else {
                        respond("offline", HttpStatusCode.ServiceUnavailable)
                    }
                }
            dataSource(engine).use { source ->
                val error = assertFailsWith<IOException> { source.setJointAngle(settings, "J6", 0f) }
                assertEquals("Command sent, but readback failed. Check robot state before retrying.", error.message)
                assertTrue(error.cause is IOException)
            }
            assertEquals(2, calls)
        }

    @Test
    fun transportErrorsPropagateWithoutRetry() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    throw IOException("Connection refused")
                }
            dataSource(engine).use { source ->
                assertFailsWith<IOException> { source.setJointAngle(settings, "J6", 0f) }
            }
            assertEquals(1, calls)
        }

    @Test
    fun readbackCancellationRemainsCancellation() =
        runTest {
            var calls = 0
            val engine =
                MockEngine {
                    calls++
                    if (calls == 1) {
                        respond("{}", headers = jsonHeaders)
                    } else {
                        throw CancellationException("Screen closed")
                    }
                }
            dataSource(engine).use { source ->
                assertFailsWith<CancellationException> { source.setJointAngle(settings, "J6", 0f) }
            }
            assertEquals(2, calls)
        }

    private fun dataSource(engine: MockEngine): RobotJointDataSourceImpl =
        RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() })
}
