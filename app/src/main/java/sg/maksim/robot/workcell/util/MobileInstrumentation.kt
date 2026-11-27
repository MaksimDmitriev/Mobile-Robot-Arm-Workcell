package sg.maksim.robot.workcell.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.domain.model.MobileEvent
import java.io.IOException
import java.time.Instant
import java.util.UUID

private const val EVENT_QUEUE_CAPACITY = 64
private const val EVENT_TAG = "MobileInstrumentation"

fun interface MobileEventRecorder {
    fun record(
        @EventContract.EventName name: String,
        params: Map<String, String?>,
    )
}

/** Queues events in occurrence order and uploads them without blocking the UI. */
internal class MobileInstrumentation(
    scope: CoroutineScope,
    upload: suspend (MobileEvent) -> Boolean,
) : MobileEventRecorder {
    private val pending = Channel<MobileEvent>(EVENT_QUEUE_CAPACITY)

    init {
        scope.launch {
            for (event in pending) {
                try {
                    if (!upload(event)) {
                        AppLog.w(EVENT_TAG, "Dashboard rejected event: ${event.event}")
                    }
                } catch (exception: IOException) {
                    AppLog.w(EVENT_TAG, "Could not send event: ${event.event}", exception)
                }
            }
        }
    }

    override fun record(
        @EventContract.EventName name: String,
        params: Map<String, String?>,
    ) {
        val event =
            MobileEvent(
                clientEventId = UUID.randomUUID().toString(),
                occurredAt = Instant.now().toString(),
                event = name,
                params = params,
            )
        if (pending.trySend(event).isFailure) {
            AppLog.w(EVENT_TAG, "Event queue is full: $name")
        }
    }
}
