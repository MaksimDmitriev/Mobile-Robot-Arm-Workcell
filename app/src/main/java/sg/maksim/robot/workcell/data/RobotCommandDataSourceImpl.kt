package sg.maksim.robot.workcell.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

private const val CONNECT_TIMEOUT_MS = 3_000
private const val READ_TIMEOUT_MS = 5_000
private const val COMMAND_TERMINATOR = "\r\n"

@Singleton
class RobotCommandDataSourceImpl
    @Inject
    constructor() : RobotCommandDataSource {
        override suspend fun sendRobotCommand(
            host: String,
            port: Int,
            command: String,
        ): String =
            withContext(Dispatchers.IO) {
                try {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                        socket.soTimeout = READ_TIMEOUT_MS

                        val output = socket.getOutputStream()
                        val input = socket.getInputStream()

                        output.write("$command$COMMAND_TERMINATOR".toByteArray(Charsets.UTF_8))
                        output.flush()

                        val response =
                            try {
                                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                                    reader.readLine()
                                }
                            } catch (_: SocketTimeoutException) {
                                null
                            }

                        if (response.isNullOrBlank()) {
                            "Sent: $command"
                        } else {
                            "Response: $response"
                        }
                    }
                } catch (e: IOException) {
                    "Error: ${e.message}"
                }
            }
    }
