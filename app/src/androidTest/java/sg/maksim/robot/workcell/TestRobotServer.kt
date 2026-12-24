package sg.maksim.robot.workcell

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertEquals
import sg.maksim.robot.workcell.data.RobotJointDataSourceImpl
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import java.net.InetAddress
import java.util.concurrent.TimeUnit

internal class TestRobotServer : AutoCloseable {
    private val certificate = HeldCertificate.Builder().addSubjectAlternativeName(HOST).build()
    private val serverCertificates = HandshakeCertificates.Builder().heldCertificate(certificate).build()
    private val clientCertificates = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
    private val server =
        MockWebServer().apply {
            useHttps(serverCertificates.sslSocketFactory(), false)
            start(InetAddress.getByName(HOST), 0)
        }

    val settings = RobotConnectionSettings(HOST, server.port)

    val source =
        RobotJointDataSourceImpl(
            client =
                HttpClient(OkHttp) {
                    engine {
                        config {
                            sslSocketFactory(clientCertificates.sslSocketFactory(), clientCertificates.trustManager)
                        }
                    }
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                },
            pairingToken = { TOKEN },
        )

    fun awaitRequest(
        method: String,
        path: String,
    ): RecordedRequest {
        val request = checkNotNull(server.takeRequest(WAIT_SECONDS, TimeUnit.SECONDS)) { "No request reached the robot" }
        assertEquals(method, request.method)
        assertEquals(path, request.path)
        assertEquals("Bearer $TOKEN", request.getHeader("Authorization"))
        return request
    }

    fun acknowledge() {
        server.enqueue(MockResponse().setResponseCode(NO_CONTENT))
    }

    fun reply(
        body: String = STATE_JSON,
        status: Int = OK,
    ) {
        server.enqueue(
            MockResponse()
                .setResponseCode(status)
                .setHeader("Content-Type", "application/json")
                .setBody(body),
        )
    }

    override fun close() {
        source.close()
        server.close()
    }

    private companion object {
        const val HOST = "127.0.0.1"
        const val TOKEN = "test-pairing-token"
        const val WAIT_SECONDS = 15L
        const val OK = 200
        const val NO_CONTENT = 204
        const val STATE_JSON =
            """{"joints":{"J1":90,"J3":0,"J4":0,"J5":0,"J6":12.51},"end_effector_position":{"x":0,"y":6,"z":18},"has_control":true}"""
    }
}
