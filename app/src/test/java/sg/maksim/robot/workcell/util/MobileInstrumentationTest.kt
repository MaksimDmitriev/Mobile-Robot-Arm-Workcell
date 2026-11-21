package sg.maksim.robot.workcell.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.MobileEvent
import java.time.Instant
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

class MobileInstrumentationTest {
    @Test
    fun `uploads recorded events in order with unique IDs and timestamps`() =
        runBlocking {
            val workerScope = CoroutineScope(coroutineContext + Job(coroutineContext[Job]))
            try {
                val uploads = Channel<MobileEvent>(Channel.UNLIMITED)
                val instrumentation =
                    MobileInstrumentation(workerScope) { event ->
                        uploads.send(event)
                        true
                    }

                instrumentation.record(EventContract.EVENT_APP_START, emptyMap())
                val screenParams = mapOf("screen" to "Manual")
                instrumentation.record(EventContract.EVENT_SCREEN_START, screenParams)

                val (appStart, screenStart) =
                    withTimeout(TEST_TIMEOUT_MILLIS.milliseconds) { uploads.receive() to uploads.receive() }
                assertEquals(EventContract.EVENT_APP_START, appStart.event)
                assertEquals(emptyMap<String, String>(), appStart.params)
                assertEquals(EventContract.EVENT_SCREEN_START, screenStart.event)
                assertEquals(screenParams, screenStart.params)
                assertNotEquals(UUID.fromString(appStart.clientEventId), UUID.fromString(screenStart.clientEventId))
                listOf(appStart, screenStart).forEach { Instant.parse(it.occurredAt) }
            } finally {
                workerScope.cancel()
            }
        }

    private companion object {
        const val TEST_TIMEOUT_MILLIS = 5_000L
    }
}
