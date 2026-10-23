package sg.maksim.robot.workcell.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

class RobotJointDataSourceImpl
    @Inject
    constructor() : RobotJointDataSource {
        override suspend fun setJointAngle(
            settings: RobotConnectionSettings,
            jointId: String,
            degrees: Float,
        ): Map<String, Float> =
            withContext(Dispatchers.IO) {
                JointAngle.validate(jointId, degrees)
                request(settings, "/joints/$jointId/angle", "{\"angle_degrees\":$degrees}")
                try {
                    readJointAngles(settings)
                } catch (exception: IOException) {
                    throw IOException(
                        "Command sent, but readback failed. Check robot state before retrying.",
                        exception,
                    )
                }
            }

        override suspend fun readJointAngles(settings: RobotConnectionSettings): Map<String, Float> =
            withContext(Dispatchers.IO) {
                try {
                    val joints = request(settings, "/state").getJSONObject("joints")
                    JointAngle.jointIds.associateWith { id ->
                        val angle = joints.getJSONObject(id).getDouble("angle_degrees").toFloat()
                        if (!angle.isFinite()) throw IOException("Invalid angle received for $id")
                        angle
                    }
                } catch (exception: JSONException) {
                    throw IOException("Robot returned invalid joint readings.", exception)
                }
            }

        private fun request(
            settings: RobotConnectionSettings,
            path: String,
            body: String? = null,
        ): JSONObject {
            val url = URL("http://${settings.ipAddress}:${settings.port}$path")
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MILLIS
                connection.readTimeout = TIMEOUT_MILLIS
                connection.instanceFollowRedirects = false
                if (body != null) {
                    val bytes = body.toByteArray(Charsets.UTF_8)
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.setFixedLengthStreamingMode(bytes.size)
                    connection.outputStream.use { it.write(bytes) }
                }
                val status = connection.responseCode
                val stream = if (status in SUCCESS_CODES) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (status !in SUCCESS_CODES) {
                    val message =
                        try {
                            JSONObject(response).optString("error", "Robot request failed (HTTP $status)")
                        } catch (_: JSONException) {
                            "Robot request failed (HTTP $status)"
                        }
                    throw IOException(message)
                }
                return try {
                    JSONObject(response)
                } catch (exception: JSONException) {
                    throw IOException("Invalid robot response. Check robot state before retrying.", exception)
                }
            } finally {
                connection.disconnect()
            }
        }

        private companion object {
            const val TIMEOUT_MILLIS = 10_000
            val SUCCESS_CODES = 200..299
        }
    }
