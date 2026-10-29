package sg.maksim.robot.workcell

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun sendsAbsoluteAngleThenReadsControllerState() =
        runBlocking {
            val requests = CopyOnWriteArrayList<Pair<String, String>>()
            ServerSocket(0, 0, InetAddress.getByName("127.0.0.1")).use { server ->
                server.soTimeout = 5000
                val worker =
                    thread {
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
                                        """{"status":"sent"}"""
                                    } else {
                                        """
                                        {"joints":{
                                          "J1":{"angle_degrees":90},
                                          "J3":{"angle_degrees":0},
                                          "J4":{"angle_degrees":0},
                                          "J5":{"angle_degrees":0},
                                          "J6":{"angle_degrees":12.51}
                                        }}
                                        """.trimIndent()
                                    }
                                val bytes = response.toByteArray()
                                socket.getOutputStream().apply {
                                    val headers =
                                        "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\n" +
                                            "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                                    write(headers.toByteArray())
                                    write(bytes)
                                    flush()
                                }
                            }
                        }
                    }
                val angles =
                    RobotJointDataSourceImpl().setJointAngle(
                        RobotConnectionSettings("127.0.0.1", server.localPort),
                        "J6",
                        12.5f,
                    )
                worker.join(5000)
                assertFalse(worker.isAlive)
                val expectedPaths = listOf("POST /joints/J6/angle HTTP/1.1", "GET /state HTTP/1.1")
                assertEquals(expectedPaths, requests.map { it.first })
                assertEquals("""{"angle_degrees":12.5}""", requests.first().second)
                assertEquals(12.51f, angles.getValue("J6"))
            }
        }
}
