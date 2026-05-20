package sg.maksim.robot.workcell.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

private const val COMMAND = "BASE:+10"
private const val RESPONSE = "OK"
private const val TEST_TIMEOUT_SECONDS = 5L
private const val UNBOUND_PORT = 65_000

class RobotCommandDataSourceImplTest {
    @Test
    fun `sendRobotCommand returns response when server replies`() =
        runBlocking {
            val receivedCommand = AtomicReference<String>()
            val server = TestRobotServer(response = RESPONSE, receivedCommand = receivedCommand)
            val dataSource = RobotCommandDataSourceImpl()

            val result =
                dataSource.sendRobotCommand(
                    host = "127.0.0.1",
                    port = server.port,
                    command = COMMAND,
                )

            server.awaitHandled()
            assertEquals("Response: $RESPONSE", result)
        }

    @Test
    fun `sendRobotCommand returns sent when server does not reply`() =
        runBlocking {
            val receivedCommand = AtomicReference<String>()
            val server = TestRobotServer(response = null, receivedCommand = receivedCommand)
            val dataSource = RobotCommandDataSourceImpl()

            val result =
                dataSource.sendRobotCommand(
                    host = "127.0.0.1",
                    port = server.port,
                    command = COMMAND,
                )

            server.awaitHandled()
            assertEquals("Sent: $COMMAND", result)
        }

    @Test
    fun `sendRobotCommand returns error when connection fails`() =
        runBlocking {
            val dataSource = RobotCommandDataSourceImpl()

            val result =
                dataSource.sendRobotCommand(
                    host = "127.0.0.1",
                    port = UNBOUND_PORT,
                    command = COMMAND,
                )

            assertEquals(true, result.startsWith("Error:"))
        }

    private class TestRobotServer(
        response: String?,
        receivedCommand: AtomicReference<String>,
    ) {
        private val handled = CountDownLatch(1)
        private val serverSocket = ServerSocket(0)

        val port: Int = serverSocket.localPort

        init {
            Thread {
                serverSocket.use { socketServer ->
                    socketServer.accept().use { client ->
                        val reader = client.getInputStream().bufferedReader()
                        receivedCommand.set(reader.readLine())
                        response?.let {
                            client.getOutputStream().bufferedWriter().use { writer ->
                                writer.write(it)
                                writer.newLine()
                                writer.flush()
                            }
                        }
                    }
                }
                handled.countDown()
            }.start()
        }

        fun awaitHandled() {
            handled.await(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        }
    }
}
