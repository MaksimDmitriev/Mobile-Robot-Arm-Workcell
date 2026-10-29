package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.URLProtocol
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.delay
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

internal const val COMMAND_READBACK_DELAY_MILLIS = 6_000L

/** Owns its HTTP client. Reuse one instance and close it when its owner is disposed. */
class RobotJointDataSourceImpl internal constructor(
    private val client: HttpClient,
) : RobotJointDataSource,
    AutoCloseable {
    constructor() : this(createPlatformHttpClient())

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    override suspend fun setEndEffectorPosition(
        settings: RobotConnectionSettings,
        position: EndEffectorPosition,
    ): Map<String, Float> {
        request<JsonObject>(
            settings,
            "/end-effector/position",
            robotJson.encodeToString(EndEffectorPositionRequest(position.x, position.y, position.z)),
        )
        delay(COMMAND_READBACK_DELAY_MILLIS.milliseconds)
        return readAfterCommand(settings)
    }

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    override suspend fun setJointAngle(
        settings: RobotConnectionSettings,
        jointId: String,
        degrees: Float,
    ): Map<String, Float> {
        JointAngle.validate(jointId, degrees)
        request<JsonObject>(settings, "/joints/$jointId/angle", robotJson.encodeToString(SetJointAngleRequest(degrees)))
        return readAfterCommand(settings)
    }

    private suspend fun readAfterCommand(settings: RobotConnectionSettings): Map<String, Float> =
        try {
            readJointAngles(settings)
        } catch (exception: IOException) {
            throw IOException(
                "Command sent, but readback failed. Check robot state before retrying.",
                exception,
            )
        }

    @Throws(CancellationException::class, IOException::class)
    override suspend fun readJointAngles(settings: RobotConnectionSettings): Map<String, Float> {
        val state = request<RobotStateResponse>(settings, "/state")
        return JointAngle.jointIds.associateWith { id ->
            val angle = state.joints[id]?.angleDegrees
            if (angle == null || !angle.isFinite()) {
                throw IOException("Robot returned invalid joint readings for $id.")
            }
            angle
        }
    }

    override fun close() {
        client.close()
    }

    private suspend inline fun <reified T> request(
        settings: RobotConnectionSettings,
        path: String,
        body: String? = null,
    ): T {
        val response =
            client.request {
                url {
                    protocol = URLProtocol.HTTP
                    host = settings.ipAddress
                    port = settings.port
                    encodedPath = path
                }
                accept(ContentType.Application.Json)
                if (body != null) {
                    method = HttpMethod.Post
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }
        if (!response.status.isSuccess()) {
            val errorBody = response.bodyAsText()
            val message =
                try {
                    robotJson.decodeFromString<RobotErrorResponse>(errorBody).error
                } catch (_: SerializationException) {
                    null
                }
            throw IOException(message ?: "Robot request failed (HTTP ${response.status.value})")
        }
        return decodeResponse(response)
    }

    private suspend inline fun <reified T> decodeResponse(response: HttpResponse): T =
        try {
            response.body<T>()
        } catch (exception: NoTransformationFoundException) {
            throw invalidResponse(exception)
        } catch (exception: ContentConvertException) {
            throw invalidResponse(exception)
        }

    private fun invalidResponse(cause: Exception): IOException =
        IOException("Invalid robot response. Check robot state before retrying.", cause)
}
