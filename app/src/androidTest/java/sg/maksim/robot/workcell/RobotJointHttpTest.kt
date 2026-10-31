package sg.maksim.robot.workcell

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.data.RobotJointDataSourceImpl
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

@Suppress("MagicNumber")
class RobotJointHttpTest {
    @Test
    fun sendsAngleBatchWithEmptyAcknowledgmentThenReadsCombinedState() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val requests = CopyOnWriteArrayList<Pair<String, String>>()
            ServerSocket(0, 0, InetAddress.getByName("127.0.0.1")).use { server ->
                server.soTimeout = 5000
                val worker =
                    thread {
                        runCatching {
                            repeat(2) { index ->
                                server.accept().use { socket ->
                                    socket.soTimeout = 5000
                                    val reader = socket.getInputStream().bufferedReader()
                                    val request = reader.readLine()
                                    var length = 0
                                    while (true) {
                                        val header = reader.readLine()
                                        if (header.isEmpty()) break
                                        if (header.startsWith("Content-Length:", ignoreCase = true)) {
                                            length = header.substringAfter(':').trim().toInt()
                                        }
                                    }
                                    val body = CharArray(length)
                                    for (position in body.indices) body[position] = reader.read().toChar()
                                    requests += request to String(body)
                                    val response =
                                        if (index == 0) {
                                            ""
                                        } else {
                                            """
                                            {"joints":{"J1":90,"J3":0,"J4":0,"J5":0,"J6":12.51},
                                            "end_effector_position":{"x":0,"y":6,"z":18}}
                                            """.trimIndent()
                                        }
                                    val bytes = response.toByteArray()
                                    socket.getOutputStream().apply {
                                        val headers =
                                            "HTTP/1.1 ${if (index == 0) "204 No Content" else "200 OK"}\r\n" +
                                                "Content-Type: application/json\r\n" +
                                                "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                                        write(headers.toByteArray())
                                        write(bytes)
                                        flush()
                                    }
                                }
                            }
                        }
                    }
                RobotJointDataSourceImpl(context.getString(R.string.robot_readback_failed)).use {
                    it.setJointAngles(
                        RobotConnectionSettings("127.0.0.1", server.localPort),
                        mapOf("J6" to 12.5f, "J3" to 23.5f),
                    )
                }
                worker.join(5000)
                assertEquals(
                    listOf(
                        "POST /joints/angles HTTP/1.1" to """{"J6":12.5,"J3":23.5}""",
                        "GET /state HTTP/1.1" to "",
                    ),
                    requests.toList(),
                )
            }
        }
}
