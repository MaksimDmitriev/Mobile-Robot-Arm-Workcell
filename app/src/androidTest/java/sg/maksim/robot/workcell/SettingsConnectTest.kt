package sg.maksim.robot.workcell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.ui.base.LocalViewModelFactory
import sg.maksim.robot.workcell.ui.base.daggerViewModel
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.WorkcellViewModel
import sg.maksim.robot.workcell.ui.view.main.screens.SettingsScreen
import sg.maksim.robot.workcell.util.MyApp
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Connect must stay disabled while the robot is busy. The app talks to a local fake robot
 * that holds each request until the test releases it, so busy states last as long as needed.
 */
class SettingsConnectTest {
    @get:Rule val composeRule = createComposeRule()
    private val robot = HeldRobotServer()
    private lateinit var model: WorkcellViewModel
    private lateinit var savedSettings: RobotConnectionSettings

    @Before
    fun showSettings() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MyApp
        val factory = app.appComponent.viewModelFactory()
        composeRule.setContent {
            CompositionLocalProvider(LocalViewModelFactory provides factory) {
                WorkcellTheme {
                    model = daggerViewModel()
                    SettingsScreen(viewModel = model)
                }
            }
        }
        savedSettings = loadSavedSettings()
        composeRule.waitUntil(TIMEOUT_MILLIS) { model.ui.value.robot.robotUiState !is RobotUiState.Active }
    }

    @After
    fun restoreSavedSettings() {
        robot.close()
        if (!::savedSettings.isInitialized) return
        // Connecting saves the fake robot's address on the device, so put the previous one back
        // once any request a failed test left held has finished.
        composeRule.waitUntil(TIMEOUT_MILLIS) { model.ui.value.robot.robotUiState !is RobotUiState.Active }
        composeRule.runOnIdle { model.setConnectionSettings(savedSettings) }
        composeRule.waitUntil(TIMEOUT_MILLIS) { model.ui.value.app.connectionSettings == savedSettings }
    }

    @Test
    fun connectIsDisabledWhileConnecting() {
        enterRobotAddress()
        connectButton().assertIsEnabled().performClick()

        assertEquals("GET /state HTTP/1.1", robot.awaitRequest())
        connectButton().assertIsNotEnabled()

        robot.release()
        awaitConnected()
        connectButton().assertIsEnabled()
    }

    @Test
    fun httpErrorKeepsCommandsUnavailableUntilRetrySucceeds() {
        enterRobotAddress()
        connectButton().performClick()
        assertEquals("GET /state HTTP/1.1", robot.awaitRequest())
        robot.release("503 Service Unavailable", """{"error":"Controller is busy"}""")

        assertFailedConnectionAndRetry("Controller is busy")
    }

    @Test
    fun invalidStateOnReconnectKeepsCommandsUnavailableUntilRetrySucceeds() {
        enterRobotAddress()
        connectButton().performClick()
        assertEquals("GET /state HTTP/1.1", robot.awaitRequest())
        robot.release()
        awaitConnected()

        connectButton().performClick()
        assertEquals("GET /state HTTP/1.1", robot.awaitRequest())
        robot.release("200 OK", """{"joints":{},"end_effector_position":{"x":0,"y":6,"z":18}}""")

        assertFailedConnectionAndRetry("Robot returned invalid joint readings for J1.")
    }

    @Test
    fun connectIsDisabledWhileManualCommandRuns() {
        enterRobotAddress()
        connectButton().performClick()
        robot.awaitRequest()
        robot.release()
        awaitConnected()

        composeRule.runOnIdle { model.stepJoint("J6", JointDirection.INCREASE) }
        assertEquals("POST /joints/J6/step HTTP/1.1", robot.awaitRequest())
        connectButton().assertIsNotEnabled()

        // The command is acknowledged, but the app is still busy reading the robot state back.
        robot.release()
        assertEquals("GET /state HTTP/1.1", robot.awaitRequest())
        connectButton().assertIsNotEnabled()

        robot.release()
        awaitConnected()
        connectButton().assertIsEnabled()
    }

    private fun connectButton() = composeRule.onNode(hasText("Connect") and hasClickAction())

    private fun enterRobotAddress() {
        composeRule.onNodeWithText("Robot IP Address").performTextReplacement(HeldRobotServer.HOST)
        // The Dashboard card has a Port field too; use the one next to the robot address.
        composeRule
            .onNode(hasText("Port") and hasAnySibling(hasText("Robot IP Address")))
            .performTextReplacement(robot.port.toString())
    }

    private fun awaitConnected() {
        composeRule.waitUntil(TIMEOUT_MILLIS) { model.ui.value.robot.robotUiState == RobotUiState.Connected }
    }

    private fun assertFailedConnectionAndRetry(message: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            model.ui.value.robot.robotUiState !is RobotUiState.Active && model.messages.value.any { it.message == message }
        }
        assertEquals(RobotUiState.Disconnected, model.ui.value.robot.robotUiState)
        assertEquals(RobotState.EMPTY, model.ui.value.robot.readings)

        connectButton().assertIsEnabled().performClick()
        assertEquals("GET /state HTTP/1.1", robot.awaitRequest())
        robot.release()
        awaitConnected()
    }

    private fun loadSavedSettings(): RobotConnectionSettings {
        // The first UI state is a placeholder until the saved settings load, so wait briefly for them.
        runBlocking { withTimeoutOrNull(SETTINGS_LOAD_MILLIS) { model.ui.drop(1).first() } }
        return model.ui.value.app.connectionSettings
    }

    private companion object {
        const val TIMEOUT_MILLIS = 15_000L
        const val SETTINGS_LOAD_MILLIS = 2_000L
    }
}

/** Minimal robot HTTP server: answers every request, but only after the test calls [release]. */
private class HeldRobotServer : AutoCloseable {
    private val server = ServerSocket(0, 0, InetAddress.getByName(HOST))
    private val requests = LinkedBlockingQueue<String>()
    private val replies = LinkedBlockingQueue<Reply>()

    val port: Int get() = server.localPort

    init {
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                thread(isDaemon = true) { socket.use(::answer) }
            }
        }
    }

    /** Waits for the next request to reach the robot and returns its request line. */
    fun awaitRequest(): String = checkNotNull(requests.poll(WAIT_SECONDS, TimeUnit.SECONDS)) { "No request reached the robot" }

    /** Lets one held request get its response. */
    fun release(
        status: String? = null,
        body: String = "",
    ) {
        replies.add(Reply(status, body))
    }

    /** Stops accepting requests and releases a pending request. */
    override fun close() {
        server.close()
        release()
    }

    private fun answer(socket: Socket) {
        val reader = socket.getInputStream().bufferedReader()
        val requestLine = reader.readLine() ?: return
        var length = 0
        while (true) {
            val header = reader.readLine()
            if (header.isNullOrEmpty()) break
            if (header.startsWith("Content-Length:", ignoreCase = true)) {
                length = header.substringAfter(':').trim().toInt()
            }
        }
        repeat(length) { reader.read() }
        requests += requestLine
        val reply = replies.poll(WAIT_SECONDS, TimeUnit.SECONDS) ?: return

        // Commands are acknowledged with 204; state reads return a full readback.
        val (status, body) =
            when {
                reply.status != null -> reply.status to reply.body
                requestLine.startsWith("POST") -> "204 No Content" to ""
                else -> "200 OK" to STATE_JSON
            }
        val bytes = body.toByteArray()
        val headers =
            "HTTP/1.1 $status\r\nContent-Type: application/json\r\n" +
                "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        socket.getOutputStream().apply {
            write(headers.toByteArray())
            write(bytes)
            flush()
        }
    }

    private data class Reply(val status: String?, val body: String)

    companion object {
        const val HOST = "127.0.0.1"
        private const val WAIT_SECONDS = 15L
        private const val STATE_JSON =
            """{"joints":{"J1":90,"J3":0,"J4":0,"J5":0,"J6":12.5},"end_effector_position":{"x":0,"y":6,"z":18}}"""
    }
}
