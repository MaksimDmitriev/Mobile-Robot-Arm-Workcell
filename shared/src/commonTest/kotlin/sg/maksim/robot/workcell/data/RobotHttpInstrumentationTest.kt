package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RobotHttpInstrumentationTest {
    private val settings = RobotConnectionSettings.DEFAULT

    @Test
    fun recordsEachRequestAndResponseUsingTheRobotsRequestId() =
        runTest {
            val expectedEvents = mutableListOf<HttpEvent>()
            val endpoints = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    val path = request.url.encodedPath
                    endpoints += path
                    val requestId = "robot-${endpoints.size}"
                    val responseBody =
                        when (path) {
                            "/state" -> STATE_JSON
                            "/auto", "/auto/stop" -> AUTO_JSON
                            else -> null
                        }
                    val status = if (responseBody == null) HttpStatusCode.NoContent else HttpStatusCode.OK
                    expectedEvents += Request(requestId, path, request.body.toByteArray().decodeToString().ifEmpty { null })
                    expectedEvents += Response(requestId, status.value, responseBody)
                    respond(
                        responseBody.orEmpty(),
                        status,
                        headersOf(HttpHeaders.ContentType to listOf("application/json"), "X-Request-ID" to listOf(requestId)),
                    )
                }
            val listener = RecordingListener()
            source(engine, listener).use { source ->
                source.readRobotState(settings)
                assertEquals("123", source.startAuto(settings).runId)
                source.readAuto(settings)
                source.stopAuto(settings, "123")
                source.setJointAngles(settings, mapOf("J6" to 12.5f))
                source.stepJoint(settings, "J6", JointDirection.INCREASE)
                source.setEndEffectorPosition(settings, EndEffectorPosition(1f, 2f, 3f))
            }

            assertEquals(
                listOf(
                    "/state",
                    "/auto",
                    "/auto",
                    "/auto/stop",
                    "/joints/angles",
                    "/state",
                    "/joints/J6/step",
                    "/state",
                    "/end-effector/position",
                    "/state",
                ),
                endpoints,
            )
            assertEquals(expectedEvents, listener.events)
        }

    @Test
    fun recordsHttpErrorsBeforeThrowingTheExistingException() =
        runTest {
            val errorBody = """{"error":"Auto mode is already running"}"""
            val engine =
                MockEngine { respond(errorBody, HttpStatusCode.Conflict, headersOf("X-Request-ID", "robot-error")) }
            val listener = RecordingListener()
            source(engine, listener).use { source ->
                val error = assertFailsWith<RobotCommandRejectedException> { source.startAuto(settings) }
                assertEquals("Auto mode is already running", error.message)
            }
            assertEquals(
                listOf(Request("robot-error", "/auto", "{}"), Response("robot-error", HttpStatusCode.Conflict.value, errorBody)),
                listener.events,
            )
        }

    @Test
    fun recordsARequestWithNoIdWhenTheRobotDoesNotRespond() =
        runTest {
            val listener = RecordingListener()
            source(MockEngine { throw IOException("offline") }, listener).use { source ->
                assertFailsWith<IOException> { source.readRobotState(settings) }
            }
            assertEquals(listOf<HttpEvent>(Request(null, "/state", null)), listener.events)
        }

    private fun source(
        engine: MockEngine,
        listener: RobotHttpEventListener,
    ) = RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() }, httpEvents = listener)

    private sealed interface HttpEvent

    private data class Request(val id: String?, val endpoint: String, val body: String?) : HttpEvent

    private data class Response(val id: String?, val status: Int, val body: String?) : HttpEvent

    private class RecordingListener : RobotHttpEventListener {
        val events = mutableListOf<HttpEvent>()

        override fun onRequest(
            requestId: String?,
            endpoint: String,
            body: String?,
        ) {
            events += Request(requestId, endpoint, body)
        }

        override fun onResponse(
            requestId: String?,
            status: Int,
            body: String?,
        ) {
            events += Response(requestId, status, body)
        }
    }

    private companion object {
        const val STATE_JSON =
            """{"joints":{"J1":0,"J3":0,"J4":0,"J5":0,"J6":0},"end_effector_position":{"x":1,"y":2,"z":3}}"""
        const val AUTO_JSON = """{"run_id":"123","status":"running","milestone":null}"""
    }
}
