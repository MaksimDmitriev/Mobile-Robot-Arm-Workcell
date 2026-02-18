package sg.maksim.robot.workcell.util

import android.content.Context
import android.os.Build
import android.os.Process
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashReporter {
    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                writeCrashToFile(context, thread, throwable)
            } catch (_: Throwable) {
                // Don't block the crash path
            } finally {
                // Let Android/system continue its normal crash handling
                previous?.uncaughtException(thread, throwable)
                    ?: run { Process.killProcess(Process.myPid()) }
            }
        }
    }

    private fun writeCrashToFile(
        context: Context,
        thread: Thread,
        t: Throwable,
    ) {
        val dir = File(context.filesDir, CRASH_REPORTS_DIR_NAME).apply { mkdirs() }

        val ts = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
        val file = File(dir, "$CRASH_REPORT_FILE_PREFIX$ts$CRASH_REPORT_FILE_SUFFIX")

        val report =
            buildString {
                appendLine("=== Crash Report ===")
                appendLine("Time: $ts")
                appendLine("Thread: ${thread.name} (${thread.id})")
                appendLine("App: ${context.packageName}")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("SDK: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
                appendLine()
                appendLine("Stacktrace:")
                appendLine(Log.getStackTraceString(t))
            }

        file.writeText(report)
    }
}
