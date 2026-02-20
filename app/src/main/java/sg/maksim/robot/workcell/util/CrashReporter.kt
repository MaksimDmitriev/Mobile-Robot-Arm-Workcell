package sg.maksim.robot.workcell.util

import android.content.Context
import android.os.Process

object CrashReporter {
    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                ErrorReporter.reportFatal(
                    context = context.applicationContext,
                    thread = thread,
                    throwable = throwable,
                )
            } catch (_: Throwable) {
                // Don't block the crash path
            } finally {
                // Let Android/system continue its normal crash handling
                previous?.uncaughtException(thread, throwable)
                    ?: run { Process.killProcess(Process.myPid()) }
            }
        }
    }
}
