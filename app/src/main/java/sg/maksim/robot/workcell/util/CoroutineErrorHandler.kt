package sg.maksim.robot.workcell.util

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler

private const val COROUTINE_CRASH_TAG = "CoroutineCrash"

fun appCoroutineExceptionHandler(
    context: Context,
    reportTag: String = "coroutine",
): CoroutineExceptionHandler =
    CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) {
            return@CoroutineExceptionHandler
        }

        AppLog.e(COROUTINE_CRASH_TAG, "Unhandled coroutine exception", throwable)
        ErrorReporter.reportNonFatal(
            context = context.applicationContext,
            tag = reportTag,
            throwable = throwable,
        )
    }
