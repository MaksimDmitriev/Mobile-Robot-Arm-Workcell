package sg.maksim.robot.workcell.data

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

internal val robotJson = Json { ignoreUnknownKeys = true }

internal expect fun createPlatformHttpClient(): HttpClient

internal fun HttpClientConfig<*>.configureRobotClient() {
    expectSuccess = false
    followRedirects = false
    install(ContentNegotiation) {
        json(robotJson)
    }
    install(HttpTimeout) {
        connectTimeoutMillis = TIMEOUT_MILLIS
        socketTimeoutMillis = TIMEOUT_MILLIS
        requestTimeoutMillis = TIMEOUT_MILLIS
    }
}

private const val TIMEOUT_MILLIS = 10_000L
