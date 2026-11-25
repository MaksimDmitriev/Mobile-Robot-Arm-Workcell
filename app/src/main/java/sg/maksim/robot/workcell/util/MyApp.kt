package sg.maksim.robot.workcell.util

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.data.CrashReportStore
import sg.maksim.robot.workcell.data.CrashReportStoreImpl
import sg.maksim.robot.workcell.data.CrashUploadResult
import sg.maksim.robot.workcell.di.AppComponent
import sg.maksim.robot.workcell.di.DaggerAppComponent
import java.io.File

const val TAG = "Workcell"
private const val CRASH_UPLOAD_TAG = "CrashUpload"

class MyApp : Application() {
    lateinit var appComponent: AppComponent

    // Work that belongs to the whole app rather than one screen. An unexpected error is saved as a crash report.
    internal val applicationScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO + CrashReporter.globalCoroutineExceptionHandler)

    override fun onCreate() {
        super.onCreate()
        // One store for the whole app. CrashReporter gets it before Dagger exists,
        // so crashes during Dagger setup are saved too.
        val crashReportStore = CrashReportStoreImpl(File(filesDir, CrashReportStore.DIRECTORY_NAME).path)
        CrashReporter.install(this, crashReportStore)
        appComponent = DaggerAppComponent.factory().create(this, crashReportStore, applicationScope)
        appComponent.mobileEventRecorder().record(EventContract.EVENT_APP_START, emptyMap())
        // Send the crashes saved before this start, including the one that ended the previous run.
        applicationScope.launch {
            logCrashUpload(appComponent.crashReportUploader().uploadPending())
        }
    }

    private fun logCrashUpload(result: CrashUploadResult) {
        if (result.error != null) {
            AppLog.i(
                CRASH_UPLOAD_TAG,
                "Crash upload stopped: ${result.error}. Saved ${result.saved}, " +
                    "skipped ${result.skipped}, ${result.remaining} left for the next app start.",
            )
        } else if (result.saved + result.skipped > 0) {
            AppLog.i(CRASH_UPLOAD_TAG, "Crash upload finished: saved ${result.saved}, skipped ${result.skipped}.")
        }
    }
}
