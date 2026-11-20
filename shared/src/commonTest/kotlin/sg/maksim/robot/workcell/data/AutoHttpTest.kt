package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import sg.maksim.robot.workcell.domain.model.AutoMilestone
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.AutoRunStatus
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AutoHttpTest {
    private val settings = RobotConnectionSettings.DEFAULT
    private val headers = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun startsPollsAndStopsTheSameRun() =
        runTest {
            val engine =
                MockEngine { request ->
                    when (request.method to request.url.encodedPath) {
                        HttpMethod.Post to "/auto" ->
                            respond("""{"run_id":"123","status":"running","milestone":null}""", HttpStatusCode.Accepted, headers)
                        HttpMethod.Get to "/auto" ->
                            respond("""{"run_id":"123","status":"running","milestone":"placed_at_3"}""", headers = headers)
                        HttpMethod.Post to "/auto/stop" -> {
                            assertEquals("""{"run_id":"123"}""", (request.body as TextContent).text)
                            respond("""{"run_id":"123","status":"stopping","milestone":"placed_at_3"}""", headers = headers)
                        }
                        else -> error("Unexpected Auto request: ${request.method} ${request.url}")
                    }
                }
            RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() }).use { source ->
                val run = source.startAuto(settings)
                assertEquals(AutoRun("123", AutoRunStatus.Running), run)
                assertEquals(run.copy(milestone = AutoMilestone.PlacedAt3), source.readAuto(settings))
                source.stopAuto(settings, checkNotNull(run.runId))
            }
        }

    @Test
    fun duplicateStartSurfacesTheBackendRejection() =
        runTest {
            val engine =
                MockEngine { respond("""{"error":"Auto mode is already running"}""", HttpStatusCode.Conflict, headers) }
            RobotJointDataSourceImpl(HttpClient(engine) { configureRobotClient() }).use { source ->
                val error = assertFailsWith<RobotCommandRejectedException> { source.startAuto(settings) }
                assertEquals("Auto mode is already running", error.message)
            }
        }
}
