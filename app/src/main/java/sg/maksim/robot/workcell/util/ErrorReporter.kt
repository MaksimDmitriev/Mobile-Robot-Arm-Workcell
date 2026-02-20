package sg.maksim.robot.workcell.util

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val NON_FATAL_REPORT_FILE_PREFIX = "nonfatal_"
private const val FATAL_REPORT_HEADER = "=== Crash Report ==="
private const val NON_FATAL_REPORT_HEADER = "=== Non-fatal Error ==="

object ErrorReporter {
    fun reportFatal(
        context: Context,
        thread: Thread,
        throwable: Throwable,
    ) {
        runCatching {
            val timestamp = nowTimestamp()
            val details =
                buildString {
                    appendLine("Time: $timestamp")
                    appendLine("Thread: ${thread.name} (${thread.id})")
                    appendLine("App: ${context.packageName}")
                    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                    appendLine("SDK: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
                }
            persistReport(
                context = context,
                fileNamePrefix = CRASH_REPORT_FILE_PREFIX,
                header = FATAL_REPORT_HEADER,
                details = details,
                throwable = throwable,
            )
        }
    }

    fun reportNonFatal(
        context: Context,
        tag: String,
        throwable: Throwable,
    ) {
        if (throwable is kotlinx.coroutines.CancellationException) {
            return
        }

        runCatching {
            val timestamp = nowTimestamp()
            val normalizedTag =
                tag
                    .trim()
                    .ifEmpty { "unknown" }
                    .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val details =
                buildString {
                    appendLine("Time: $timestamp")
                    appendLine("Tag: $normalizedTag")
                    appendLine("App: ${context.packageName}")
                    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                    appendLine("SDK: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
                }
            persistReport(
                context = context,
                fileNamePrefix = "$NON_FATAL_REPORT_FILE_PREFIX${normalizedTag}_",
                header = NON_FATAL_REPORT_HEADER,
                details = details,
                throwable = throwable,
            )
        }
    }

    private fun persistReport(
        context: Context,
        fileNamePrefix: String,
        header: String,
        details: String,
        throwable: Throwable,
    ) {
        val timestamp = nowTimestamp()
        val directory = File(context.filesDir, CRASH_REPORTS_DIR_NAME).apply { mkdirs() }
        val targetFile = File(directory, "$fileNamePrefix$timestamp$CRASH_REPORT_FILE_SUFFIX")
        val reportBody =
            buildString {
                appendLine(header)
                appendLine(details)
                appendLine()
                appendLine("Stacktrace:")
                appendLine(AppLog.getStackTraceString(throwable))
            }
        targetFile.writeText(reportBody)
    }

    private fun nowTimestamp(): String = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
}
