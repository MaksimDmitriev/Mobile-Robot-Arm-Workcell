package sg.maksim.robot.workcell.util

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler

private const val COROUTINE_CRASH_TAG = "CoroutineCrash"

object GlobalCoroutineErrorHandler {
    @Volatile
    private var appContext: Context? = null

    fun install(context: Context) {
        appContext = context.applicationContext
    }

    fun handler(reportTag: String = "coroutine"): CoroutineExceptionHandler =
        CoroutineExceptionHandler { _, throwable ->
            if (throwable is CancellationException) {
                return@CoroutineExceptionHandler
            }

            AppLog.e(COROUTINE_CRASH_TAG, "Unhandled coroutine exception", throwable)
            reportNonFatal(
                reportTag = reportTag,
                throwable = throwable,
            )
        }

    fun reportNonFatal(
        reportTag: String,
        throwable: Throwable,
    ) {
        val context = appContext ?: return
        ErrorReporter.reportNonFatal(
            context = context,
            tag = reportTag,
            throwable = throwable,
        )
    }
}

fun appCoroutineExceptionHandler(reportTag: String = "coroutine"): CoroutineExceptionHandler =
    GlobalCoroutineErrorHandler.handler(reportTag)
