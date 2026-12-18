package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.JointJogAction
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import kotlin.coroutines.cancellation.CancellationException

private const val READBACK_FAILED_MESSAGE = "Command sent, but readback failed. Check robot state before retrying."
private const val REQUEST_ID_HEADER = "X-Request-ID"

// These command responses mean no movement was dispatched; controller failures (503) may be ambiguous.
private val COMMAND_REJECTION_STATUSES =
    setOf(
        HttpStatusCode.BadRequest,
        HttpStatusCode.NotFound,
        HttpStatusCode.Conflict,
        HttpStatusCode.UnprocessableEntity,
    )

/** Owns its HTTP client. Reuse one instance and close it when its owner is disposed. */
@Suppress("TooManyFunctions")
class RobotJointDataSourceImpl(
    private val client: HttpClient = createPlatformHttpClient(),
    private val readbackFailedMessage: String = READBACK_FAILED_MESSAGE,
    private val httpEvents: RobotHttpEventListener? = null,
    private val pairingToken: (suspend () -> String)? = null,
) : RobotJointDataSource,
    AutoCloseable {
    // Swift callers cannot omit Kotlin default arguments.
    constructor(readbackFailedMessage: String) : this(createPlatformHttpClient(), readbackFailedMessage)

    @Throws(CancellationException::class, IOException::class)
    override suspend fun claimControl(settings: RobotConnectionSettings) {
        sendCommand(settings, RobotApiEndpoints.CLAIM_CONTROL, "{}")
    }

    @Throws(CancellationException::class, IOException::class)
    override suspend fun hasControl(settings: RobotConnectionSettings): Boolean =
        request<RobotControlResponse>(settings, RobotApiEndpoints.CONTROL).hasControl

    @Throws(CancellationException::class, IOException::class)
    override suspend fun startAuto(settings: RobotConnectionSettings): AutoRun {
        return request(settings, RobotApiEndpoints.AUTO, "{}")
    }

    @Throws(CancellationException::class, IOException::class)
    override suspend fun readAuto(settings: RobotConnectionSettings): AutoRun {
        return request(settings, RobotApiEndpoints.AUTO)
    }

    @Throws(CancellationException::class, IOException::class)
    override suspend fun stopAuto(
        settings: RobotConnectionSettings,
        runId: String,
    ) {
        request<AutoRun>(settings, RobotApiEndpoints.AUTO_STOP, robotJson.encodeToString(mapOf("run_id" to runId)))
    }

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    override suspend fun setEndEffectorPosition(
        settings: RobotConnectionSettings,
        position: EndEffectorPosition,
    ): RobotState {
        sendCommand(
            settings,
            RobotApiEndpoints.END_EFFECTOR_POSITION,
            robotJson.encodeToString(EndEffectorPositionPayload(position.x, position.y, position.z)),
        )
        return readAfterCommand(settings)
    }

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    override suspend fun setJointAngles(
        settings: RobotConnectionSettings,
        angles: Map<String, Float>,
    ): RobotState {
        JointAngle.validate(angles)
        sendCommand(settings, RobotApiEndpoints.JOINT_ANGLES, robotJson.encodeToString(angles))
        return readAfterCommand(settings)
    }

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    override suspend fun stepJoint(
        settings: RobotConnectionSettings,
        jointId: String,
        direction: JointDirection,
    ): RobotState {
        JointAngle.validateJointId(jointId)
        sendCommand(
            settings,
            RobotApiEndpoints.jointStep(jointId),
            robotJson.encodeToString(JointStepRequest(direction)),
        )
        return readAfterCommand(settings)
    }

    @Throws(CancellationException::class, IOException::class, IllegalArgumentException::class)
    override suspend fun updateJointJog(
        settings: RobotConnectionSettings,
        jointId: String,
        jogId: String,
        action: JointJogAction,
        direction: JointDirection?,
    ) {
        JointAngle.validateJointId(jointId)
        val body = robotJson.encodeToString(JointJogRequest(action, jogId, direction))
        sendCommand(settings, RobotApiEndpoints.jointJog(jointId), body)
    }

    private suspend fun sendCommand(
        settings: RobotConnectionSettings,
        path: String,
        body: String,
    ) {
        val response = sendRequest(settings, path, body)
        if (response.status != HttpStatusCode.NoContent) {
            throw RobotApiException("Invalid robot acknowledgment. Check robot state before retrying.")
        }
    }

    private suspend fun readAfterCommand(settings: RobotConnectionSettings): RobotState =
        try {
            readRobotState(settings)
        } catch (exception: RobotControlLostException) {
            throw exception
        } catch (exception: RobotApiException) {
            throw RobotApiException(readbackFailedMessage, exception)
        } catch (exception: IOException) {
            throw IOException(readbackFailedMessage, exception)
        }

    @Throws(CancellationException::class, IOException::class)
    override suspend fun readRobotState(settings: RobotConnectionSettings): RobotState {
        val response = request<RobotStateResponse>(settings, RobotApiEndpoints.STATE)
        val angles =
            JointAngle.jointIds.associateWith { id ->
                val angle = response.joints[id]
                if (angle == null || !angle.isFinite()) {
                    throw RobotApiException("Robot returned invalid joint readings for $id.")
                }
                angle
            }
        val position = response.endEffectorPosition
        if (!position.x.isFinite() || !position.y.isFinite() || !position.z.isFinite()) {
            throw RobotApiException("Robot returned invalid end effector coordinates.")
        }
        return RobotState(
            jointAnglesDegrees = angles,
            endEffectorPosition = EndEffectorPosition(position.x, position.y, position.z),
            hasControl = response.hasControl,
        )
    }

    override fun close() {
        client.close()
    }

    private suspend inline fun <reified T> request(
        settings: RobotConnectionSettings,
        path: String,
        body: String? = null,
    ): T {
        val response = sendRequest(settings, path, body)
        return try {
            response.body<T>()
        } catch (exception: NoTransformationFoundException) {
            throw invalidResponse(exception)
        } catch (exception: ContentConvertException) {
            throw invalidResponse(exception)
        }
    }

    private suspend fun sendRequest(
        settings: RobotConnectionSettings,
        path: String,
        body: String?,
    ): HttpResponse {
        val response = exchange(settings, path, body)
        val status = response.status
        val responseBody = if (httpEvents != null || !status.isSuccess()) response.bodyAsText() else ""
        httpEvents?.onResponse(
            response.headers[REQUEST_ID_HEADER],
            status.value,
            responseBody.ifEmpty { null },
        )
        if (!status.isSuccess()) {
            val message =
                try {
                    robotJson.decodeFromString<RobotErrorResponse>(responseBody).error
                } catch (_: SerializationException) {
                    null
                }
            val errorMessage = message ?: "Robot request failed (HTTP ${status.value})"
            throw when {
                status == HttpStatusCode.Forbidden -> RobotControlLostException(errorMessage)
                body != null && status in COMMAND_REJECTION_STATUSES -> RobotCommandRejectedException(errorMessage)
                else -> RobotApiException(errorMessage)
            }
        }
        return response
    }

    private suspend fun exchange(
        settings: RobotConnectionSettings,
        path: String,
        body: String?,
    ): HttpResponse {
        val token = pairingToken?.invoke()
        var requestId: String? = null
        // The robot assigns the request ID and sends it back in the response headers.
        try {
            val response =
                client.request {
                    url {
                        protocol = URLProtocol.HTTPS
                        host = settings.ipAddress
                        port = settings.port
                        encodedPath = path
                    }
                    accept(ContentType.Application.Json)
                    if (token != null) bearerAuth(token)
                    if (body != null) {
                        method = HttpMethod.Post
                        contentType(ContentType.Application.Json)
                        setBody(body)
                    }
                }
            requestId = response.headers[REQUEST_ID_HEADER]
            return response
        } finally {
            httpEvents?.onRequest(requestId, path, body)
        }
    }

    private fun invalidResponse(cause: Exception): IOException =
        RobotApiException("Invalid robot response. Check robot state before retrying.", cause)
}
