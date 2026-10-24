package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

internal actual fun createPlatformHttpClient(): HttpClient =
    HttpClient(OkHttp) {
        configureRobotClient()
        engine {
            config {
                // A failed motion command may already have reached the robot.
                retryOnConnectionFailure(false)
                followRedirects(false)
                followSslRedirects(false)
            }
        }
    }
