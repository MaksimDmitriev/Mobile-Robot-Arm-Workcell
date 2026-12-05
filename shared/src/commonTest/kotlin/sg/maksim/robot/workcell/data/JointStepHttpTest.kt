package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.JointJogAction
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class JointStepHttpTest {
    private val settings = RobotConnectionSettings("10.0.0.8", 8123)
    private val headers = headersOf(HttpHeaders.ContentType, "application/json")
    private val state =
        """
        {"joints":{"J1":0,"J3":0,"J4":0,"J5":0,"J6":4.5},
        "end_effector_position":{"x":1,"y":6,"z":18}}
        """.trimIndent()

    @Test
    fun increaseSendsDirectionAndReadsCompleteState() =
        runTest {
            val requests = mutableListOf<Pair<String, String>>()
            val engine =
                MockEngine {
                    requests += "${it.method.value} ${it.url}" to it.body.toByteArray().decodeToString()
                    if (it.url.encodedPath == "/state") {
                        respond(state, headers = headers)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.stepJoint(settings, "J6", JointDirection.INCREASE) }
            assertEquals(
                listOf(
                    "POST https://10.0.0.8:8123/joints/J6/step" to """{"direction":"increase"}""",
                    "GET https://10.0.0.8:8123/state" to "",
                ),
                requests,
            )
        }

    @Test
    fun decreaseUsesItsJointAndDirection() =
        runTest {
            var command = ""
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/state") {
                        respond(state, headers = headers)
                    } else {
                        command = "${it.url.encodedPath} ${it.body.toByteArray().decodeToString()}"
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.stepJoint(settings, "J3", JointDirection.DECREASE) }
            assertEquals("""/joints/J3/step {"direction":"decrease"}""", command)
        }

    @Test
    fun emptyAcknowledgmentReturnsReportedAnglesAndXyz() =
        runTest {
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/state") {
                        respond(state, headers = headers)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use {
                assertEquals(
                    RobotState(
                        jointAnglesDegrees = mapOf("J1" to 0f, "J3" to 0f, "J4" to 0f, "J5" to 0f, "J6" to 4.5f),
                        endEffectorPosition = EndEffectorPosition(1f, 6f, 18f),
                    ),
                    it.stepJoint(settings, "J6", JointDirection.INCREASE),
                )
            }
        }

    @Test
    fun limitErrorPreservesServerMessage() =
        runTest {
            val engine =
                MockEngine {
                    respond("""{"error":"Joint angle limit reached"}""", HttpStatusCode.Conflict, headers)
                }
            source(engine).use {
                val error = runCatching { it.stepJoint(settings, "J6", JointDirection.INCREASE) }.exceptionOrNull()
                assertEquals("Joint angle limit reached", error?.message)
            }
        }

    @Test
    fun limitErrorIsACommandRejection() =
        runTest {
            val engine =
                MockEngine {
                    respond("""{"error":"Joint angle limit reached"}""", HttpStatusCode.Conflict, headers)
                }
            source(engine).use {
                assertFailsWith<RobotCommandRejectedException> { it.stepJoint(settings, "J6", JointDirection.INCREASE) }
            }
        }

    @Test
    fun limitErrorIsNotRetriedOrReadBack() =
        runTest {
            var requests = 0
            val engine =
                MockEngine {
                    requests++
                    respond("""{"error":"Joint angle limit reached"}""", HttpStatusCode.Conflict, headers)
                }
            source(engine).use { runCatching { it.stepJoint(settings, "J6", JointDirection.INCREASE) } }
            assertEquals(1, requests)
        }

    @Test
    fun invalidJointIsRejectedBeforeAnyRequest() =
        runTest {
            source(MockEngine { error("Unexpected request") }).use {
                assertFailsWith<IllegalArgumentException> { it.stepJoint(settings, "J2", JointDirection.INCREASE) }
            }
        }

    @Test
    fun successfulStepReadsBackWithoutExtraDelay() =
        runTest {
            val engine =
                MockEngine {
                    if (it.url.encodedPath == "/state") {
                        respond(state, headers = headers)
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            source(engine).use { it.stepJoint(settings, "J6", JointDirection.INCREASE) }
            assertEquals(0L, testScheduler.currentTime)
        }

    @Test
    fun jogActionsSendTheSameIdAndOnlyStartIncludesDirection() =
        runTest {
            val requests = mutableListOf<Pair<String, String>>()
            val engine =
                MockEngine {
                    requests += "${it.method.value} ${it.url.encodedPath}" to it.body.toByteArray().decodeToString()
                    respond("", HttpStatusCode.NoContent)
                }
            source(engine).use {
                it.updateJointJog(settings, "J6", "test-jog", JointJogAction.START, JointDirection.INCREASE)
                it.updateJointJog(settings, "J6", "test-jog", JointJogAction.KEEPALIVE)
                it.updateJointJog(settings, "J6", "test-jog", JointJogAction.STOP)
            }
            assertEquals(
                listOf(
                    "POST /joints/J6/jog" to """{"action":"start","jog_id":"test-jog","direction":"increase"}""",
                    "POST /joints/J6/jog" to """{"action":"keepalive","jog_id":"test-jog"}""",
                    "POST /joints/J6/jog" to """{"action":"stop","jog_id":"test-jog"}""",
                ),
                requests,
            )
        }

    private fun source(engine: MockEngine) = RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() })
}
