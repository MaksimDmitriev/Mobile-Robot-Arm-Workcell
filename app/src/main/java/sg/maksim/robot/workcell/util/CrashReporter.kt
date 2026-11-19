package sg.maksim.robot.workcell.util

import android.content.Context
import android.os.Build
import android.os.Process
import kotlinx.coroutines.CoroutineExceptionHandler
import sg.maksim.robot.workcell.BuildConfig
import sg.maksim.robot.workcell.data.CrashReportStore
import sg.maksim.robot.workcell.domain.model.CrashPlatform
import sg.maksim.robot.workcell.domain.model.CrashReport
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

// ISO 8601 in UTC, always with milliseconds: 2026-11-19T01:10:14.123Z
private val OCCURRED_AT_FORMAT =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).withZone(ZoneOffset.UTC)

object CrashReporter {
    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var store: CrashReportStore? = null

    val globalCoroutineExceptionHandler: CoroutineExceptionHandler =
        CoroutineExceptionHandler { _, throwable ->
            val context = appContext
            val store = store
            if (context != null && store != null) {
                writeCrashToFile(context, store, Thread.currentThread(), throwable)
            } else {
                AppLog.e(
                    message = "Coroutine exception before CrashReporter.install()",
                    tr = throwable,
                )
            }
        }

    fun install(
        context: Context,
        crashReportStore: CrashReportStore,
    ) {
        val appCtx = context.applicationContext
        store = crashReportStore
        appContext = appCtx
        val previous = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                writeCrashToFile(appCtx, crashReportStore, thread, throwable)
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
        store: CrashReportStore,
        thread: Thread,
        t: Throwable,
    ) {
        store.save(
            CrashReport(
                clientReportId = UUID.randomUUID().toString(),
                platform = CrashPlatform.ANDROID,
                appId = context.packageName,
                appVersion = BuildConfig.VERSION_NAME,
                buildType = BuildConfig.BUILD_TYPE,
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                osVersion = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
                thread = "${thread.name} (state=${thread.state}, daemon=${thread.isDaemon})",
                stackTrace = AppLog.getStackTraceString(t),
                occurredAt = OCCURRED_AT_FORMAT.format(Instant.now()),
            ),
        )
    }
}
